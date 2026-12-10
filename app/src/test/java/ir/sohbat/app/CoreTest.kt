package ir.sohbat.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {
    @Test fun serverAddsHttps() {
        assertEquals("https://voice.example.com", Prefs.normalizeServer("voice.example.com/"))
    }
    @Test fun serverKeepsScheme() {
        assertEquals("http://13.61.45.221:8080", Prefs.normalizeServer("http://13.61.45.221:8080/"))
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
    @Test fun callUiDefaultsAreHonest() {
        val ui = CallUiState()
        assertTrue(ui.participants.isEmpty())
        assertEquals("نامشخص", ui.quality)
        assertTrue(!ui.muted && !ui.deafened)
    }
}
