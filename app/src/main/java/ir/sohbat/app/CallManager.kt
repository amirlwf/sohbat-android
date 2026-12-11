package ir.sohbat.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import io.livekit.android.LiveKit
import io.livekit.android.RoomOptions
import io.livekit.android.events.RoomEvent
import io.livekit.android.room.Room
import io.livekit.android.room.participant.AudioTrackPublishDefaults
import io.livekit.android.room.participant.ConnectionQuality
import io.livekit.android.room.track.LocalAudioTrack
import io.livekit.android.room.track.LocalAudioTrackOptions
import io.livekit.android.room.track.RemoteAudioTrack
import io.livekit.android.room.track.Track
import io.livekit.android.util.flow
import livekit.org.webrtc.AudioTrackSink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.log10
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class CallState { IDLE, CONNECTING, CONNECTED, RECONNECTING, DISCONNECTED, ERROR }

/** Fast voice levels, kept apart from the general call state so a level
 *  tick recomposes only the ring/wave, never the whole screen. */
data class VoiceLevels(
    val localLevel: Float = 0f,
    val localSpeaking: Boolean = false,
    val levels: Map<String, Float> = emptyMap(),
    val speaking: Set<String> = emptySet(),
)

data class ParticipantUi(
    val identity: String,
    val name: String,
    val speaking: Boolean,
    val audioLevel: Float,
    val muted: Boolean,
    val quality: String,
    val isLocal: Boolean,
)

data class CallUiState(
    val state: CallState = CallState.IDLE,
    val channelName: String = "",
    val channelId: String = "",
    /** False for listen-only members; the LiveKit token cannot publish. */
    val canSpeak: Boolean = true,
    val participants: List<ParticipantUi> = emptyList(),
    val muted: Boolean = false,
    val deafened: Boolean = false,
    val quality: String = "نامشخص",
    val error: String? = null,
    val startedAtMillis: Long = 0L,
)

enum class MicSensitivity {
    LOW, MEDIUM, HIGH;
    companion object {
        fun fromName(name: String?): MicSensitivity =
            entries.firstOrNull { it.name == name } ?: HIGH
    }
}

/** User microphone choices. Defaults: noise cancellation on, sensitivity
 *  high, so even quiet speech is picked up while extra noise is removed. */
data class MicSettings(
    val noiseCancellation: Boolean = true,
    val sensitivity: MicSensitivity = MicSensitivity.HIGH,
)

/** Pure voice-level maths for the fast local meter. Kept separate so the
 *  mapping, smoothing and quantisation are unit-testable without a mic. */
object VoiceLevelMath {
    /** RMS (0..1 of full scale) to a 0..1 display level on a dB scale.
     *  -55 dBFS is silence, -12 dBFS is full. Quiet speech around
     *  -40 dBFS still reads about 0.35, so the ring reacts to a whisper
     *  without room noise at -60 dBFS moving it. */
    fun levelFromRms(rms: Double): Float {
        if (rms.isNaN() || rms <= 0.0) return 0f
        val db = 20.0 * log10(rms.coerceAtMost(1.0))
        return ((db + 55.0) / 43.0).coerceIn(0.0, 1.0).toFloat()
    }

    fun rmsOf(samples: ShortArray, count: Int = samples.size): Double {
        val n = count.coerceIn(0, samples.size)
        if (n == 0) return 0.0
        var sum = 0.0
        for (i in 0 until n) {
            val v = samples[i] / 32768.0
            sum += v * v
        }
        return sqrt(sum / n)
    }

    /** Fast attack so the animation starts with the voice, slower release
     *  so it falls smoothly instead of flickering between syllables. */
    fun smooth(previous: Float, target: Float): Float {
        val p = if (previous.isNaN()) 0f else previous.coerceIn(0f, 1f)
        val t = if (target.isNaN()) 0f else target.coerceIn(0f, 1f)
        val factor = if (t > p) 0.65f else 0.28f
        return p + (t - p) * factor
    }

    fun quantize(level: Float): Float =
        ((level.coerceIn(0f, 1f) * 50).toInt() / 50f)

    fun isSpeaking(level: Float): Boolean = level > 0.07f
}

/**
 * Audio profile tuned for weak networks and quiet speech.
 *
 * Sensitivity is a real capture/publish mapping, not a label: high keeps
 * AGC on and DTX off so the start of a quiet word is not clipped as
 * silence; medium keeps AGC with DTX on; low turns AGC off with DTX on.
 * DTX off costs more packets during silence (comfort-noise frames are
 * replaced by regular frames) and a little battery; RED stays on so loss
 * on weak networks is still covered. Echo cancellation stays on even
 * when noise cancellation is off, or speakerphone echo comes back; the
 * raw mode drops noise suppression, high-pass and typing detection.
 *
 * LiveKit Android 2.32 exposes these options at track creation
 * (RoomOptions capture defaults); there is no verified runtime setter on
 * the published track, so changes apply from the next call. The UI says
 * so instead of pretending the toggle is live.
 */
object AudioProfile {
    const val MAX_BITRATE = 48_000
    fun capture(settings: MicSettings = MicSettings()) = LocalAudioTrackOptions(
        noiseSuppression = settings.noiseCancellation,
        echoCancellation = true,
        autoGainControl = settings.sensitivity != MicSensitivity.LOW,
        highPassFilter = settings.noiseCancellation,
        typingNoiseDetection = settings.noiseCancellation,
    )
    fun publish(settings: MicSettings = MicSettings()) = AudioTrackPublishDefaults(
        audioBitrate = MAX_BITRATE,
        dtx = settings.sensitivity != MicSensitivity.HIGH,
        red = true,
    )
    fun qualityLabel(q: ConnectionQuality): String = when (q) {
        ConnectionQuality.EXCELLENT -> "عالی"
        ConnectionQuality.GOOD -> "خوب"
        ConnectionQuality.POOR -> "ضعیف"
        ConnectionQuality.LOST -> "قطع"
        else -> "نامشخص"
    }
}

/**
 * Owns the LiveKit room outside the Activity so leaving the app does not end
 * the call. The microphone foreground service is started before connecting
 * (Android 14+ forbids starting it from the background).
 *
 * Audio focus and device routing (Bluetooth, wired headset, speakerphone,
 * earpiece) are owned by LiveKit's default AudioSwitchHandler. This object
 * deliberately does not request audio focus or set the audio mode itself:
 * a second focus owner fights the SDK, and abandoning focus used to force
 * MODE_NORMAL under a live call.
 */
object CallManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val joinMutex = Mutex()
    private val micMutex = Mutex()
    private var room: Room? = null
    private var pollJob: Job? = null
    private var levelJob: Job? = null
    private var eventJob: Job? = null
    private var appContext: Context? = null
    private var generation = 0L
    private var localTrack: LocalAudioTrack? = null
    private var localIdentity: String? = null
    @Volatile private var lastSinkAtMillis = 0L
    @Volatile private var sinkLevel = 0f
    private var lastSinkPublishAt = 0L
    private val levelLock = Any()

    /**
     * Fast local meter from the samples LiveKit already captured.
     * Participant.audioLevel is computed on the server (400 ms update
     * interval, smoothed over intervals) and delivered back, which is why
     * the speaking animation started about a second late no matter how
     * fast we polled it. This sink taps the existing capture path through
     * LocalAudioTrack.addSink: no second AudioRecord, so the microphone
     * is never stolen from the call on Samsung/Xiaomi or anywhere else.
     * Callbacks arrive roughly every 10 ms on the audio thread; the work
     * is one RMS pass over the buffer and publishing is throttled.
     */
    private val levelSink = object : AudioTrackSink {
        override fun onData(
            audioData: ByteBuffer, bitsPerSample: Int, sampleRate: Int,
            numberOfChannels: Int, numberOfFrames: Int,
            absoluteCaptureTimestampMs: Long,
        ) {
            if (bitsPerSample != 16 || numberOfFrames <= 0) return
            val pcm = audioData.duplicate().order(ByteOrder.nativeOrder()).asShortBuffer()
            val count = minOf(pcm.remaining(), numberOfFrames * maxOf(1, numberOfChannels))
            if (count <= 0) return
            var sum = 0.0
            var i = 0
            while (i < count) {
                val v = pcm.get(i) / 32768.0
                sum += v * v
                i++
            }
            val target = VoiceLevelMath.levelFromRms(sqrt(sum / count))
            sinkLevel = VoiceLevelMath.smooth(sinkLevel, target)
            lastSinkAtMillis = System.currentTimeMillis()
            publishLocalLevel()
        }
    }

    private fun publishLocalLevel() {
        val now = System.currentTimeMillis()
        val muted = _ui.value.muted || _ui.value.deafened
        val level = if (muted) 0f else VoiceLevelMath.quantize(sinkLevel)
        synchronized(levelLock) {
            val current = _levels.value
            val speaking = !muted && VoiceLevelMath.isSpeaking(level)
            if (level == current.localLevel && speaking == current.localSpeaking) return
            // At most one publish per 40 ms while speaking; a drop to
            // silence always publishes at once so the ring stops with the
            // voice instead of trailing it.
            if (level > 0f && now - lastSinkPublishAt < 40) return
            lastSinkPublishAt = now
            val id = localIdentity
            _levels.value = current.copy(
                localLevel = level,
                localSpeaking = speaking,
                levels = if (id != null) current.levels + (id to level) else current.levels,
                speaking = when {
                    id == null -> current.speaking
                    speaking -> current.speaking + id
                    else -> current.speaking - id
                },
            )
        }
    }

    /** Attach the level sink to the current local track, if it changed.
     *  The track only exists after the microphone is first enabled, so
     *  this runs after join, after unmute and from the 1 s poller. */
    private fun attachLevelSink(r: Room) {
        if (localIdentity == null) {
            localIdentity = r.localParticipant.identity?.value
                ?: r.localParticipant.sid?.value
        }
        val track = r.localParticipant
            .getTrackPublication(Track.Source.MICROPHONE)?.track as? LocalAudioTrack
        if (track === localTrack) return
        localTrack?.let { old -> runCatching { old.removeSink(levelSink) } }
        localTrack = track
        sinkLevel = 0f
        if (track != null) {
            runCatching { track.addSink(levelSink) }
                .onFailure { SohBatLog.log("level_sink_error", it.javaClass.simpleName) }
        }
    }

    private val _ui = MutableStateFlow(CallUiState())
    val ui: StateFlow<CallUiState> = _ui
    private val _levels = MutableStateFlow(VoiceLevels())
    val levels: StateFlow<VoiceLevels> = _levels
    val inCall: Boolean get() = _ui.value.state != CallState.IDLE &&
        _ui.value.state != CallState.ERROR && _ui.value.state != CallState.DISCONNECTED

    /**
     * Join runs in the manager's own scope, not the caller's. If the user
     * leaves the screen (or the Activity is destroyed) while connecting,
     * cancelling the UI coroutine must not cancel the call with it.
     */
    suspend fun join(
        context: Context, channel: Channel, token: VoiceToken,
        startMuted: Boolean = false, micSettings: MicSettings = MicSettings(),
    ) {
        scope.async {
            joinInternal(context.applicationContext, channel, token, startMuted, micSettings)
        }.await()
    }

    private suspend fun joinInternal(
        ctx: Context, channel: Channel, token: VoiceToken,
        startMuted: Boolean, micSettings: MicSettings,
    ) {
        joinMutex.withLock {
            appContext = ctx
            // The microphone FGS cannot be created without RECORD_AUDIO on
            // Android 14+, and a stale UI permission flag is not proof.
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                SohBatLog.log("call_join_no_mic_permission")
                throw IllegalStateException("دسترسی میکروفون داده نشده است.")
            }
            leaveInternal(stopService = false)
            val gen = ++generation
            _ui.value = CallUiState(state = CallState.CONNECTING, channelName = channel.name,
                channelId = channel.id, canSpeak = token.canSpeak,
                muted = startMuted || !token.canSpeak)
            try {
                // Foreground service first, while still in foreground.
                ContextCompat.startForegroundService(
                    ctx, Intent(ctx, CallForegroundService::class.java)
                        .putExtra(CallForegroundService.EXTRA_CHANNEL, channel.name)
                )
                val r = LiveKit.create(
                    ctx,
                    RoomOptions(
                        adaptiveStream = true,
                        dynacast = true,
                        audioTrackCaptureDefaults = AudioProfile.capture(micSettings),
                        audioTrackPublishDefaults = AudioProfile.publish(micSettings),
                    )
                )
                room = r
                observeEvents(r)
                r.connect(token.url, token.token)
                if (gen != generation || room !== r) {
                    // User hung up while connecting; do not revive the call.
                    runCatching { r.disconnect() }
                    runCatching { r.release() }
                    return
                }
                r.localParticipant.setMicrophoneEnabled(!startMuted && token.canSpeak)
                localIdentity = r.localParticipant.identity?.value
                    ?: r.localParticipant.sid?.value
                attachLevelSink(r)
                _ui.value = _ui.value.copy(state = CallState.CONNECTED, error = null,
                    muted = startMuted || !token.canSpeak,
                    startedAtMillis = System.currentTimeMillis())
                SohBatLog.log("call_connected", "channel=${channel.id}")
                refreshParticipants(r)
                startPolling(r)
                startLevels(r)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SohBatLog.log("call_connect_error", "type=${e.javaClass.simpleName}")
                leaveInternal(stopService = true)
                _ui.value = CallUiState(
                    state = CallState.ERROR,
                    channelName = channel.name,
                    channelId = channel.id,
                    error = "اتصال صدا برقرار نشد. اینترنت را بررسی کن و دوباره تلاش کن.",
                )
                throw e
            }
        }
    }

    private fun observeEvents(r: Room) {
        eventJob?.cancel()
        eventJob = scope.launch {
            r.events.events.collect { event ->
                if (room !== r) return@collect
                when (event) {
                    is RoomEvent.Reconnecting -> {
                        _ui.value = _ui.value.copy(state = CallState.RECONNECTING)
                        SohBatLog.log("call_reconnecting")
                    }
                    is RoomEvent.Reconnected -> {
                        _ui.value = _ui.value.copy(state = CallState.CONNECTED)
                        SohBatLog.log("call_reconnected")
                        applyDeafen(r)
                        refreshParticipants(r)
                    }
                    is RoomEvent.Disconnected -> {
                        // Final disconnect (network gone for good, server
                        // leave, token expired). LiveKit already retried
                        // internally; keeping the FGS, wake lock and poller
                        // alive after this point only drains battery and
                        // blocks rejoining.
                        SohBatLog.log("call_disconnected")
                        val name = _ui.value.channelName
                        leaveInternal(stopService = true)
                        _ui.value = CallUiState(
                            state = CallState.ERROR,
                            channelName = name,
                            error = "تماس قطع شد. اینترنت را بررسی کن و دوباره وارد شو.",
                        )
                    }
                    else -> {
                        // New or changed remote tracks must inherit deafen.
                        applyDeafen(r)
                        refreshParticipants(r)
                    }
                }
            }
        }
    }

    private fun startPolling(r: Room) {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (true) {
                refreshParticipants(r)
                // The local track appears on first unmute and can be
                // replaced; keep the level sink attached to the live one.
                attachLevelSink(r)
                // General state (quality, mute) at 1 s. Voice levels have
                // their own fast path; this loop stays cheap.
                delay(1000)
            }
        }
    }

    /**
     * Remote levels only exist as the server-computed audioLevel, so they
     * are polled at 200 ms and can still trail the voice a little; that
     * is a LiveKit server property, not something polling faster fixes.
     * The local level comes from the capture sink instead and is never
     * overwritten here while the sink is alive. If a device/SDK path
     * never delivers sink samples, the local level falls back to the
     * server value after one second of sink silence.
     */
    private fun startLevels(r: Room) {
        levelJob?.cancel()
        levelJob = scope.launch {
            while (true) {
                if (room !== r) break
                if (_levels.subscriptionCount.value == 0) {
                    delay(500)
                    continue
                }
                val local = r.localParticipant
                val muted = _ui.value.muted || _ui.value.deafened
                fun q(level: Float) = VoiceLevelMath.quantize(level)
                val levels = HashMap<String, Float>()
                val speaking = HashSet<String>()
                r.remoteParticipants.values.forEach { p ->
                    val id = p.identity?.value ?: p.sid?.value ?: return@forEach
                    val micMuted = p.getTrackPublication(Track.Source.MICROPHONE)?.muted ?: true
                    levels[id] = if (micMuted) 0f else q(p.audioLevel)
                    if (p.isSpeaking && !micMuted) speaking.add(id)
                }
                synchronized(levelLock) {
                    val current = _levels.value
                    val sinkAlive = System.currentTimeMillis() - lastSinkAtMillis < 1000
                    val localLevel: Float
                    val localSpeaking: Boolean
                    if (sinkAlive) {
                        localLevel = current.localLevel
                        localSpeaking = current.localSpeaking
                    } else {
                        localLevel = if (muted) 0f else q(local.audioLevel)
                        localSpeaking = local.isSpeaking && !muted
                    }
                    val id = localIdentity
                    if (id != null) {
                        levels[id] = localLevel
                        if (localSpeaking) speaking.add(id)
                    }
                    val next = VoiceLevels(localLevel, localSpeaking, levels, speaking)
                    if (next != current) _levels.value = next
                }
                delay(200)
            }
        }
    }

    private fun refreshParticipants(r: Room) {
        if (room !== r) return
        val local = r.localParticipant
        val all = listOf(local) + r.remoteParticipants.values.toList()
        val list = all.map { p ->
            val mic = p.getTrackPublication(Track.Source.MICROPHONE)
            ParticipantUi(
                identity = p.identity?.value ?: p.sid?.value ?: "?",
                name = p.name?.takeIf { it.isNotBlank() } ?: (p.identity?.value ?: "کاربر"),
                // Speaking/level live in the fast levels flow, not here,
                // so this list only changes on real membership changes.
                speaking = false,
                audioLevel = 0f,
                muted = mic?.muted ?: true,
                quality = AudioProfile.qualityLabel(p.connectionQuality),
                isLocal = p === local,
            )
        }
        val quality = AudioProfile.qualityLabel(local.connectionQuality)
        // Publish only on a real change. Rewriting identical state every
        // poll recomposed the whole home screen and felt like heavy lag.
        if (list != _ui.value.participants || quality != _ui.value.quality) {
            _ui.value = _ui.value.copy(participants = list, quality = quality)
        }
    }

    fun setMuted(muted: Boolean) {
        val r = room ?: return
        // Listen-only: the token cannot publish, so unmuting is refused
        // here too instead of showing a live mic that sends nothing.
        val effective = muted || !_ui.value.canSpeak
        _ui.value = _ui.value.copy(muted = effective)
        scope.launch {
            // Serialised: rapid taps must not race publish/unpublish, and
            // the last desired state is what gets applied.
            micMutex.withLock {
                if (room !== r) return@withLock
                runCatching {
                    r.localParticipant.setMicrophoneEnabled(!_ui.value.muted && !_ui.value.deafened)
                    attachLevelSink(r)
                    if (_ui.value.muted || _ui.value.deafened) {
                        sinkLevel = 0f
                        publishLocalLevel()
                    }
                }.onFailure { SohBatLog.log("mic_toggle_error", it.javaClass.simpleName) }
            }
        }
    }

    fun setDeafened(deafened: Boolean) {
        _ui.value = _ui.value.copy(deafened = deafened)
        room?.let { applyDeafen(it) }
        if (deafened) setMuted(true)
    }

    /**
     * Deafen silences the remote tracks themselves. The old implementation
     * muted the whole STREAM_VOICE_CALL, which stayed muted after hangup
     * and affected other apps' calls.
     */
    private fun applyDeafen(r: Room) {
        if (room !== r) return
        val volume = if (_ui.value.deafened) 0.0 else 1.0
        val tracks = r.remoteParticipants.values.mapNotNull { p ->
            p.getTrackPublication(Track.Source.MICROPHONE)?.track as? RemoteAudioTrack
        }
        if (tracks.isEmpty()) return
        // setVolume blocks on the RTC thread; keep it off the main thread.
        scope.launch(Dispatchers.Default) {
            tracks.forEach { track -> runCatching { track.setVolume(volume) } }
        }
    }

    fun leave() {
        SohBatLog.log("call_leave")
        generation++
        leaveInternal(stopService = true)
        _ui.value = CallUiState()
    }

    /** The FGS could not be promoted; a call without it dies in background. */
    fun onForegroundServiceFailed() {
        if (!inCall) return
        SohBatLog.log("call_fgs_failed")
        val name = _ui.value.channelName
        generation++
        leaveInternal(stopService = true)
        _ui.value = CallUiState(
            state = CallState.ERROR,
            channelName = name,
            error = "تماس در پس‌زمینه نگه داشته نمی‌شود. دسترسی میکروفون را بررسی کن.",
        )
    }

    private fun leaveInternal(stopService: Boolean) {
        pollJob?.cancel(); pollJob = null
        levelJob?.cancel(); levelJob = null
        localTrack?.let { track -> runCatching { track.removeSink(levelSink) } }
        localTrack = null
        localIdentity = null
        sinkLevel = 0f
        lastSinkAtMillis = 0L
        synchronized(levelLock) { _levels.value = VoiceLevels() }
        eventJob?.cancel(); eventJob = null
        val r = room
        room = null
        if (r != null) {
            runCatching { r.disconnect() }
            // release() frees the PeerConnectionFactory, EglBase and the
            // network callback. Skipping it leaks a callback per call and
            // eventually crashes with TooManyRequestsException.
            runCatching { r.release() }
        }
        if (stopService) {
            appContext?.let { ctx ->
                runCatching { ctx.stopService(Intent(ctx, CallForegroundService::class.java)) }
            }
        }
    }
}
