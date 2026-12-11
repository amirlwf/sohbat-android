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
    @Test fun audioProfileDefaultsSensitiveAndClean() {
        // Default: noise cancellation on, sensitivity high. DTX off so a
        // quiet word onset is not clipped, RED on for weak networks.
        val pub = AudioProfile.publish()
        assertTrue(!pub.dtx)
        assertTrue(pub.red)
        assertEquals(48_000, pub.audioBitrate)
        val cap = AudioProfile.capture()
        assertTrue(cap.echoCancellation)
        assertTrue(cap.noiseSuppression)
        assertTrue(cap.autoGainControl)
        assertTrue(cap.highPassFilter)
        assertTrue(cap.typingNoiseDetection)
    }
    @Test fun audioProfileNoiseOffIsRawButEchoSafe() {
        val settings = MicSettings(noiseCancellation = false, sensitivity = MicSensitivity.HIGH)
        val cap = AudioProfile.capture(settings)
        assertTrue(!cap.noiseSuppression)
        assertTrue(!cap.highPassFilter)
        assertTrue(!cap.typingNoiseDetection)
        // Echo cancellation stays: speakerphone echo is worse than noise.
        assertTrue(cap.echoCancellation)
        assertTrue(cap.autoGainControl)
    }
    @Test fun audioProfileSensitivityMapping() {
        val medium = MicSettings(sensitivity = MicSensitivity.MEDIUM)
        assertTrue(AudioProfile.publish(medium).dtx)
        assertTrue(AudioProfile.capture(medium).autoGainControl)
        val low = MicSettings(sensitivity = MicSensitivity.LOW)
        assertTrue(AudioProfile.publish(low).dtx)
        assertTrue(!AudioProfile.capture(low).autoGainControl)
        assertEquals(MicSensitivity.HIGH, MicSensitivity.fromName(null))
        assertEquals(MicSensitivity.HIGH, MicSensitivity.fromName("bogus"))
        assertEquals(MicSensitivity.LOW, MicSensitivity.fromName("LOW"))
        assertTrue(MicSettings().noiseCancellation)
        assertEquals(MicSensitivity.HIGH, MicSettings().sensitivity)
    }
    @Test fun voiceLevelFromRms() {
        assertEquals(0f, VoiceLevelMath.levelFromRms(0.0), 0.001f)
        assertEquals(0f, VoiceLevelMath.levelFromRms(Double.NaN), 0.001f)
        // Room noise around -60 dBFS stays silent on the meter.
        assertEquals(0f, VoiceLevelMath.levelFromRms(0.001), 0.001f)
        // Quiet speech around -40 dBFS is clearly visible.
        val quiet = VoiceLevelMath.levelFromRms(0.01)
        assertTrue(quiet in 0.3f..0.4f)
        assertTrue(VoiceLevelMath.isSpeaking(quiet))
        // Loud speech saturates, never above 1.
        assertEquals(1f, VoiceLevelMath.levelFromRms(0.5), 0.001f)
        assertEquals(1f, VoiceLevelMath.levelFromRms(2.0), 0.001f)
        assertTrue(!VoiceLevelMath.isSpeaking(0.05f))
    }
    @Test fun voiceLevelRmsAndSmoothing() {
        assertEquals(0.0, VoiceLevelMath.rmsOf(ShortArray(0)), 0.0001)
        assertEquals(0.0, VoiceLevelMath.rmsOf(shortArrayOf(0, 0, 0)), 0.0001)
        val half = VoiceLevelMath.rmsOf(shortArrayOf(16384, -16384))
        assertEquals(0.5, half, 0.001)
        // Fast attack: one step from silence covers most of the target.
        assertTrue(VoiceLevelMath.smooth(0f, 1f) > 0.6f)
        // Slower release: one step down keeps most of the level.
        assertTrue(VoiceLevelMath.smooth(1f, 0f) > 0.7f)
        assertEquals(0f, VoiceLevelMath.smooth(Float.NaN, Float.NaN), 0.001f)
        assertEquals(0.5f, VoiceLevelMath.quantize(0.51f), 0.001f)
        assertEquals(1f, VoiceLevelMath.quantize(2f), 0.001f)
        assertEquals(0f, VoiceLevelMath.quantize(-1f), 0.001f)
    }
    @Test fun avatarDecodeMath() {
        assertEquals(1, AvatarDecodeMath.sampleSize(800, 600, 2048))
        assertEquals(1, AvatarDecodeMath.sampleSize(2048, 100, 2048))
        assertEquals(2, AvatarDecodeMath.sampleSize(4096, 3000, 2048))
        assertEquals(4, AvatarDecodeMath.sampleSize(12000, 9000, 2048))
        assertEquals(1, AvatarDecodeMath.sampleSize(0, 0, 2048))
        assertEquals(1, AvatarDecodeMath.sampleSize(-5, 100, 2048))
        assertEquals(2048 to 1024, AvatarDecodeMath.targetSize(4000, 2000, 2048))
        assertEquals(1024 to 2048, AvatarDecodeMath.targetSize(2000, 4000, 2048))
        // Panorama keeps aspect and never collapses a side to zero.
        val pano = AvatarDecodeMath.targetSize(12000, 800, 2048)
        assertEquals(2048, pano.first)
        assertTrue(pano.second in 130..145)
        // No upscale for small photos.
        assertEquals(320 to 240, AvatarDecodeMath.targetSize(320, 240, 2048))
        assertEquals(2048 to 2048, AvatarDecodeMath.targetSize(2048, 2048, 2048))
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
    private fun chatMessage(id: String, seq: Long) = ChatMessage(
        id = id, seq = seq, channelId = "c1", authorId = "u1",
        authorName = "امیر", authorHasAvatar = false, authorAvatarVersion = 0,
        body = "پیام $seq", createdAt = "2026-12-11T10:35:00Z",
    )

    @Test fun chatMergeDedupesAndSorts() {
        val existing = listOf(chatMessage("a", 1), chatMessage("b", 2))
        // Polling repeats the send response and adds one newer message.
        val merged = ChatMessages.merge(existing, listOf(chatMessage("b", 2), chatMessage("c", 3)))
        assertEquals(listOf("a", "b", "c"), merged.map { it.id })
        // Older page prepends in chronological order.
        val withOlder = ChatMessages.merge(merged, listOf(chatMessage("z", 0)))
        assertEquals(listOf("z", "a", "b", "c"), withOlder.map { it.id })
        assertEquals(existing, ChatMessages.merge(existing, emptyList()))
    }

    @Test fun chatMergeCapsKeptMessages() {
        val many = (1..400).map { chatMessage("m$it", it.toLong()) }
        val merged = ChatMessages.merge(emptyList(), many)
        assertEquals(ChatMessages.MAX_KEPT, merged.size)
        assertEquals(400L, merged.last().seq)
    }

    @Test fun chatSendableValidation() {
        assertTrue(ChatMessages.isSendable("سلام"))
        assertTrue(!ChatMessages.isSendable("   "))
        assertTrue(!ChatMessages.isSendable("x".repeat(ChatMessages.MAX_CHARS + 1)))
        assertTrue(ChatMessages.isSendable("x".repeat(ChatMessages.MAX_CHARS)))
    }

    @Test fun chatTimeFormatPersianDigits() {
        val tehran = java.time.ZoneId.of("Asia/Tehran")
        // 10:35 UTC is 14:05 in Tehran (UTC+3:30).
        assertEquals("۱۴:۰۵", formatChatTime("2026-12-11T10:35:00Z", tehran))
        assertEquals("", formatChatTime("not-a-date", tehran))
    }

    @Test fun versionLabelIsPlainLtr() {
        assertEquals("0.1", APP_VERSION)
        assertEquals("SohBat 0.1", APP_VERSION_LABEL)
    }

    @Test fun callUiDefaultsAreHonest() {
        val ui = CallUiState()
        assertTrue(ui.participants.isEmpty())
        assertEquals("نامشخص", ui.quality)
        assertTrue(!ui.muted && !ui.deafened)
    }

    @Test fun permissionDefaultsMatchServer() {
        val defaults = MemberPermissions()
        assertTrue(defaults.sendMessages && defaults.joinVoice && defaults.speak)
        assertTrue(!defaults.createInvites)
        assertTrue(!defaults.deleteOthersMessages)
        assertTrue(!defaults.manageChannels)
        val all = MemberPermissions.ALL
        assertTrue(all.sendMessages && all.joinVoice && all.speak &&
            all.createInvites && all.deleteOthersMessages && all.manageChannels)
    }
    @Test fun chatEditMergeAndRemove() {
        val original = chatMessage("a", 1)
        val edited = original.copy(body = "تازه", editedAt = "2026-12-11T00:00:00Z")
        val merged = ChatMessages.merge(listOf(original, chatMessage("b", 2)), listOf(edited))
        assertEquals(2, merged.size)
        assertEquals("تازه", merged[0].body)
        assertEquals("2026-12-11T00:00:00Z", merged[0].editedAt)
        assertEquals(listOf("b"), ChatMessages.remove(merged, "a").map { it.id })
        assertEquals(merged, ChatMessages.remove(merged, "missing"))
    }
}
