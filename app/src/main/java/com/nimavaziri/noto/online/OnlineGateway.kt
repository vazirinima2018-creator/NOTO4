package com.nimavaziri.noto.online
import android.content.Context
import java.io.File
import kotlinx.coroutines.flow.StateFlow
data class ParsedRssFeed(
    val title: String,
    val description: String,
    val episodes: List<Triple<String, String, String>> // (title, audioUrl, pubDate)
)
/**
 * Clean boundary between core offline features and optional user-triggered online actions.
 * - In `offline` flavor: strictly no-op; zero network or browser dependencies are compiled in.
 * - In `online` flavor: uses Android Custom Tabs for official Castbox/ChatGPT links and
 *   AndroidX Media3 for explicit RSS playback/download. Never runs at startup.
 */
interface OnlineGateway {
    val isOnlineFlavor: Boolean
    val currentlyPlayingSource: StateFlow<String?>
    fun openCastboxDiscovery(context: Context, query: String)
    fun openExternalCustomTab(context: Context, url: String)
    suspend fun fetchPublicRssFeed(feedUrl: String): Result<ParsedRssFeed>
    suspend fun downloadEpisodeAudio(context: Context, episodeId: Long, audioUrl: String): Result<File>
    fun playAudio(context: Context, uriOrPath: String)
    fun stopAudio()
    fun deleteLocalEpisodeFile(localFilePath: String?): Boolean
}
