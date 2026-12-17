package com.nimavaziri.noto

import com.nimavaziri.noto.online.ExternalLinkLauncher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExternalLinkLauncherTest {
    @Test
    fun normalizeAndValidateUrl_acceptsOfficialHttpsDestinations() {
        val urls = listOf(
            "https://chatgpt.com",
            "https://gemini.google.com",
            "https://claude.ai",
            "https://www.perplexity.ai",
            "https://castbox.fm/"
        )
        for (url in urls) {
            assertEquals(url, ExternalLinkLauncher.normalizeAndValidateUrl("  $url  "))
        }
    }

    @Test
    fun normalizeAndValidateUrl_rejectsInvalidOrUnsupportedUrls() {
        assertNull(ExternalLinkLauncher.normalizeAndValidateUrl(""))
        assertNull(ExternalLinkLauncher.normalizeAndValidateUrl("   "))
        assertNull(ExternalLinkLauncher.normalizeAndValidateUrl("castbox.fm"))
        assertNull(ExternalLinkLauncher.normalizeAndValidateUrl("https://"))
        assertNull(ExternalLinkLauncher.normalizeAndValidateUrl("https:///missing-host"))
        assertNull(ExternalLinkLauncher.normalizeAndValidateUrl("https://example.com/with space"))
        assertNull(ExternalLinkLauncher.normalizeAndValidateUrl("javascript:alert(1)"))
        assertNull(ExternalLinkLauncher.normalizeAndValidateUrl("file:///etc/passwd"))
    }
}
