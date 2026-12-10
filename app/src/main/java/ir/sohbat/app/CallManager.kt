package ir.sohbat.app

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat
import io.livekit.android.LiveKit
import io.livekit.android.RoomOptions
import io.livekit.android.events.RoomEvent
import io.livekit.android.room.Room
import io.livekit.android.room.participant.AudioTrackPublishDefaults
import io.livekit.android.room.participant.ConnectionQuality
import io.livekit.android.room.participant.Participant
import io.livekit.android.room.track.LocalAudioTrackOptions
import io.livekit.android.room.track.RemoteAudioTrack
import io.livekit.android.room.track.Track
import io.livekit.android.util.flow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class CallState { IDLE, CONNECTING, CONNECTED, RECONNECTING, DISCONNECTED, ERROR }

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
 */
object CallManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var room: Room? = null
    private var pollJob: Job? = null
    private var eventJob: Job? = null
    private var audioFocus: AudioFocusRequest? = null
    private var appContext: Context? = null

    private val _ui = MutableStateFlow(CallUiState())
    val ui: StateFlow<CallUiState> = _ui
    val inCall: Boolean get() = _ui.value.state != CallState.IDLE

    suspend fun join(context: Context, channel: Channel, token: VoiceToken) {
        val ctx = context.applicationContext
        appContext = ctx
        leaveInternal(stopService = false)
        _ui.value = CallUiState(state = CallState.CONNECTING, channelName = channel.name)
        // Foreground service first, while still in foreground.
        ContextCompat.startForegroundService(
            ctx, Intent(ctx, CallForegroundService::class.java)
                .putExtra(CallForegroundService.EXTRA_CHANNEL, channel.name)
        )
        requestAudioFocus(ctx)
        try {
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
            r.localParticipant.setMicrophoneEnabled(true)
            _ui.value = _ui.value.copy(state = CallState.CONNECTED, error = null)
            SohBatLog.log("call_connected", "channel=${channel.id}")
            startPolling(r)
        } catch (e: Exception) {
            SohBatLog.log("call_connect_error", "type=${e.javaClass.simpleName}")
            _ui.value = _ui.value.copy(
                state = CallState.ERROR,
                error = "اتصال صدا برقرار نشد. اینترنت را بررسی کن و دوباره تلاش کن."
            )
            leaveInternal(stopService = true)
            throw e
        }
    }

    private fun observeEvents(r: Room) {
        eventJob?.cancel()
        eventJob = scope.launch {
            r.events.events.collect { event ->
                when (event) {
                    is RoomEvent.Reconnecting -> {
                        _ui.value = _ui.value.copy(state = CallState.RECONNECTING)
                        SohBatLog.log("call_reconnecting")
                    }
                    is RoomEvent.Reconnected -> {
                        _ui.value = _ui.value.copy(state = CallState.CONNECTED)
                        SohBatLog.log("call_reconnected")
                        applyDeafen()
                    }
                    is RoomEvent.Disconnected -> {
                        if (_ui.value.state != CallState.IDLE) {
                            _ui.value = _ui.value.copy(state = CallState.DISCONNECTED)
                            SohBatLog.log("call_disconnected")
                        }
                    }
                    else -> refreshParticipants(r)
                }
            }
        }
    }

    private fun startPolling(r: Room) {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (true) {
                refreshParticipants(r)
                delay(500)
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
                speaking = p.isSpeaking,
                // Quantised so tiny level jitter does not rebuild the UI.
                audioLevel = (p.audioLevel * 10).toInt() / 10f,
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
            runCatching { r.localParticipant.setMicrophoneEnabled(!muted && !_ui.value.deafened) }
                .onFailure { SohBatLog.log("mic_toggle_error", it.javaClass.simpleName) }
        }
    }

    fun setDeafened(deafened: Boolean) {
        _ui.value = _ui.value.copy(deafened = deafened)
        applyDeafen()
        if (deafened) setMuted(true)
    }

    private fun applyDeafen() {
        val r = room ?: return
        val ctx = appContext ?: return
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.adjustStreamVolume(
            AudioManager.STREAM_VOICE_CALL,
            if (_ui.value.deafened) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE,
            0,
        )
    }

    fun leave() {
        SohBatLog.log("call_leave")
        leaveInternal(stopService = true)
        _ui.value = CallUiState()
    }

    private fun leaveInternal(stopService: Boolean) {
        pollJob?.cancel(); pollJob = null
        eventJob?.cancel(); eventJob = null
        runCatching { room?.disconnect() }
        room = null
        abandonAudioFocus()
        if (stopService) {
            appContext?.let { it.stopService(Intent(it, CallForegroundService::class.java)) }
        }
    }

    private fun requestAudioFocus(ctx: Context) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.mode = AudioManager.MODE_IN_COMMUNICATION
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener { change ->
                    SohBatLog.log("audio_focus", "change=$change")
                }
                .build()
            audioFocus = req
            am.requestAudioFocus(req)
        }
    }

    private fun abandonAudioFocus() {
        val ctx = appContext ?: return
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocus?.let { am.abandonAudioFocusRequest(it) }
        }
        audioFocus = null
        am.mode = AudioManager.MODE_NORMAL
    }
}
