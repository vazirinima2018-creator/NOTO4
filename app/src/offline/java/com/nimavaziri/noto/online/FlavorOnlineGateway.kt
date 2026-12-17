package com.nimavaziri.noto.online
import android.content.Context
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
/**
 * Strict offline flavor implementation:
 * Contains zero network, Media3 HTTP, or Custom Tabs code.
 * Only supports deleting previously stored local files if any exist.
 */
object FlavorOnlineGateway : OnlineGateway {
    override val isOnlineFlavor: Boolean = false
    override val currentlyPlayingSource: StateFlow<String?> = MutableStateFlow(null)
    override fun openCastboxDiscovery(context: Context, query: String) = Unit
    override fun openExternalCustomTab(context: Context, url: String) = Unit
    override suspend fun fetchPublicRssFeed(feedUrl: String): Result<ParsedRssFeed> =
        Result.failure(UnsupportedOperationException("Disabled in strict offline build."))
    override suspend fun downloadEpisodeAudio(
        context: Context,
        episodeId: Long,
        audioUrl: String
    ): Result<File> =
        Result.failure(UnsupportedOperationException("Disabled in strict offline build."))
    override fun playAudio(context: Context, uriOrPath: String) = Unit
    override fun stopAudio() = Unit
    override fun deleteLocalEpisodeFile(localFilePath: String?): Boolean {
        if (localFilePath.isNullOrBlank()) return false
        return runCatching { File(localFilePath).delete() }.getOrDefault(false)
    }
}
