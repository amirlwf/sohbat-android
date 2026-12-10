package ir.sohbat.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {
    @Test fun serverAddsHttps() {
        assertEquals("https://voice.example.com", Prefs.normalizeServer("voice.example.com/"))
    }
    @Test fun serverKeepsScheme() {
        assertEquals("http://192.0.2.10:8080", Prefs.normalizeServer("http://192.0.2.10:8080/"))
    }
    @Test fun serverEmptyStaysEmpty() {
        assertEquals("", Prefs.DEFAULT_SERVER)
        assertEquals("", Prefs.normalizeServer("  "))
    }
    @Test fun audioProfileWeakNetwork() {
        val pub = AudioProfile.publish()
        assertTrue(pub.dtx)
        assertTrue(pub.red)
        assertEquals(48_000, pub.audioBitrate)
        val cap = AudioProfile.capture()
        assertTrue(cap.echoCancellation)
        assertTrue(cap.noiseSuppression)
        assertTrue(cap.autoGainControl)
    }
    @Test fun callStateStartsIdle() {
        assertEquals(CallState.IDLE, CallUiState().state)
    }
    @Test fun versionCompare() {
        assertTrue(isNewerVersion("0.1", "v0.2"))
        assertTrue(isNewerVersion("0.9", "0.10"))
        assertTrue(isNewerVersion("0.1", "0.1.1"))
        assertTrue(!isNewerVersion("0.1", "v0.1"))
        assertTrue(!isNewerVersion("0.1", "0.1.0"))
        assertTrue(!isNewerVersion("0.2", "v0.1"))
        assertTrue(!isNewerVersion("0.1", ""))
    }
    @Test fun avatarCompressionTargets() {
        assertEquals(512, AvatarCompressor.MAX_SIZE)
        assertTrue(AvatarCompressor.MAX_BYTES <= 150 * 1024)
    }
    @Test fun cropCenteredPanorama() {
        val t = AvatarCropMath.centered(1000f, 4000, 1000)
        assertEquals(1f, t.zoom, 0.001f)
        assertEquals(-1500f, t.offsetX, 0.001f)
        assertEquals(0f, t.offsetY, 0.001f)
        val rect = AvatarCropMath.cropRect(1000f, 4000, 1000, t)
        assertEquals(1500f, rect.left, 0.001f)
        assertEquals(1000f, rect.side, 0.001f)
    }
    @Test fun cropClampNeverLeavesEmptyFrame() {
        // Dragging far past every edge clamps to the image bounds.
        val t = AvatarCropMath.clampOffset(800f, 1000, 2000, 1f, 500f, -5000f)
        assertEquals(0f, t.offsetX, 0.001f)
        assertEquals(-800f, t.offsetY, 0.001f)
        val rect = AvatarCropMath.cropRect(800f, 1000, 2000, t)
        assertTrue(rect.left >= 0f && rect.left + rect.side <= 1000f)
        assertTrue(rect.top >= 0f && rect.top + rect.side <= 2000f)
    }
    @Test fun cropZoomClampedAndFocal() {
        val start = AvatarCropMath.centered(1000f, 1000, 1000)
        val zoomed = AvatarCropMath.transform(1000f, 1000, 1000, start, 0f, 0f, 100f, 500f, 500f)
        assertEquals(AvatarCropMath.MAX_ZOOM, zoomed.zoom, 0.001f)
        assertEquals(-1500f, zoomed.offsetX, 0.001f)
        val rect = AvatarCropMath.cropRect(1000f, 1000, 1000, zoomed)
        assertEquals(375f, rect.left, 0.001f)
        assertEquals(250f, rect.side, 0.001f)
        val unzoomed = AvatarCropMath.transform(1000f, 1000, 1000, zoomed, 0f, 0f, 0.001f, 500f, 500f)
        assertEquals(1f, unzoomed.zoom, 0.001f)
        assertEquals(0f, unzoomed.offsetX, 0.001f)
    }
    @Test fun cropSmallAndTallImages() {
        val small = AvatarCropMath.cropRect(900f, 120, 80, AvatarCropMath.centered(900f, 120, 80))
        assertEquals(80f, small.side, 0.001f)
        assertEquals(20f, small.left, 0.001f)
        val tall = AvatarCropMath.transform(
            900f, 900, 3000, AvatarCropMath.centered(900f, 900, 3000), 0f, 99999f, 1f, 450f, 450f)
        assertEquals(0f, tall.offsetY, 0.001f)
    }
    @Test fun recentServersLogic() {
        var list = RecentServers.add(emptyList(), "voice.example.com")
        assertEquals(listOf("https://voice.example.com"), list)
        list = RecentServers.add(list, "https://voice.example.com/")
        assertEquals(1, list.size)
        list = RecentServers.add(list, "")
        assertEquals(1, list.size)
        repeat(6) { list = RecentServers.add(list, "https://s$it.example.com") }
        assertEquals(RecentServers.MAX, list.size)
        assertEquals("https://s5.example.com", list.first())
        list = RecentServers.remove(list, "https://s5.example.com")
        assertTrue("https://s5.example.com" !in list)
    }
    @Test fun callDurationFormat() {
        assertEquals("۰۰:۰۰", formatCallDuration(0))
        assertEquals("۰۱:۰۵", formatCallDuration(65_000))
        assertEquals("۱:۰۲:۰۳", formatCallDuration(3_723_000))
        assertEquals("۰۰:۰۰", formatCallDuration(-5))
    }
    @Test fun callUiDefaultsAreHonest() {
        val ui = CallUiState()
        assertTrue(ui.participants.isEmpty())
        assertEquals("نامشخص", ui.quality)
        assertTrue(!ui.muted && !ui.deafened)
    }
}
