package com.nimavaziri.noto.online

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URI
import java.util.Locale

enum class ExternalLinkResult {
    LAUNCHED,
    INVALID_URL,
    NO_BROWSER_FOUND,
    LAUNCH_FAILED
}

/**
 * Shared external browser launcher using Android's standard ACTION_VIEW intent.
 * Works in both offline and online flavors without requiring the INTERNET permission
 * or forcing a specific browser package.
 */
object ExternalLinkLauncher {
    fun normalizeAndValidateUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() || it.isISOControl() }) {
            return null
        }
        val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "https" && scheme != "http") return null
        if (parsed.host.isNullOrBlank()) return null
        return trimmed
    }

    fun openInExternalBrowser(context: Context, rawUrl: String): ExternalLinkResult {
        val validUrl = normalizeAndValidateUrl(rawUrl) ?: return ExternalLinkResult.INVALID_URL
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(validUrl)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            ExternalLinkResult.LAUNCHED
        } catch (_: ActivityNotFoundException) {
            ExternalLinkResult.NO_BROWSER_FOUND
        } catch (_: SecurityException) {
            ExternalLinkResult.LAUNCH_FAILED
        } catch (_: IllegalArgumentException) {
            ExternalLinkResult.INVALID_URL
        }
    }
}
