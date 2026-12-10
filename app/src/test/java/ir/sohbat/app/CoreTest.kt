package ir.sohbat.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {
    @Test fun serverAddsHttps() {
        assertEquals("https://sohbat.dpdns.org", Prefs.normalizeServer("sohbat.dpdns.org/"))
    }
    @Test fun serverKeepsScheme() {
        assertEquals("http://13.61.45.221:8080", Prefs.normalizeServer("http://13.61.45.221:8080/"))
    }
    @Test fun serverEmptyFallsBack() {
        assertEquals(Prefs.DEFAULT_SERVER, Prefs.normalizeServer("  "))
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
    @Test fun callUiDefaultsAreHonest() {
        val ui = CallUiState()
        assertTrue(ui.participants.isEmpty())
        assertEquals("نامشخص", ui.quality)
        assertTrue(!ui.muted && !ui.deafened)
    }
}
