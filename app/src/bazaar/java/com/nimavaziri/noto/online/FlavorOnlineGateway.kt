package com.nimavaziri.noto.online

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Xml
import androidx.browser.customtabs.CustomTabsIntent
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

/**
 * Bazaar flavor implementation (same behavior as the online flavor):
 * - Zero network activity at startup or in background.
 * - Uses Android Custom Tabs (never WebView) for official Castbox discovery & ChatGPT.
 * - Uses AndroidX Media3 ExoPlayer for public RSS streaming and local file playback.
 */
object FlavorOnlineGateway : OnlineGateway {

    override val isOnlineFlavor: Boolean = true

    private val _playing = MutableStateFlow<String?>(null)
    override val currentlyPlayingSource: StateFlow<String?> = _playing

    private var player: ExoPlayer? = null

    override fun openCastboxDiscovery(context: Context, query: String) {
        // Official public Castbox page; never scrapes HTML or touches private APIs.
        val trimmed = query.trim()
        val destination = if (trimmed.isNotEmpty()) {
            "https://castbox.fm/Search?q=${Uri.encode(trimmed)}"
        } else {
            "https://castbox.fm"
        }
        openExternalCustomTab(context, destination)
    }

    override fun openExternalCustomTab(context: Context, url: String) {
        val safeUrl = if (url.startsWith("https://") || url.startsWith("http://")) {
            url
        } else {
            "https://$url"
        }
        val uri = Uri.parse(safeUrl)
        try {
            val customTabsIntent = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .setShareState(CustomTabsIntent.SHARE_STATE_OFF)
                .build()
            customTabsIntent.launchUrl(context, uri)
        } catch (_: Exception) {
            // Safe external browser fallback if no Custom Tabs provider is installed
            val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    override suspend fun fetchPublicRssFeed(feedUrl: String): Result<ParsedRssFeed> =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalizedUrl = feedUrl.trim()
                require(normalizedUrl.startsWith("https://") || normalizedUrl.startsWith("http://")) {
                    "RSS URL must start with https:// or http://"
                }
                val conn = (URL(normalizedUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12_000
                    readTimeout = 15_000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "NOTO-Podcast-Reader/1.0")
                }
                try {
                    conn.inputStream.use { stream ->
                        parseRssXml(stream)
                    }
                } finally {
                    conn.disconnect()
                }
            }
        }

    private fun parseRssXml(inputStream: java.io.InputStream): ParsedRssFeed {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(inputStream, null)

        var channelTitle = "Podcast Feed"
        var channelDesc = ""
        val episodes = mutableListOf<Triple<String, String, String>>()

        var insideItem = false
        var itemTitle = ""
        var itemAudio = ""
        var itemPub = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name.lowercase()) {
                        "item" -> {
                            insideItem = true
                            itemTitle = ""
                            itemAudio = ""
                            itemPub = ""
                        }
                        "title" -> {
                            val text = parser.nextText().trim()
                            if (insideItem) itemTitle = text else if (channelTitle == "Podcast Feed") channelTitle = text
                        }
                        "description" -> {
                            val text = parser.nextText().trim()
                            if (!insideItem && channelDesc.isEmpty()) channelDesc = text.take(200)
                        }
                        "pubdate" -> if (insideItem) itemPub = parser.nextText().trim()
                        "enclosure" -> if (insideItem) {
                            itemAudio = parser.getAttributeValue(null, "url").orEmpty().trim()
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name.equals("item", ignoreCase = true)) {
                        if (itemTitle.isNotBlank() && itemAudio.isNotBlank() && episodes.size < 25) {
                            episodes += Triple(itemTitle, itemAudio, itemPub)
                        }
                        insideItem = false
                    }
                }
            }
            eventType = parser.next()
        }
        return ParsedRssFeed(channelTitle, channelDesc, episodes)
    }

    override suspend fun downloadEpisodeAudio(
        context: Context,
        episodeId: Long,
        audioUrl: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "podcasts").apply { mkdirs() }
            val target = File(dir, "episode_$episodeId.mp3")
            val conn = (URL(audioUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
            }
            try {
                conn.inputStream.use { input ->
                    FileOutputStream(target).use { output ->
                        input.copyTo(output)
                    }
                }
            } finally {
                conn.disconnect()
            }
            target
        }
    }

    override fun playAudio(context: Context, uriOrPath: String) {
        val exo = player ?: ExoPlayer.Builder(context.applicationContext).build().also { player = it }
        val mediaUri = if (uriOrPath.startsWith("/")) {
            Uri.fromFile(File(uriOrPath))
        } else {
            Uri.parse(uriOrPath)
        }
        exo.setMediaItem(MediaItem.fromUri(mediaUri))
        exo.prepare()
        exo.play()
        _playing.value = uriOrPath
    }

    override fun stopAudio() {
        player?.stop()
        _playing.value = null
    }

    override fun deleteLocalEpisodeFile(localFilePath: String?): Boolean {
        if (localFilePath.isNullOrBlank()) return false
        if (_playing.value == localFilePath) stopAudio()
        return runCatching { File(localFilePath).delete() }.getOrDefault(false)
    }
}
