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
import io.livekit.android.room.track.LocalAudioTrackOptions
import io.livekit.android.room.track.RemoteAudioTrack
import io.livekit.android.room.track.Track
import io.livekit.android.util.flow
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
    val participants: List<ParticipantUi> = emptyList(),
    val muted: Boolean = false,
    val deafened: Boolean = false,
    val quality: String = "نامشخص",
    val error: String? = null,
    val startedAtMillis: Long = 0L,
)

/** Audio profile tuned for weak networks: speech bitrate ceiling, DTX + RED on. */
object AudioProfile {
    const val MAX_BITRATE = 48_000
    fun capture() = LocalAudioTrackOptions(
        noiseSuppression = true, echoCancellation = true, autoGainControl = true,
        highPassFilter = true, typingNoiseDetection = true,
    )
    fun publish() = AudioTrackPublishDefaults(audioBitrate = MAX_BITRATE, dtx = true, red = true)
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
    suspend fun join(context: Context, channel: Channel, token: VoiceToken, startMuted: Boolean = false) {
        scope.async { joinInternal(context.applicationContext, channel, token, startMuted) }.await()
    }

    private suspend fun joinInternal(ctx: Context, channel: Channel, token: VoiceToken, startMuted: Boolean) {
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
            _ui.value = CallUiState(state = CallState.CONNECTING, channelName = channel.name, muted = startMuted)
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
                        audioTrackCaptureDefaults = AudioProfile.capture(),
                        audioTrackPublishDefaults = AudioProfile.publish(),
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
                r.localParticipant.setMicrophoneEnabled(!startMuted)
                _ui.value = _ui.value.copy(state = CallState.CONNECTED, error = null,
                    muted = startMuted, startedAtMillis = System.currentTimeMillis())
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
                // General state (quality, mute) at 1 s. Voice levels have
                // their own fast path below; this loop stays cheap.
                delay(1000)
            }
        }
    }

    /** LiveKit has no fast level event, so levels are read every 100 ms
     *  into their own flow. Quantised to 0.05 and published only on change;
     *  with no UI collector (background) it idles at 500 ms checks. */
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
                fun q(level: Float) = ((level.coerceIn(0f, 1f) * 20).toInt() / 20f)
                val levels = HashMap<String, Float>()
                val speaking = HashSet<String>()
                (listOf(local) + r.remoteParticipants.values).forEach { p ->
                    val id = p.identity?.value ?: p.sid?.value ?: return@forEach
                    val micMuted = p.getTrackPublication(Track.Source.MICROPHONE)?.muted ?: true
                    levels[id] = if (micMuted) 0f else q(p.audioLevel)
                    if (p.isSpeaking && !micMuted) speaking.add(id)
                }
                val next = VoiceLevels(
                    localLevel = if (muted) 0f else q(local.audioLevel),
                    localSpeaking = local.isSpeaking && !muted,
                    levels = levels,
                    speaking = speaking,
                )
                if (next != _levels.value) _levels.value = next
                delay(100)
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
        _ui.value = _ui.value.copy(muted = muted)
        scope.launch {
            // Serialised: rapid taps must not race publish/unpublish, and
            // the last desired state is what gets applied.
            micMutex.withLock {
                if (room !== r) return@withLock
                runCatching {
                    r.localParticipant.setMicrophoneEnabled(!_ui.value.muted && !_ui.value.deafened)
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
        _levels.value = VoiceLevels()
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
