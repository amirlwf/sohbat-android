package ir.sohbat.app

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Bundle
import android.provider.Settings
import android.view.HapticFeedbackConstants
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Warm night-room identity from DESIGN.md: charcoal ground, bone text,
// saffron only for voice activity and the primary action, teal only for
// connection health. Vazirmatn is embedded (OFL, see assets/fonts/OFL.txt)
// because Persian legibility at small sizes is the product's voice.
private val Charcoal = Color(0xFF14100D)
private val CharcoalTop = Color(0xFF211912)
private val SurfaceC = Color(0xFF261E17)
private val SurfaceHigh = Color(0xFF32261B)
private val StrokeC = Color(0xFF453626)
private val Bone = Color(0xFFF6EDDC)
private val Muted = Color(0xFFC9B696)
private val Saffron = Color(0xFFF5A623)
private val SaffronDeep = Color(0xFFD97E06)
private val OnSaffron = Color(0xFF2A1700)
private val Teal = Color(0xFF4FB8A2)
private val Danger = Color(0xFFE4572E)

/** Product version. Displayed LTR-isolated so «0.1» never bidi-scrambles. */
const val APP_VERSION = "0.1"
const val APP_VERSION_LABEL = "SohBat 0.1"

/** Motion serves state and touch feedback only (MOTION 2). When the system
 *  animator scale is off, every entrance and loop below becomes instant. */
@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/** No staggered card entrances any more: eight delayed fades on the
 *  settings screen were recomposing and redrawing cards while the user
 *  scrolled, which read as ghosting text. Cards appear in one frame. */

/** Press compression for primary and call controls. Returns the interaction
 *  source to hand to the button so press state is real, not simulated. */
@Composable
private fun rememberPressScale(): Pair<MutableInteractionSource, Modifier> {
    val reduced = rememberReducedMotion()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && !reduced) 0.97f else 1f,
        tween(90, easing = FastOutSlowInEasing),
        label = "pressScale",
    )
    return interaction to Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
}

private val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_extrabold, FontWeight.ExtraBold),
)

// Vazirmatn needs generous line height or the tops and bottoms of Persian
// glyphs clip; every style keeps roughly 1.7x line height.
private fun sohbatTypography() = Typography(
    displaySmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, lineHeight = 52.sp),
    headlineMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.ExtraBold, fontSize = 25.sp, lineHeight = 42.sp),
    titleLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 34.sp),
    titleMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 28.sp),
    bodyLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 29.sp),
    bodyMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 14.5.sp, lineHeight = 26.sp),
    bodySmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 23.sp),
    labelLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 26.sp),
    labelMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 22.sp),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Built once: recreating the colour scheme and typography on
            // every root recomposition was pure waste on the login screen.
            val colorScheme = remember {
                darkColorScheme(
                    primary = Saffron, onPrimary = OnSaffron,
                    background = Charcoal, onBackground = Bone,
                    surface = SurfaceC, onSurface = Bone,
                    surfaceVariant = SurfaceHigh, onSurfaceVariant = Muted,
                    outline = StrokeC, error = Danger,
                )
            }
            val typography = remember { sohbatTypography() }
            MaterialTheme(colorScheme = colorScheme, typography = typography) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    // Surface sets the default content colour to bone. Without
                    // it, text outside cards fell back to black on charcoal.
                    Surface(color = Charcoal, contentColor = Bone, modifier = Modifier.fillMaxSize()) {
                        val ground = remember {
                            Brush.verticalGradient(listOf(CharcoalTop, Charcoal, Charcoal))
                        }
                        Box(Modifier.fillMaxSize().background(ground)) { SohBatRoot() }
                    }
                }
            }
        }
    }
}

private enum class Screen { AUTH, HOME, SETTINGS, CHAT }

@Composable
private fun SohBatRoot() {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val api = remember { Api(prefs) }
    // Cold start paints from the cached profile in the first frame; the
    // session is validated in the background instead of holding a loading
    // screen for a network round trip.
    var user by remember {
        mutableStateOf(if (prefs.token != null) prefs.cachedUser else null)
    }
    var screen by remember {
        mutableStateOf(if (user != null) Screen.HOME else Screen.AUTH)
    }
    var loading by remember { mutableStateOf(prefs.token != null && user == null) }
    var chatChannel by remember { mutableStateOf<Channel?>(null) }
    var chatCommunityName by remember { mutableStateOf("") }
    var chatPermissions by remember { mutableStateOf(MemberPermissions()) }
    var micGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var micAsked by remember { mutableStateOf(false) }
    // One multiple-permission request: launching two single-permission
    // launchers back to back can drop the second dialog, which left the
    // ongoing-call notification hidden on Android 13+.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        micGranted = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        micAsked = true
        SohBatLog.log("permissions", "mic=$micGranted")
    }
    fun requestCallPermissions() {
        val wanted = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) wanted += Manifest.permission.POST_NOTIFICATIONS
        if (Build.VERSION.SDK_INT >= 31) wanted += Manifest.permission.BLUETOOTH_CONNECT
        permissionLauncher.launch(wanted.toTypedArray())
    }
    // Permission can be revoked in system settings while backgrounded;
    // re-check on every resume so the UI never trusts a stale flag.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                micGranted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    LaunchedEffect(Unit) {
        // Avatar cache setup touches disk: off the main thread, and it
        // never gates the first frame.
        launch(Dispatchers.IO) { AvatarStore.init(context, api, prefs.server) }
        if (prefs.token != null) {
            runCatching { api.me() }
                .onSuccess {
                    user = it
                    if (screen == Screen.AUTH) screen = Screen.HOME
                }
                .onFailure { error ->
                    // Only a real auth rejection signs the user out. A dead
                    // network or a down server used to wipe the session.
                    if (error is ApiException && error.status == 401) {
                        prefs.token = null
                        prefs.cachedUser = null
                        user = null
                        screen = Screen.AUTH
                    }
                }
            loading = false
        }
    }
    LaunchedEffect(Unit) {
        // Smart update check on every entry, but after the first frames
        // have settled so it never competes with cold start.
        delay(1500)
        update = UpdateChecker.check(APP_VERSION)
    }

    update?.let { info ->
        AlertDialog(
            onDismissRequest = { update = null },
            containerColor = SurfaceC,
            title = { Text("نسخه تازه صحبت", color = Bone, style = MaterialTheme.typography.titleLarge) },
            text = {
                Text("نسخه ${info.version} منتشر شده است. می‌خواهی دانلودش کنی؟",
                    color = Muted, style = MaterialTheme.typography.bodyMedium)
            },
            confirmButton = {
                Button(onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl)))
                    }.onFailure { SohBatLog.log("update_open_error", it.javaClass.simpleName) }
                    update = null
                }, colors = ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = OnSaffron),
                    modifier = Modifier.heightIn(min = 48.dp)) { Text("دانلود") }
            },
            dismissButton = {
                TextButton(onClick = { update = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("بعداً", color = Muted)
                }
            },
        )
    }

    if (!micGranted && !micAsked && !loading) {
        AlertDialog(
            onDismissRequest = { micAsked = true },
            containerColor = SurfaceC,
            icon = { Icon(Icons.Filled.Mic, contentDescription = null, tint = Saffron, modifier = Modifier.size(30.dp)) },
            title = { Text("دسترسی میکروفون", style = MaterialTheme.typography.titleLarge) },
            text = { Text("برای تماس صوتی در صحبت به دسترسی میکروفون نیاز است. بدون آن صدای تو به بقیه نمی‌رسد.", color = Muted) },
            confirmButton = {
                Button(onClick = { requestCallPermissions() },
                    colors = ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = OnSaffron),
                    modifier = Modifier.heightIn(min = 48.dp)) { Text("اجازه میکروفون") }
            },
            dismissButton = { TextButton(onClick = { micAsked = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("فعلاً نه", color = Muted) } }
        )
    }

    // System back returns home from settings/chat instead of leaving the
    // app (there was no BackHandler at all).
    BackHandler(enabled = screen == Screen.SETTINGS || screen == Screen.CHAT) {
        screen = Screen.HOME
    }

    val reducedMotion = rememberReducedMotion()
    // Loading is its own target so leaving it also transitions cleanly.
    val target = if (loading) "loading" else screen.name
    AnimatedContent(
        target,
        transitionSpec = {
            // Fade-through on an opaque ground: the old screen fully
            // leaves before the new one arrives. The previous crossfade
            // kept both texts readable on top of each other (ghosting).
            if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            else fadeIn(tween(180, delayMillis = 90, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(90))
        },
        label = "screen",
    ) { s ->
        // Opaque charcoal under every screen: nothing shows through.
        Box(Modifier.fillMaxSize().background(Charcoal)) {
            when {
                s == "loading" -> LoadingState()
                s == Screen.AUTH.name || user == null ->
                    AuthScreen(prefs, api) { u -> user = u; screen = Screen.HOME }
                s == Screen.SETTINGS.name -> SettingsScreen(prefs, api, user!!,
                    onUserUpdated = { user = it },
                    onBack = { screen = Screen.HOME },
                    onLogout = {
                        CallManager.leave(); prefs.token = null; prefs.cachedUser = null
                        user = null; screen = Screen.AUTH
                    })
                s == Screen.CHAT.name && chatChannel != null -> ChatScreen(
                    api = api, user = user!!, channel = chatChannel!!,
                    communityName = chatCommunityName,
                    permissions = if (user!!.isAdmin) MemberPermissions.ALL else chatPermissions,
                    onBack = { screen = Screen.HOME },
                )
                else -> HomeScreen(prefs, api, user!!, micGranted,
                    onRequestMic = { requestCallPermissions() },
                    onSettings = { screen = Screen.SETTINGS },
                    onOpenChat = { channel, communityName, permissions ->
                        chatChannel = channel
                        chatCommunityName = communityName
                        chatPermissions = permissions
                        screen = Screen.CHAT
                    })
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        PulseBars(active = true, level = 0.65f, big = true)
        Spacer(Modifier.height(18.dp))
        Text("در حال آماده شدن صحبت", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(14.dp))
        CircularProgressIndicator(color = Saffron, modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
    }
}

/** The identity motif: uneven voice-pulse bars. Motion only mirrors real
 *  speaking level or a live state, never decoration on a loop. */
@Composable
fun PulseBars(
    active: Boolean, level: Float, modifier: Modifier = Modifier, big: Boolean = false,
    connecting: Boolean = false,
) {
    val heights = listOf(12, 26, 40, 20, 31)
    val unit = if (big) 1.5f else 1f
    // The level arriving here is already smoothed at the source (fast
    // attack, slower release in VoiceLevelMath). Animating it again in
    // Compose only added delay and a per-frame animation object, so the
    // bars now follow the real voice level in the same frame.
    val smoothLevel = level.coerceIn(0f, 1f)
    val barColor = if (active || connecting) Saffron else Muted.copy(alpha = 0.55f)
    Row(modifier.semantics {
            contentDescription = when {
                connecting -> "در حال اتصال"
                active -> "صدا فعال است"
                else -> "صدا ساکت است"
            }
        },
        horizontalArrangement = Arrangement.spacedBy((4 * unit).dp),
        verticalAlignment = Alignment.CenterVertically) {
        heights.forEach { h ->
            val target = when {
                connecting -> h * unit * 0.7f
                active -> h * unit * (0.45f + smoothLevel * 0.95f)
                else -> 9f * unit
            }
            Box(
                Modifier.width((5.5f * unit).dp).height(target.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun BrandMark(compact: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // The real SohBat logo inside the app, same asset as the launcher.
        Image(
            painter = painterResource(R.drawable.sohbat_logo),
            contentDescription = "لوگوی صحبت",
            modifier = Modifier.size(if (compact) 48.dp else 60.dp).clip(RoundedCornerShape(14.dp)),
        )
        Spacer(Modifier.width(13.dp))
        Column {
            Text("صحبت", color = Bone,
                style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium)
            // Latin version isolated LTR: inside the RTL column the mixed
            // «SohBat ۰٫۱» rendered as an unreadable scramble.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(APP_VERSION_LABEL, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SohBatField(
    value: String, onChange: (String) -> Unit, label: String,
    icon: ImageVector, ltr: Boolean = false, password: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
) {
    // Latin values (server, username, codes) stay LTR inside the RTL screen.
    // No content lambda is allocated per recomposition any more.
    if (ltr) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            SohBatFieldContent(value, onChange, label, icon, password, keyboard)
        }
    } else {
        SohBatFieldContent(value, onChange, label, icon, password, keyboard)
    }
}

@Composable
private fun SohBatFieldContent(
    value: String, onChange: (String) -> Unit, label: String,
    icon: ImageVector, password: Boolean, keyboard: KeyboardType,
) {
    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Saffron, unfocusedBorderColor = StrokeC,
        focusedLabelColor = Saffron, unfocusedLabelColor = Muted,
        focusedContainerColor = SurfaceHigh, unfocusedContainerColor = SurfaceC,
        cursorColor = Saffron,
    )
    val transformation = remember(password) {
        if (password) PasswordVisualTransformation()
        else androidx.compose.ui.text.input.VisualTransformation.None
    }
    val options = remember(keyboard) { KeyboardOptions(keyboardType = keyboard) }
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = true,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = Muted) },
        visualTransformation = transformation,
        keyboardOptions = options,
        shape = RoundedCornerShape(16.dp),
        colors = colors,
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
    )
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean = true, busy: Boolean = false, onClick: () -> Unit) {
    val (interaction, pressModifier) = rememberPressScale()
    Button(
        onClick = onClick, enabled = enabled && !busy,
        interactionSource = interaction,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = OnSaffron,
            disabledContainerColor = SurfaceHigh, disabledContentColor = Muted),
        modifier = Modifier.fillMaxWidth().height(56.dp).then(pressModifier),
    ) {
        // Instant spinner: an AnimatedVisibility here re-laid-out the
        // button on every busy change and read as login lag.
        if (busy) {
            CircularProgressIndicator(color = OnSaffron, modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
            Spacer(Modifier.width(10.dp))
        }
        // Plain text swap: AnimatedContent overlapped old and new labels
        // during the login/register switch and read as lag.
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun ErrorNote(message: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(Danger.copy(alpha = 0.14f)).border(1.dp, Danger.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(Danger))
        Spacer(Modifier.width(10.dp))
        Text(message, color = Bone, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Subtle haptic plus a short generated tone. No audio file, no stream
 *  hijack: notification stream at low volume, released right after. */
@Composable
private fun rememberFeedback(prefs: Prefs): (Int) -> Unit {
    val view = LocalView.current
    return remember(prefs, view) {
        { tone: Int ->
            if (prefs.feedback) {
                runCatching { view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }
                runCatching {
                    val generator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 35)
                    generator.startTone(tone, 70)
                    Handler(Looper.getMainLooper()).postDelayed({ generator.release() }, 160)
                }
            }
        }
    }
}

@Composable
private fun SettingToggle(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Bone, style = MaterialTheme.typography.bodyLarge)
            Text(hint, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnSaffron, checkedTrackColor = Saffron,
                uncheckedThumbColor = Muted, uncheckedTrackColor = Charcoal,
                uncheckedBorderColor = StrokeC,
            ),
        )
    }
}

/** Full-screen square crop editor: drag to move, pinch or slider to zoom.
 *  The frame is fixed and always fully covered by the photo. */
@Composable
private fun AvatarCropDialog(
    bitmap: Bitmap,
    busy: Boolean,
    error: String?,
    onCancel: () -> Unit,
    onConfirm: (AvatarCropMath.CropRect) -> Unit,
) {
    val density = LocalDensity.current
    val transformState = remember(bitmap) { mutableStateOf<AvatarCropMath.Transform?>(null) }
    var transform by transformState
    DisposableEffect(bitmap) { onDispose { bitmap.recycle() } }
    Dialog(
        onDismissRequest = { if (!busy) onCancel() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(color = Charcoal, modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                val frameDp = minOf(maxWidth, maxHeight * 0.5f, 430.dp)
                val framePx = with(density) { frameDp.toPx() }
                LaunchedEffect(bitmap, framePx) {
                    val current = transform
                    transform = if (current == null) {
                        AvatarCropMath.centered(framePx, bitmap.width, bitmap.height)
                    } else {
                        AvatarCropMath.clampOffset(
                            framePx, bitmap.width, bitmap.height,
                            current.zoom, current.offsetX, current.offsetY)
                    }
                }
                val t = transform ?: AvatarCropMath.centered(framePx, bitmap.width, bitmap.height)
                val scale = AvatarCropMath.coverScale(framePx, bitmap.width, bitmap.height) * t.zoom
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("برش عکس پروفایل", color = Bone, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(6.dp))
                    Text("عکس را جابه‌جا کن و با دو انگشت یا اسلایدر زوم کن تا بخش دلخواه داخل قاب باشد.",
                        color = Muted, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Box(
                        Modifier.size(frameDp).clip(RoundedCornerShape(18.dp)).background(CharcoalTop)
                            .border(2.dp, Saffron, RoundedCornerShape(18.dp))
                            .semantics { contentDescription = "قاب مربعی برش عکس؛ برای جابه‌جایی بکش و برای زوم دو انگشت را باز و بسته کن" }
                            .pointerInput(bitmap, framePx, busy) {
                                if (!busy) detectTransformGestures { centroid, pan, zoom, _ ->
                                    // Read latest state: the gesture detector
                                    // outlives recompositions during a drag.
                                    val current = transformState.value
                                        ?: AvatarCropMath.centered(framePx, bitmap.width, bitmap.height)
                                    transform = AvatarCropMath.transform(
                                        framePx, bitmap.width, bitmap.height, current,
                                        pan.x, pan.y, zoom, centroid.x, centroid.y)
                                }
                            }
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawImage(
                                image = bitmap.asImageBitmap(),
                                dstOffset = IntOffset(t.offsetX.roundToInt(), t.offsetY.roundToInt()),
                                dstSize = IntSize(
                                    (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                                    (bitmap.height * scale).roundToInt().coerceAtLeast(1)),
                                filterQuality = FilterQuality.Medium,
                            )
                            val third = size.width / 3f
                            val grid = Color.White.copy(alpha = 0.28f)
                            drawLine(grid, Offset(third, 0f), Offset(third, size.height), 1f)
                            drawLine(grid, Offset(third * 2, 0f), Offset(third * 2, size.height), 1f)
                            drawLine(grid, Offset(0f, third), Offset(size.width, third), 1f)
                            drawLine(grid, Offset(0f, third * 2), Offset(size.width, third * 2), 1f)
                            drawCircle(
                                color = Saffron.copy(alpha = 0.85f),
                                radius = size.minDimension / 2f - 2f,
                                style = Stroke(width = 2.5f),
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Circular preview of exactly what the profile shows.
                        Box(
                            Modifier.size(58.dp).clip(CircleShape).background(CharcoalTop)
                                .border(1.5.dp, StrokeC, CircleShape)
                                .semantics { contentDescription = "پیش‌نمایش دایره‌ای عکس پروفایل" }
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                val ratio = size.width / framePx
                                drawImage(
                                    image = bitmap.asImageBitmap(),
                                    dstOffset = IntOffset(
                                        (t.offsetX * ratio).roundToInt(), (t.offsetY * ratio).roundToInt()),
                                    dstSize = IntSize(
                                        (bitmap.width * scale * ratio).roundToInt().coerceAtLeast(1),
                                        (bitmap.height * scale * ratio).roundToInt().coerceAtLeast(1)),
                                    filterQuality = FilterQuality.Medium,
                                )
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text("زوم", color = Bone, style = MaterialTheme.typography.labelLarge)
                            Slider(
                                value = t.zoom,
                                onValueChange = { newZoom ->
                                    if (!busy) transform = AvatarCropMath.transform(
                                        framePx, bitmap.width, bitmap.height, t,
                                        0f, 0f, newZoom / t.zoom, framePx / 2f, framePx / 2f)
                                },
                                valueRange = 1f..AvatarCropMath.MAX_ZOOM,
                                enabled = !busy,
                                colors = SliderDefaults.colors(
                                    thumbColor = Saffron, activeTrackColor = Saffron,
                                    inactiveTrackColor = StrokeC),
                                modifier = Modifier.heightIn(min = 48.dp)
                                    .semantics { contentDescription = "زوم عکس" },
                            )
                        }
                    }
                    error?.let {
                        Spacer(Modifier.height(12.dp))
                        ErrorNote(it)
                    }
                    Spacer(Modifier.weight(1f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = onCancel, enabled = !busy,
                            modifier = Modifier.weight(1f).height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) { Text("انصراف", color = Bone, style = MaterialTheme.typography.labelLarge) }
                        Button(
                            onClick = {
                                onConfirm(AvatarCropMath.cropRect(framePx, bitmap.width, bitmap.height, t))
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1.4f).height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Saffron, contentColor = OnSaffron,
                                disabledContainerColor = SurfaceHigh, disabledContentColor = Muted),
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    color = OnSaffron, modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                                Spacer(Modifier.width(10.dp))
                            }
                            Text(if (busy) "در حال ذخیره" else "استفاده از این عکس",
                                style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthHeader() {
    BrandMark()
    Spacer(Modifier.height(16.dp))
    Text("صدای جمع‌تان، بدون دردسر.", style = MaterialTheme.typography.displaySmall)
    Spacer(Modifier.height(8.dp))
    Text("وارد سرور صحبت شو، کانال صدا را انتخاب کن و با رفیق‌ها حرف بزن. تماس وقتی از اپ بیرون می‌روی هم برقرار می‌ماند.",
        color = Muted, style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(26.dp))
}

@Composable
private fun AuthSegment(register: Boolean, onSelect: (Boolean) -> Unit) {
    // Instant colour swap: animating segment colours recomposed both
    // labels every frame and made the switch feel heavy.
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Charcoal).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf(false to "ورود", true to "ساخت حساب").forEach { (value, label) ->
            val selected = register == value
            Box(
                Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(11.dp))
                    .background(if (selected) Saffron else Color.Transparent)
                    .clickable { onSelect(value) },
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = if (selected) OnSaffron else Muted,
                    style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun RecentServersList(
    servers: List<String>,
    onSelect: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    Spacer(Modifier.height(10.dp))
    Text("سرورهای اخیر", color = Muted, style = MaterialTheme.typography.bodySmall)
    Spacer(Modifier.height(6.dp))
    servers.forEach { recent ->
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp)).background(Charcoal)
                .border(1.dp, StrokeC, RoundedCornerShape(12.dp))
                .clickable { onSelect(recent) }
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(recent, color = Bone, style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f))
            }
            IconButton(onClick = { onDelete(recent) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "حذف سرور اخیر", tint = Muted)
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun AuthScreen(prefs: Prefs, api: Api, onDone: (User) -> Unit) {
    val scope = rememberCoroutineScope()
    var register by remember { mutableStateOf(false) }
    // Explicit state holders with remembered callbacks: typing in one
    // field now recomposes only that field, not the whole form. Inline
    // lambdas made every field look changed on every keystroke.
    val serverState = remember { mutableStateOf(prefs.server) }
    val usernameState = remember { mutableStateOf("") }
    val displayNameState = remember { mutableStateOf("") }
    val passwordState = remember { mutableStateOf("") }
    val recentState = remember { mutableStateOf(prefs.recentServers) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val onServer = remember { { v: String -> serverState.value = v } }
    val onUsername = remember { { v: String -> usernameState.value = v } }
    val onDisplayName = remember { { v: String -> displayNameState.value = v } }
    val onPassword = remember { { v: String -> passwordState.value = v } }
    val onRecentSelect = remember { { v: String -> serverState.value = v } }
    val onRecentDelete = remember(prefs) {
        { v: String -> prefs.forgetServer(v); recentState.value = prefs.recentServers }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().imePadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.Center
    ) {
        // No entrance animations on the login screen: three staggered
        // fades nested inside the screen fade were the visible lag.
        AuthHeader()
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceC),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, StrokeC, RoundedCornerShape(24.dp))
        ) {
            Column(Modifier.padding(20.dp)) {
                AuthSegment(register) { register = it; error = null }
                Spacer(Modifier.height(18.dp))
                SohBatField(serverState.value, onServer, "آدرس سرور", Icons.Filled.Link, ltr = true, keyboard = KeyboardType.Uri)
                if (recentState.value.isNotEmpty()) {
                    RecentServersList(recentState.value, onRecentSelect, onRecentDelete)
                }
                Spacer(Modifier.height(12.dp))
                // Instant field swap, no height animation: the 180 ms
                // height tween re-laid-out the whole card every frame and
                // fields overlapped mid-animation. The form now changes
                // height in one frame, with no jump afterwards.
                if (register) {
                    SohBatField(displayNameState.value, onDisplayName, "نام نمایشی", Icons.Filled.Person)
                    Spacer(Modifier.height(12.dp))
                }
                SohBatField(usernameState.value, onUsername, "نام کاربری", Icons.Filled.Person, ltr = true)
                Spacer(Modifier.height(12.dp))
                SohBatField(passwordState.value, onPassword, "رمز عبور", Icons.Filled.Settings,
                    password = true, keyboard = KeyboardType.Password)
                error?.let {
                    Spacer(Modifier.height(14.dp))
                    ErrorNote(it)
                }
                Spacer(Modifier.height(20.dp))
                PrimaryButton(
                    text = if (register) "ساخت حساب و ورود" else "ورود به صحبت",
                    busy = busy,
                    enabled = serverState.value.isNotBlank() && usernameState.value.isNotBlank() && passwordState.value.isNotBlank() && (!register || displayNameState.value.isNotBlank()),
                ) {
                    busy = true; error = null; prefs.server = serverState.value; serverState.value = prefs.server
                    scope.launch {
                        runCatching {
                            if (register) api.register(usernameState.value.trim(), displayNameState.value.trim(), passwordState.value)
                            else api.login(usernameState.value.trim(), passwordState.value)
                        }.onSuccess { user ->
                            prefs.rememberServer(serverState.value)
                            onDone(user)
                        }.onFailure { error = it.message }
                        busy = false
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("اولین حساب روی هر سرور، ادمین آن سرور می‌شود.",
            color = Muted, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun SectionTitle(title: String, hint: String? = null, action: (@Composable () -> Unit)? = null) {
    // Title and hint get the full width; actions sit on their own row so
    // nothing is squeezed, clipped or wrapped mid-phrase on narrow phones.
    Column(Modifier.fillMaxWidth()) {
        Text(title, color = Bone, style = MaterialTheme.typography.titleLarge)
        hint?.let { Text(it, color = Muted, style = MaterialTheme.typography.bodySmall) }
        action?.let {
            Spacer(Modifier.height(6.dp))
            it()
        }
    }
}

@Composable
private fun EmptyState(icon: ImageVector, title: String, body: String) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(SurfaceC).border(1.dp, StrokeC, RoundedCornerShape(20.dp))
            .padding(horizontal = 22.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(SurfaceHigh), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Saffron, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(5.dp))
        Text(body, color = Muted, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Avatar(
    name: String, speaking: Boolean = false, size: Int = 48, level: Float = 0f,
    userId: String? = null, refreshKey: Int = 0,
) {
    // Ring follows the real voice level with one 80 ms tween: quiet voice
    // barely moves it, loud voice makes it stronger and slightly larger.
    // Silence or mute is calm. Cache is keyed by userId + avatarVersion.
    var photo by remember(userId, refreshKey) {
        mutableStateOf(userId?.let { AvatarStore.cached(it, refreshKey) })
    }
    LaunchedEffect(userId, refreshKey) {
        if (userId != null) photo = AvatarStore.load(userId, refreshKey) ?: photo
    }
    val reduced = rememberReducedMotion()
    // Level is smoothed at the source; no second tween here, so the ring
    // starts in the same frame as the voice.
    val ringLevel = if (speaking) level.coerceIn(0f, 1f) else 0f
    Box(Modifier.size((size + 8).dp), contentAlignment = Alignment.Center) {
        if (speaking || ringLevel > 0.01f) {
            Box(
                Modifier.size((size + 8).dp)
                    .graphicsLayer {
                        val s = if (reduced) 1f else 0.94f + ringLevel * 0.06f
                        scaleX = s; scaleY = s
                    }
                    .border(
                        (1.5f + ringLevel * 2f).dp,
                        Saffron.copy(alpha = 0.35f + ringLevel * 0.65f),
                        CircleShape,
                    )
            )
        }
        Box(
            Modifier.size(size.dp).clip(CircleShape)
                .background(SurfaceHigh)
                .border(if (speaking) 2.5.dp else 2.dp, if (speaking) Saffron else StrokeC, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            val bitmap = photo
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "عکس پروفایل $name",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(name.trim().take(1).ifBlank { "؟" }, style = MaterialTheme.typography.titleMedium, color = Bone)
            }
        }
    }
}

/** Real LiveKit connection quality as colour plus Persian label, never
 *  colour alone and never an invented number. */
@Composable
private fun QualityBadge(quality: String, compact: Boolean = false) {
    val color = when (quality) {
        "عالی", "خوب" -> Teal
        "ضعیف" -> Saffron
        "قطع" -> Danger
        else -> Muted
    }
    // Instant colour: colour plus the Persian word carry the state, and
    // a 350 ms colour animation per participant row cost frames.
    Row(
        Modifier.clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.13f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp)
            .semantics { contentDescription = "کیفیت اتصال: $quality" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(quality, color = color, style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}

/** Collects only the fast level flow, so voice ticks recompose this
 *  avatar alone, not the home screen. */
@Composable
private fun LocalVoiceAvatar(user: User, call: CallUiState) {
    val levelsState = CallManager.levels.collectAsStateWithLifecycle()
    val localLevel by remember { derivedStateOf { levelsState.value.localLevel } }
    val localSpeaking by remember { derivedStateOf { levelsState.value.localSpeaking } }
    Avatar(
        user.displayName,
        speaking = call.state == CallState.CONNECTED && localSpeaking,
        size = 54, level = localLevel,
        userId = if (user.hasAvatar) user.id else null, refreshKey = user.avatarVersion,
    )
}

@Composable
private fun LocalVoiceBars() {
    val levelsState = CallManager.levels.collectAsStateWithLifecycle()
    val localLevel by remember { derivedStateOf { levelsState.value.localLevel } }
    val localSpeaking by remember { derivedStateOf { levelsState.value.localSpeaking } }
    PulseBars(active = localSpeaking, level = localLevel)
}

@Composable
private fun HomeScreen(
    prefs: Prefs, api: Api, user: User, micGranted: Boolean,
    onRequestMic: () -> Unit, onSettings: () -> Unit,
    onOpenChat: (Channel, String, MemberPermissions) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val feedback = rememberFeedback(prefs)
    // Lifecycle-aware: no recomposition work while the app is backgrounded
    // during a call; the room itself lives in CallManager either way.
    val call by CallManager.ui.collectAsStateWithLifecycle()
    var communities by remember { mutableStateOf<List<Community>>(emptyList()) }
    var selected by remember { mutableStateOf<Community?>(null) }
    // Channels are cached per community. One shared list meant opening a
    // community first showed the previous community's channels, then
    // swapped them when the fetch landed: the card changed height twice
    // and the next card jumped over it. Keyed by id, a late fetch can
    // also never pollute another community on rapid taps.
    var channelsByCommunity by remember { mutableStateOf<Map<String, List<Channel>>>(emptyMap()) }
    var autoSelected by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(true) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var input by remember { mutableStateOf("") }
    var channelType by remember { mutableStateOf("voice") }
    var inviteCode by remember { mutableStateOf<String?>(null) }
    // Management UI state. Confirmations carry their action so every
    // destructive path goes through the same clear dialog.
    var confirmTitle by remember { mutableStateOf<String?>(null) }
    var confirmBody by remember { mutableStateOf("") }
    var confirmAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var renameKind by remember { mutableStateOf<String?>(null) }
    var renameId by remember { mutableStateOf("") }
    var renameInput by remember { mutableStateOf("") }
    var membersFor by remember { mutableStateOf<Community?>(null) }
    var invitesFor by remember { mutableStateOf<Community?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    fun confirm(title: String, body: String, action: () -> Unit) {
        confirmTitle = title; confirmBody = body; confirmAction = action
    }
    fun manage(action: suspend () -> Unit, done: () -> Unit = {}) {
        busy = true; error = null
        scope.launch {
            runCatching { action() }
                .onSuccess { done(); refresh() }
                .onFailure { error = it.message ?: "انجام نشد." }
            busy = false
        }
    }

    fun loadChannels(communityId: String) {
        scope.launch {
            val list = runCatching { api.channels(communityId) }.getOrNull() ?: return@launch
            channelsByCommunity = channelsByCommunity + (communityId to list)
            // If the voice channel we are in was deleted (by anyone),
            // leave the call cleanly instead of talking into a ghost room.
            val activeChannelId = CallManager.ui.value.channelId
            if (activeChannelId.isNotBlank() &&
                CallManager.ui.value.state != CallState.IDLE &&
                communities.isNotEmpty() &&
                communities.all { it.id in channelsByCommunity } &&
                channelsByCommunity.values.none { channels ->
                    channels.any { it.id == activeChannelId }
                }
            ) {
                CallManager.leave()
                notice = "کانال صوتی حذف شد و تماس پایان یافت."
            }
        }
    }
    fun refresh() {
        refreshing = true
        scope.launch {
            runCatching { api.communities() }.onSuccess { list ->
                communities = list
                if (selected != null && list.none { it.id == selected!!.id }) {
                    selected = null
                }
                // Keep the selected copy fresh so permission changes and
                // renames show without reopening the card.
                selected?.let { current ->
                    selected = list.firstOrNull { it.id == current.id } ?: selected
                }
                // Auto-open only the first time; afterwards a closed
                // community stays closed until the user taps it.
                if (!autoSelected) {
                    autoSelected = true
                    if (selected == null) selected = list.firstOrNull()
                }
                // Preload every community's channels so expanding a card
                // never waits on the network mid-animation.
                list.forEach { loadChannels(it.id) }
            }.onFailure { error = it.message }
            refreshing = false
        }
    }
    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(selected?.id) {
        val id = selected?.id ?: return@LaunchedEffect
        if (id !in channelsByCommunity) loadChannels(id)
    }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BrandMark(compact = true)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { refresh() }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Refresh, contentDescription = "تازه‌سازی",
                        tint = if (refreshing) Saffron else Muted)
                }
                IconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Settings, contentDescription = "تنظیمات", tint = Bone)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = SurfaceC), shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, StrokeC, RoundedCornerShape(22.dp))) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    LocalVoiceAvatar(user, call)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(user.displayName, style = MaterialTheme.typography.titleLarge,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (user.isAdmin) "ادمین سرور" else "عضو سرور",
                            color = if (user.isAdmin) Saffron else Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    if (call.state == CallState.CONNECTED) LocalVoiceBars()
                }
            }
        }
        if (!micGranted) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3A2418)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, Danger.copy(alpha = 0.5f), RoundedCornerShape(20.dp))) {
                    Column(Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.MicOff, contentDescription = null, tint = Danger)
                            Spacer(Modifier.width(10.dp))
                            Text("میکروفون بسته است", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(7.dp))
                        Text("دسترسی میکروفون داده نشده است؛ تماس صوتی بدون آن کار نمی‌کند.",
                            color = Muted, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onRequestMic, modifier = Modifier.height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = OnSaffron)) {
                                Text("دادن دسترسی")
                            }
                            OutlinedButton(onClick = {
                                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:${context.packageName}")))
                            }, modifier = Modifier.height(50.dp), shape = RoundedCornerShape(14.dp)) {
                                Text("تنظیمات گوشی", color = Bone)
                            }
                        }
                    }
                }
            }
        }
        error?.let { item { ErrorNote(it) } }
        notice?.let { item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(Teal.copy(alpha = 0.14f))
                .border(1.dp, Teal.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(it, color = Bone, style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f))
                IconButton(onClick = { notice = null }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Muted)
                }
            }
        } }
        if (call.state != CallState.IDLE) {
            item { CallPanel(prefs, call) }
        }
        item {
            SectionTitle("جمع‌ها", if (user.isAdmin) "جمع و کانال را تو می‌سازی" else "با کد دعوت عضو جمع شو") {
                Row {
                    if (user.isAdmin) {
                        TextButton(onClick = { dialog = "community"; input = "" },
                            modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = Saffron, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(4.dp)); Text("جمع تازه", color = Saffron)
                        }
                    }
                    TextButton(onClick = { dialog = "join"; input = "" },
                        modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = Teal, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp)); Text("عضویت با کد", color = Teal)
                    }
                }
            }
        }
        if (refreshing && communities.isEmpty()) {
            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Saffron, modifier = Modifier.size(22.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("در حال گرفتن جمع‌ها", color = Muted)
                }
            }
        } else if (communities.isEmpty()) {
            item {
                EmptyState(Icons.Filled.Group,
                    if (user.isAdmin) "هنوز جمعی نیست" else "هنوز عضو جمعی نیستی",
                    if (user.isAdmin) "اولین جمع را بساز، کانال صدا یا متن اضافه کن و کد دعوت را برای رفیق‌ها بفرست."
                    else "کد دعوت را از ادمین بگیر و با دکمه عضویت با کد وارد شو.")
            }
        }
        itemsIndexed(communities, key = { _, c -> c.id }) { _, c ->
            val active = c.id == selected?.id
            val channels = channelsByCommunity[c.id]
            val reducedMotion = rememberReducedMotion()
            // Exactly one animation for open/close: animateContentSize.
            // The old stack (instant height change + 300 ms colour tweens
            // + staggered entrance fade + async channel swap) made the
            // card move in two pieces and overlap the next card. With a
            // single size animation the LazyColumn re-measures this item
            // every frame, so the next card tracks it exactly with no
            // overlap, and rapid taps simply retarget the same tween.
            // No animateItem placement animation: that would move the
            // next card on a different curve and reintroduce overlap.
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (active) SurfaceHigh else SurfaceC),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
                    .animateContentSize(
                        tween(if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing))
                    .border(
                        1.dp,
                        if (active) Saffron.copy(alpha = 0.65f) else StrokeC,
                        RoundedCornerShape(22.dp))
                    .clickable { selected = if (active) null else c }
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(50.dp).clip(RoundedCornerShape(15.dp))
                            .background(if (active) Saffron else SurfaceHigh),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Group, contentDescription = null,
                                tint = if (active) OnSaffron else Muted, modifier = Modifier.size(25.dp))
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.titleMedium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${c.memberCount} عضو", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                        if (active) Text("انتخاب شده", color = Saffron, style = MaterialTheme.typography.labelMedium)
                        Box {
                            var menuOpen by remember(c.id) { mutableStateOf(false) }
                            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "مدیریت جمع ${c.name}", tint = Muted)
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false },
                                containerColor = SurfaceHigh) {
                                DropdownMenuItem(
                                    text = { Text("اعضا و مجوزها", color = Bone) },
                                    leadingIcon = { Icon(Icons.Filled.Group, contentDescription = null, tint = Teal) },
                                    onClick = { menuOpen = false; membersFor = c },
                                    modifier = Modifier.heightIn(min = 48.dp))
                                if (user.isAdmin) {
                                    DropdownMenuItem(
                                        text = { Text("تغییر نام جمع", color = Bone) },
                                        leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, tint = Muted) },
                                        onClick = {
                                            menuOpen = false
                                            renameKind = "community"; renameId = c.id; renameInput = c.name
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp))
                                    DropdownMenuItem(
                                        text = { Text("دعوت‌ها", color = Bone) },
                                        leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null, tint = Muted) },
                                        onClick = { menuOpen = false; invitesFor = c },
                                        modifier = Modifier.heightIn(min = 48.dp))
                                }
                                DropdownMenuItem(
                                    text = { Text("ترک جمع", color = Bone) },
                                    leadingIcon = { Icon(Icons.Filled.ExitToApp, contentDescription = null, tint = Muted) },
                                    onClick = {
                                        menuOpen = false
                                        confirm("ترک جمع", "از جمع «${c.name}» بیرون می‌روی و دیگر به کانال‌ها و چتش دسترسی نداری.") {
                                            if (CallManager.ui.value.channelId.isNotBlank() &&
                                                channelsByCommunity[c.id].orEmpty()
                                                    .any { it.id == CallManager.ui.value.channelId }
                                            ) CallManager.leave()
                                            manage({ api.leaveCommunity(c.id) }) {
                                                if (selected?.id == c.id) selected = null
                                                notice = "از جمع «${c.name}» بیرون رفتی."
                                            }
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp))
                                if (user.isAdmin) {
                                    DropdownMenuItem(
                                        text = { Text("حذف جمع", color = Danger) },
                                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = Danger) },
                                        onClick = {
                                            menuOpen = false
                                            confirm(
                                                "حذف جمع",
                                                "جمع «${c.name}» با همه کانال‌ها، پیام‌ها، اعضا و دعوت‌هایش برای همیشه حذف می‌شود. برگشتی ندارد.",
                                            ) {
                                                if (channelsByCommunity[c.id].orEmpty()
                                                        .any { it.id == CallManager.ui.value.channelId }
                                                ) CallManager.leave()
                                                manage({ api.deleteCommunity(c.id) }) {
                                                    if (selected?.id == c.id) selected = null
                                                    channelsByCommunity = channelsByCommunity - c.id
                                                    notice = "جمع «${c.name}» حذف شد."
                                                }
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp))
                                }
                            }
                        }
                    }
                    if (active) {
                        Spacer(Modifier.height(16.dp))
                        if (channels == null) {
                            Text("در حال گرفتن کانال‌ها", color = Muted, style = MaterialTheme.typography.bodyMedium)
                        } else if (channels.isEmpty()) {
                            Text("کانالی نیست.", color = Muted, style = MaterialTheme.typography.bodyMedium)
                        }
                        channels.orEmpty().forEach { ch ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(16.dp)).background(Charcoal)
                                    .border(1.dp, StrokeC, RoundedCornerShape(16.dp))
                                    .then(
                                        if (ch.type == "text") Modifier.clickable {
                                            onOpenChat(ch, c.name, c.myPermissions)
                                        } else Modifier
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(if (ch.type == "voice") Icons.Filled.Headset else Icons.Filled.Tag,
                                    contentDescription = null,
                                    tint = if (ch.type == "voice") Teal else Muted, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(11.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(ch.name, style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        when {
                                            ch.type == "voice" && !c.myPermissions.joinVoice ->
                                                "کانال صدا، مجوز ورود نداری"
                                            ch.type == "voice" && !c.myPermissions.speak ->
                                                "کانال صدا، فقط شنونده‌ای"
                                            ch.type == "voice" -> "کانال صدا"
                                            !c.myPermissions.sendMessages ->
                                                "کانال متن، فقط خواندنی"
                                            else -> "کانال متن"
                                        },
                                        color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                                if (c.myPermissions.manageChannels) {
                                    Box {
                                        var channelMenuOpen by remember(ch.id) { mutableStateOf(false) }
                                        IconButton(onClick = { channelMenuOpen = true },
                                            modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Filled.MoreVert,
                                                contentDescription = "مدیریت کانال ${ch.name}", tint = Muted)
                                        }
                                        DropdownMenu(expanded = channelMenuOpen,
                                            onDismissRequest = { channelMenuOpen = false },
                                            containerColor = SurfaceHigh) {
                                            DropdownMenuItem(
                                                text = { Text("تغییر نام کانال", color = Bone) },
                                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, tint = Muted) },
                                                onClick = {
                                                    channelMenuOpen = false
                                                    renameKind = "channel"; renameId = ch.id; renameInput = ch.name
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp))
                                            DropdownMenuItem(
                                                text = { Text("حذف کانال", color = Danger) },
                                                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = Danger) },
                                                onClick = {
                                                    channelMenuOpen = false
                                                    confirm(
                                                        "حذف کانال",
                                                        if (ch.type == "text")
                                                            "کانال «${ch.name}» و همه پیام‌هایش برای همیشه حذف می‌شود."
                                                        else
                                                            "کانال صوتی «${ch.name}» حذف می‌شود و تماس داخلش پایان می‌یابد.",
                                                    ) {
                                                        if (CallManager.ui.value.channelId == ch.id) {
                                                            CallManager.leave()
                                                        }
                                                        manage({ api.deleteChannel(ch.id) }) {
                                                            notice = "کانال «${ch.name}» حذف شد."
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp))
                                        }
                                    }
                                }
                                if (ch.type == "voice") {
                                    Button(
                                        enabled = !busy && micGranted && call.state == CallState.IDLE &&
                                            c.myPermissions.joinVoice,
                                        modifier = Modifier.height(48.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = OnSaffron,
                                            disabledContainerColor = SurfaceHigh, disabledContentColor = Muted),
                                        onClick = {
                                            busy = true; error = null
                                            scope.launch {
                                                runCatching {
                                                    val token = api.voiceToken(ch.id)
                                                    CallManager.join(
                                                        context, ch, token,
                                                        startMuted = prefs.pushToTalk || prefs.joinMuted,
                                                        micSettings = prefs.micSettings)
                                                    feedback(ToneGenerator.TONE_PROP_ACK)
                                                }.onFailure { error = it.message ?: "اتصال برقرار نشد." }
                                                busy = false
                                            }
                                        }) {
                                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(5.dp)); Text("ورود")
                                    }
                                } else {
                                    Button(
                                        modifier = Modifier.height(48.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Teal, contentColor = Charcoal),
                                        onClick = { onOpenChat(ch, c.name, c.myPermissions) },
                                    ) {
                                        Icon(Icons.Filled.Tag, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(5.dp)); Text("گفتگو")
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (c.myPermissions.manageChannels || c.myPermissions.createInvites) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (c.myPermissions.manageChannels) {
                                    OutlinedButton(onClick = { dialog = "channel"; input = ""; channelType = "voice" },
                                        modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(14.dp)) {
                                        Icon(Icons.Filled.Add, contentDescription = null, tint = Bone, modifier = Modifier.size(19.dp))
                                        Spacer(Modifier.width(5.dp)); Text("کانال تازه", color = Bone)
                                    }
                                }
                                if (c.myPermissions.createInvites) {
                                    OutlinedButton(onClick = {
                                        scope.launch {
                                            runCatching { api.createInvite(c.id) }
                                                .onSuccess { inviteCode = it }
                                                .onFailure { error = it.message }
                                        }
                                    }, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(14.dp)) {
                                        Icon(Icons.Filled.Link, contentDescription = null, tint = Bone, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(5.dp)); Text("کد دعوت", color = Bone)
                                    }
                                }
                            }
                        } else {
                            Text("مجوز ساخت کانال و دعوت را نداری؛ ادمین می‌تواند از بخش اعضا و مجوزها بهت بدهد.",
                                color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    confirmTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { confirmTitle = null; confirmAction = null },
            containerColor = SurfaceC,
            title = { Text(title, color = Bone, style = MaterialTheme.typography.titleLarge) },
            text = { Text(confirmBody, color = Muted, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    enabled = !busy,
                    onClick = {
                        val action = confirmAction
                        confirmTitle = null; confirmAction = null
                        action?.invoke()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("بله، انجام شود") }
            },
            dismissButton = {
                TextButton(onClick = { confirmTitle = null; confirmAction = null },
                    modifier = Modifier.heightIn(min = 48.dp)) { Text("لغو", color = Muted) }
            },
        )
    }

    renameKind?.let { kind ->
        AlertDialog(
            onDismissRequest = { renameKind = null },
            containerColor = SurfaceC,
            title = {
                Text(if (kind == "community") "تغییر نام جمع" else "تغییر نام کانال",
                    color = Bone, style = MaterialTheme.typography.titleLarge)
            },
            text = {
                SohBatField(renameInput, { renameInput = it }, "نام تازه", Icons.Filled.Edit)
            },
            confirmButton = {
                Button(
                    enabled = renameInput.isNotBlank() && !busy,
                    onClick = {
                        val id = renameId
                        val name = renameInput.trim()
                        renameKind = null
                        manage({
                            if (kind == "community") api.renameCommunity(id, name)
                            else api.renameChannel(id, name)
                        }) { notice = "نام عوض شد." }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = OnSaffron),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { renameKind = null },
                    modifier = Modifier.heightIn(min = 48.dp)) { Text("لغو", color = Muted) }
            },
        )
    }

    membersFor?.let { community ->
        MembersDialog(
            api = api, community = community, me = user,
            onDismiss = { membersFor = null },
            onChanged = { refresh() },
            onConfirmRemove = { member ->
                confirm(
                    "حذف عضو",
                    "«${member.user.displayName}» از جمع «${community.name}» حذف می‌شود و دیگر به کانال‌ها و چتش دسترسی ندارد.",
                ) {
                    manage({ api.removeMember(community.id, member.user.id) }) {
                        notice = "«${member.user.displayName}» از جمع حذف شد."
                    }
                    membersFor = null
                }
            },
            onError = { error = it },
        )
    }

    invitesFor?.let { community ->
        InvitesDialog(
            api = api, community = community,
            onDismiss = { invitesFor = null },
            onCreate = {
                scope.launch {
                    runCatching { api.createInvite(community.id) }
                        .onSuccess { inviteCode = it }
                        .onFailure { error = it.message }
                }
            },
            onConfirmRevoke = { invite ->
                confirm("لغو دعوت", "این کد دعوت دیگر کار نمی‌کند و کسی با آن عضو جمع نمی‌شود.") {
                    manage({ api.deleteInvite(community.id, invite.id) }) {
                        notice = "دعوت لغو شد."
                    }
                    invitesFor = null
                }
            },
            onError = { error = it },
        )
    }

    inviteCode?.let { code ->
        val clipboard = LocalClipboardManager.current
        AlertDialog(onDismissRequest = { inviteCode = null }, containerColor = SurfaceC,
            title = { Text("کد دعوت", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    Text("این کد را برای کسی بفرست که می‌خواهد عضو جمع شود.", color = Muted)
                    Spacer(Modifier.height(14.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(code, style = MaterialTheme.typography.headlineMedium, color = Saffron,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val shareText = "بیا توی صحبت با هم حرف بزنیم.\n" +
                                "آدرس سرور: ${prefs.server}\nکد دعوت: $code"
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(send, "اشتراک‌گذاری دعوت"))
                            }.onFailure { error = "اشتراک‌گذاری باز نشد." }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = Charcoal),
                    ) { Text("اشتراک‌گذاری دعوت") }
                }
            },
            confirmButton = {
                Button(onClick = { clipboard.setText(AnnotatedString(code)); inviteCode = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = OnSaffron),
                    modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp)); Text("کپی و بستن")
                }
            },
            dismissButton = { TextButton(onClick = { inviteCode = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("بستن", color = Muted) } })
    }
    dialog?.let { kind ->
        val title = when (kind) { "community" -> "جمع تازه"; "channel" -> "کانال تازه"; else -> "عضویت با کد دعوت" }
        AlertDialog(
            onDismissRequest = { dialog = null }, containerColor = SurfaceC,
            title = { Text(title, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    SohBatField(input, { input = it },
                        if (kind == "join") "کد دعوت" else "نام",
                        if (kind == "join") Icons.Filled.Link else Icons.Filled.Group,
                        ltr = kind == "join")
                    if (kind == "channel") {
                        Spacer(Modifier.height(14.dp))
                        Text("نوع کانال", color = Muted, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(7.dp))
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(Charcoal).padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf("voice" to "صوتی", "text" to "متنی").forEach { (value, label) ->
                                val selectedType = channelType == value
                                Box(
                                    Modifier.weight(1f).height(48.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (selectedType) Saffron else Color.Transparent)
                                        .clickable { channelType = value },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(label,
                                        color = if (selectedType) OnSaffron else Muted,
                                        style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (channelType == "voice") "برای تماس صوتی زنده با بقیه."
                            else "برای چت متنی؛ پیام‌ها روی همین سرور می‌مانند.",
                            color = Muted, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                Button(enabled = input.isNotBlank() && !busy, onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            when (kind) {
                                "community" -> { val c = api.createCommunity(input.trim()); selected = c }
                                "channel" -> selected?.let { api.createChannel(it.id, input.trim(), channelType) }
                                else -> { val c = api.joinInvite(input); selected = c }
                            }
                        }.onSuccess { dialog = null; refresh() }.onFailure { error = it.message }
                        busy = false
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = OnSaffron),
                    modifier = Modifier.heightIn(min = 48.dp)) { Text("انجام") }
            },
            dismissButton = { TextButton(onClick = { dialog = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("لغو", color = Muted) } }
        )
    }
}
@Composable
private fun PermissionSwitch(
    title: String, hint: String, checked: Boolean, enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = if (enabled) Bone else Muted,
                style = MaterialTheme.typography.bodyLarge)
            Text(hint, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked, onCheckedChange = onChange, enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnSaffron, checkedTrackColor = Saffron,
                uncheckedThumbColor = Muted, uncheckedTrackColor = SurfaceHigh,
                uncheckedBorderColor = StrokeC,
            ),
            modifier = Modifier.heightIn(min = 48.dp),
        )
    }
}

/**
 * Members and their per-community permissions. The admin flips real
 * server-enforced switches; an ordinary member sees the roster and only
 * their own permissions, read-only.
 */
@Composable
private fun MembersDialog(
    api: Api, community: Community, me: User,
    onDismiss: () -> Unit, onChanged: () -> Unit,
    onConfirmRemove: (CommunityMember) -> Unit, onError: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var members by remember(community.id) { mutableStateOf<List<CommunityMember>?>(null) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var savingId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(community.id) {
        runCatching { api.members(community.id) }
            .onSuccess { members = it }
            .onFailure { onError(it.message ?: "اعضا گرفته نشد."); onDismiss() }
    }

    fun updatePermissions(member: CommunityMember, updated: MemberPermissions) {
        val previous = members ?: return
        members = previous.map {
            if (it.user.id == member.user.id) it.copy(permissions = updated) else it
        }
        savingId = member.user.id
        scope.launch {
            runCatching { api.setPermissions(community.id, member.user.id, updated) }
                .onSuccess { onChanged() }
                .onFailure {
                    members = previous
                    onError(it.message ?: "مجوز ذخیره نشد.")
                }
            savingId = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceC,
        title = {
            Text("اعضای ${community.name}", color = Bone,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        text = {
            val list = members
            if (list == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Saffron, modifier = Modifier.size(22.dp),
                        strokeWidth = 3.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("در حال گرفتن اعضا", color = Muted)
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxWidth().heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(list, key = { _, m -> m.user.id }) { _, member ->
                        val isMe = member.user.id == me.id
                        val expanded = expandedId == member.user.id
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(Charcoal)
                                .border(1.dp, StrokeC, RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(member.user.displayName, size = 42,
                                    userId = if (member.user.hasAvatar) member.user.id else null,
                                    refreshKey = member.user.avatarVersion)
                                Spacer(Modifier.width(11.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        member.user.displayName + if (isMe) " (تو)" else "",
                                        color = Bone, style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        when {
                                            member.user.isAdmin -> "ادمین سرور، همه مجوزها"
                                            member.membershipRole == "owner" -> "سازنده جمع"
                                            else -> "عضو جمع"
                                        },
                                        color = if (member.user.isAdmin) Saffron else Muted,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                if (member.permissions != null) {
                                    TextButton(
                                        onClick = {
                                            expandedId = if (expanded) null else member.user.id
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text(if (expanded) "بستن" else "مجوزها", color = Teal)
                                    }
                                }
                            }
                            val permissions = member.permissions
                            if (expanded && permissions != null) {
                                val editable = me.isAdmin && !member.user.isAdmin &&
                                    savingId != member.user.id
                                Spacer(Modifier.height(6.dp))
                                PermissionSwitch("ارسال پیام متنی", "در کانال‌های متنی پیام بفرستد.",
                                    permissions.sendMessages, editable) {
                                    updatePermissions(member, permissions.copy(sendMessages = it))
                                }
                                PermissionSwitch("ورود به کانال صوتی", "وارد تماس صوتی شود.",
                                    permissions.joinVoice, editable) {
                                    updatePermissions(member, permissions.copy(joinVoice = it))
                                }
                                PermissionSwitch("صحبت کردن", "خاموش یعنی فقط شنونده است.",
                                    permissions.speak, editable) {
                                    updatePermissions(member, permissions.copy(speak = it))
                                }
                                PermissionSwitch("ساخت دعوت", "کد دعوت برای عضو تازه بسازد.",
                                    permissions.createInvites, editable) {
                                    updatePermissions(member, permissions.copy(createInvites = it))
                                }
                                PermissionSwitch("حذف پیام دیگران", "پیام بقیه را در چت حذف کند.",
                                    permissions.deleteOthersMessages, editable) {
                                    updatePermissions(member,
                                        permissions.copy(deleteOthersMessages = it))
                                }
                                PermissionSwitch("مدیریت کانال‌ها", "کانال بسازد، نامش را عوض کند یا حذفش کند.",
                                    permissions.manageChannels, editable) {
                                    updatePermissions(member, permissions.copy(manageChannels = it))
                                }
                                if (member.user.isAdmin) {
                                    Text("مجوزهای ادمین سرور قابل محدود کردن نیست.",
                                        color = Muted, style = MaterialTheme.typography.bodySmall)
                                } else if (!me.isAdmin) {
                                    Text("فقط ادمین می‌تواند مجوزها را عوض کند.",
                                        color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                                if (me.isAdmin && !member.user.isAdmin && !isMe) {
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = { onConfirmRemove(member) },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Icon(Icons.Filled.PersonRemove, contentDescription = null,
                                            tint = Danger, modifier = Modifier.size(19.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("حذف از جمع", color = Danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = Bone)
            }
        },
    )
}

@Composable
private fun InvitesDialog(
    api: Api, community: Community,
    onDismiss: () -> Unit, onCreate: () -> Unit,
    onConfirmRevoke: (InviteStatus) -> Unit, onError: (String) -> Unit,
) {
    var invites by remember(community.id) { mutableStateOf<List<InviteStatus>?>(null) }
    LaunchedEffect(community.id) {
        runCatching { api.invites(community.id) }
            .onSuccess { invites = it }
            .onFailure { onError(it.message ?: "دعوت‌ها گرفته نشد."); onDismiss() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceC,
        title = { Text("دعوت‌های ${community.name}", color = Bone,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column {
                Text("خود کدها روی سرور نگه داشته نمی‌شوند؛ فقط وضعیت و تاریخ پایانشان اینجاست.",
                    color = Muted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                val list = invites
                when {
                    list == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = Saffron,
                            modifier = Modifier.size(22.dp), strokeWidth = 3.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("در حال گرفتن دعوت‌ها", color = Muted)
                    }
                    list.isEmpty() -> Text("دعوتی ساخته نشده است.", color = Muted)
                    else -> LazyColumn(
                        Modifier.fillMaxWidth().heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        itemsIndexed(list, key = { _, invite -> invite.id }) { _, invite ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                    .background(Charcoal)
                                    .border(1.dp, StrokeC, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(9.dp).clip(CircleShape)
                                    .background(if (invite.active) Teal else Danger))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(if (invite.active) "دعوت فعال" else "دعوت تمام‌شده",
                                        color = Bone, style = MaterialTheme.typography.bodyLarge)
                                    Text("پایان: ${invite.expiresAt.take(10)}",
                                        color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                                if (invite.active) {
                                    TextButton(onClick = { onConfirmRevoke(invite) },
                                        modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("لغو دعوت", color = Danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onCreate,
                colors = ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = OnSaffron),
                modifier = Modifier.heightIn(min = 48.dp)) { Text("دعوت تازه") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = Muted)
            }
        },
    )
}


@Composable
private fun CallTimerText(startedAtMillis: Long, state: CallState) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMillis, state) {
        while (startedAtMillis > 0L &&
            (state == CallState.CONNECTED || state == CallState.RECONNECTING)) {
            nowMillis = System.currentTimeMillis()
            delay(1000)
        }
    }
    if (startedAtMillis > 0L) {
        Text(
            "، مدت تماس ${formatCallDuration(nowMillis - startedAtMillis)}",
            color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1,
        )
    }
}

/** Header wave: collects levels itself so a voice tick recomposes only
 *  these bars, never the whole call panel. */
@Composable
private fun CallHeaderBars(connected: Boolean, connecting: Boolean) {
    val levelsState = CallManager.levels.collectAsStateWithLifecycle()
    val loudest by remember {
        derivedStateOf { levelsState.value.levels.values.maxOrNull() ?: 0f }
    }
    PulseBars(active = connected, level = loudest, connecting = connecting)
}

/** One participant row. Level and speaking are derived per identity, so
 *  only the row whose voice actually changed recomposes. The wave slot
 *  has a fixed width: showing/hiding it used to shift the quality badge
 *  sideways on every syllable. */
@Composable
private fun ParticipantRow(p: ParticipantUi) {
    val levelsState = CallManager.levels.collectAsStateWithLifecycle()
    val level by remember(p.identity) {
        derivedStateOf { levelsState.value.levels[p.identity] ?: 0f }
    }
    val speaking by remember(p.identity) {
        derivedStateOf { p.identity in levelsState.value.speaking }
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (speaking) Saffron.copy(alpha = 0.10f) else Color.Transparent)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(p.name, speaking = speaking, size = 46, level = level, userId = p.identity)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(p.name + if (p.isLocal) " (تو)" else "",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(when { p.muted -> "میکروفون بسته"; speaking -> "در حال صحبت"; else -> "ساکت" },
                color = if (speaking) Saffron else Muted,
                style = MaterialTheme.typography.bodySmall)
        }
        Box(Modifier.width(46.dp), contentAlignment = Alignment.Center) {
            if (speaking) PulseBars(active = true, level = level)
        }
        Spacer(Modifier.width(4.dp))
        QualityBadge(p.quality, compact = true)
    }
}

@Composable
private fun PushToTalkButton(deafened: Boolean, feedback: (Int) -> Unit) {
    var holding by remember { mutableStateOf(false) }
    val levelsState = CallManager.levels.collectAsStateWithLifecycle()
    val localLevel by remember { derivedStateOf { levelsState.value.localLevel } }
    val holdLevel = if (holding) localLevel else 0f
    Box(
        Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(20.dp))
            .background(if (holding) Saffron else Charcoal)
            .border(
                (1.5f + holdLevel * 2.5f).dp,
                if (holding) Saffron else StrokeC, RoundedCornerShape(20.dp))
            .semantics { contentDescription = "دکمه صحبت؛ نگه دار و حرف بزن، رها کن تا میکروفون بسته شود" }
            .pointerInput(deafened) {
                detectTapGestures(onPress = {
                    if (!deafened) {
                        holding = true
                        CallManager.setMuted(false)
                        feedback(ToneGenerator.TONE_PROP_BEEP)
                        tryAwaitRelease()
                        holding = false
                        CallManager.setMuted(true)
                    }
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                if (holding) Icons.Filled.Mic else Icons.Filled.MicOff,
                contentDescription = null,
                tint = if (holding) OnSaffron else Muted,
                modifier = Modifier.size(28.dp),
            )
            Text(
                if (deafened) "صدا قطع است" else if (holding) "در حال صحبت" else "نگه دار و حرف بزن",
                color = if (holding) OnSaffron else Bone,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/** Mic control with its own level collection, isolated from the panel. */
@Composable
private fun MicCallControl(muted: Boolean, modifier: Modifier, feedback: (Int) -> Unit) {
    val levelsState = CallManager.levels.collectAsStateWithLifecycle()
    val localLevel by remember { derivedStateOf { levelsState.value.localLevel } }
    CallControl(
        icon = if (muted) Icons.Filled.MicOff else Icons.Filled.Mic,
        label = if (muted) "باز کردن میک" else "بستن میک",
        active = muted, modifier = modifier,
        level = if (muted) 0f else localLevel,
    ) {
        CallManager.setMuted(!muted)
        feedback(ToneGenerator.TONE_PROP_BEEP)
    }
}

@Composable
private fun CallPanel(prefs: Prefs, call: CallUiState) {
    val feedback = rememberFeedback(prefs)
    // No level collection here any more: collecting the whole levels flow
    // at panel level recomposed every participant row and control on
    // every voice tick, which felt like the call itself was lagging.
    val stateText = when (call.state) {
        CallState.CONNECTING -> "در حال اتصال"
        CallState.CONNECTED -> "متصل و در حال صحبت"
        CallState.RECONNECTING -> "اتصال قطع شد، در حال وصل شدن دوباره"
        CallState.DISCONNECTED -> "اتصال قطع شد"
        CallState.ERROR -> call.error ?: "خطای اتصال"
        CallState.IDLE -> ""
    }
    val stateColor = when (call.state) {
        CallState.CONNECTED -> Teal
        CallState.RECONNECTING, CallState.CONNECTING -> Saffron
        else -> Danger
    }
    val connecting = call.state == CallState.CONNECTING || call.state == CallState.RECONNECTING
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.fillMaxWidth().border(
            1.5.dp, stateColor.copy(alpha = 0.55f), RoundedCornerShape(26.dp)
        )
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(Charcoal),
                    contentAlignment = Alignment.Center) {
                    CallHeaderBars(
                        connected = call.state == CallState.CONNECTED,
                        connecting = connecting,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(call.channelName, style = MaterialTheme.typography.titleLarge,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(stateColor))
                        Spacer(Modifier.width(7.dp))
                        Text(stateText, color = stateColor, style = MaterialTheme.typography.bodySmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false))
                        CallTimerText(call.startedAtMillis, call.state)
                    }
                }
                QualityBadge(call.quality, compact = true)
            }
            if (call.quality == "ضعیف" || call.quality == "قطع") {
                Spacer(Modifier.height(12.dp))
                Text("شبکه ضعیف است؛ صدا با بیت‌ریت کمتر و جبران خطا ادامه پیدا می‌کند.",
                    color = Saffron, style = MaterialTheme.typography.bodySmall)
            }
            if (call.participants.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                call.participants.forEach { p -> ParticipantRow(p) }
            }
            if (!call.canSpeak && call.state == CallState.CONNECTED) {
                Spacer(Modifier.height(12.dp))
                Text("مجوز صحبت کردن نداری؛ در این تماس فقط شنونده‌ای.",
                    color = Saffron, style = MaterialTheme.typography.bodySmall)
            }
            if (prefs.pushToTalk && call.canSpeak && call.state == CallState.CONNECTED) {
                Spacer(Modifier.height(18.dp))
                PushToTalkButton(call.deafened, feedback)
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!call.canSpeak) {
                    CallControl(
                        icon = Icons.Filled.MicOff, label = "فقط شنونده",
                        active = true, modifier = Modifier.weight(1f),
                    ) { }
                } else if (!prefs.pushToTalk) {
                    MicCallControl(call.muted, Modifier.weight(1f), feedback)
                }
                CallControl(
                    icon = if (call.deafened) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                    label = if (call.deafened) "شنیدن صدا" else "قطع صدا",
                    active = call.deafened, modifier = Modifier.weight(1f)
                ) {
                    CallManager.setDeafened(!call.deafened)
                    feedback(ToneGenerator.TONE_PROP_BEEP)
                }
                val (hangupInteraction, hangupPress) = rememberPressScale()
                Button(
                    onClick = {
                        CallManager.leave()
                        feedback(ToneGenerator.TONE_PROP_NACK)
                    },
                    interactionSource = hangupInteraction,
                    modifier = Modifier.weight(1f).height(68.dp).then(hangupPress),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.CallEnd, contentDescription = null, modifier = Modifier.size(22.dp))
                        Text("قطع تماس", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControl(
    icon: ImageVector, label: String, active: Boolean, modifier: Modifier,
    level: Float = 0f, onClick: () -> Unit,
) {
    val (interaction, pressModifier) = rememberPressScale()
    val container = if (active) Danger else Charcoal
    val voiceLevel = level.coerceIn(0f, 1f)
    Button(
        onClick = onClick,
        modifier = modifier.height(68.dp)
            .border(
                (1f + voiceLevel * 2.5f).dp,
                Saffron.copy(alpha = voiceLevel * 0.9f), RoundedCornerShape(18.dp))
            .then(pressModifier),
        interactionSource = interaction,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = Bone),
        contentPadding = PaddingValues(horizontal = 6.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    // Flat card, no entrance animation, no shadow: shadows plus staggered
    // fades were the settings scroll jank and text ghosting.
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceC),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, StrokeC, RoundedCornerShape(22.dp)),
    ) {
        Column(Modifier.padding(19.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(13.dp))
            content()
        }
    }
}

@Composable
private fun SettingsScreen(prefs: Prefs, api: Api, user: User, onUserUpdated: (User) -> Unit, onBack: () -> Unit, onLogout: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var server by remember { mutableStateOf(runCatching { prefs.server }.getOrDefault("")) }
    var dark by remember { mutableStateOf(runCatching { prefs.darkIcon }.getOrDefault(false)) }
    var logs by remember { mutableStateOf("") }
    // Status carries its kind: errors must not wear the green success
    // colours (a failed photo pick used to look like it succeeded).
    var status by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var avatarBusy by remember { mutableStateOf(false) }
    var avatarVersion by remember { mutableStateOf(user.avatarVersion) }
    var hasAvatar by remember { mutableStateOf(user.hasAvatar) }
    var cropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cropError by remember { mutableStateOf<String?>(null) }
    var pushToTalk by remember { mutableStateOf(prefs.pushToTalk) }
    var joinMuted by remember { mutableStateOf(prefs.joinMuted) }
    var feedbackOn by remember { mutableStateOf(prefs.feedback) }
    var noiseCancellation by remember { mutableStateOf(prefs.noiseCancellation) }
    var displayName by remember(user.id) { mutableStateOf(user.displayName) }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var repeatPassword by remember { mutableStateOf("") }
    var accountBusy by remember { mutableStateOf(false) }
    var micSensitivity by remember { mutableStateOf(prefs.micSensitivity) }
    // Photo Picker: no storage permission needed on any Android version.
    // Picking opens the crop editor; nothing uploads before confirmation.
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            avatarBusy = true
            scope.launch {
                runCatching { AvatarCompressor.decodeForEditing(context, uri) }
                    .onSuccess { bitmap ->
                        cropError = null
                        cropBitmap = bitmap
                    }
                    .onFailure {
                        status = (it.message ?: "عکس خوانده نشد.") to true
                    }
                avatarBusy = false
            }
        }
    }
    cropBitmap?.let { bitmap ->
        AvatarCropDialog(
            bitmap = bitmap,
            busy = avatarBusy,
            error = cropError,
            onCancel = { cropBitmap = null; cropError = null },
            onConfirm = { rect ->
                avatarBusy = true
                cropError = null
                scope.launch {
                    runCatching {
                        val jpeg = AvatarCompressor.compressCropped(bitmap, rect)
                        val version = api.uploadAvatar(jpeg)
                        AvatarStore.putOwn(user.id, version, jpeg)
                        version
                    }.onSuccess { version ->
                        avatarVersion = version
                        hasAvatar = true
                        status = "عکس پروفایل ذخیره شد." to false
                        cropBitmap = null
                    }.onFailure {
                        SohBatLog.log("avatar_upload_error", it.javaClass.simpleName)
                        cropError = it.message ?: "عکس پروفایل ذخیره نشد. دوباره تلاش کن."
                    }
                    avatarBusy = false
                }
            },
        )
    }
    // LazyColumn: only visible cards compose. The old scrolling Column
    // composed and measured every card, switch and image up front and
    // re-laid them out while scrolling.
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item(key = "header") {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "بازگشت", tint = Bone)
            }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text("تنظیمات", color = Bone, style = MaterialTheme.typography.headlineMedium)
                Text("${user.displayName}، ${if (user.isAdmin) "ادمین سرور" else "عضو سرور"}",
                    color = Muted, style = MaterialTheme.typography.bodySmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Image(
                painter = painterResource(R.drawable.sohbat_logo),
                contentDescription = "لوگوی صحبت",
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)),
            )
        }
      }
      status?.let { (message, isError) ->
        item(key = "status") {
            val accent = if (isError) Danger else Teal
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(10.dp))
                Text(message, color = Bone, style = MaterialTheme.typography.bodyMedium)
            }
        }
      }
      item(key = "profile") {
        SettingsCard("عکس پروفایل") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(user.displayName, size = 64,
                    userId = if (hasAvatar) user.id else null, refreshKey = avatarVersion)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(user.displayName, color = Bone, style = MaterialTheme.typography.titleMedium,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("عکس روی گوشی فشرده می‌شود و بعد به سرورت می‌رود.",
                        color = Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    enabled = !avatarBusy,
                    onClick = {
                        runCatching {
                            photoPicker.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }.onFailure {
                            SohBatLog.log("avatar_picker_error", it.javaClass.simpleName)
                            status = "گالری باز نشد." to true
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = OnSaffron),
                ) { Text(if (avatarBusy) "در حال ذخیره" else "انتخاب عکس") }
                OutlinedButton(
                    enabled = !avatarBusy,
                    onClick = {
                        avatarBusy = true
                        scope.launch {
                            runCatching {
                                val version = api.deleteAvatar()
                                AvatarStore.evict(user.id, avatarVersion)
                                version
                            }.onSuccess { version ->
                                avatarVersion = version; hasAvatar = false
                                status = "عکس پروفایل حذف شد." to false
                            }
                                .onFailure { status = (it.message ?: "عکس حذف نشد.") to true }
                            avatarBusy = false
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("حذف عکس", color = Bone) }
            }
        }
      }
      item(key = "account") {
        SettingsCard("حساب من") {
            SohBatField(displayName, { displayName = it }, "نام نمایشی", Icons.Filled.Person)
            Spacer(Modifier.height(12.dp))
            PrimaryButton("ذخیره نام", enabled = displayName.isNotBlank() &&
                displayName.trim() != user.displayName && !accountBusy) {
                accountBusy = true
                scope.launch {
                    runCatching { api.updateDisplayName(displayName) }
                        .onSuccess {
                            onUserUpdated(it)
                            displayName = it.displayName
                            status = "نام نمایشی ذخیره شد." to false
                        }
                        .onFailure { status = (it.message ?: "نام ذخیره نشد.") to true }
                    accountBusy = false
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("تغییر رمز عبور", color = Bone, style = MaterialTheme.typography.bodyLarge)
            Text("با تغییر رمز، بقیه دستگاه‌ها از حساب بیرون می‌روند و همین گوشی وارد می‌ماند.",
                color = Muted, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(12.dp))
            SohBatField(currentPassword, { currentPassword = it }, "رمز فعلی",
                Icons.Filled.Person, password = true)
            Spacer(Modifier.height(12.dp))
            SohBatField(newPassword, { newPassword = it }, "رمز تازه، دست‌کم ۸ حرف",
                Icons.Filled.Person, password = true)
            Spacer(Modifier.height(12.dp))
            SohBatField(repeatPassword, { repeatPassword = it }, "تکرار رمز تازه",
                Icons.Filled.Person, password = true)
            Spacer(Modifier.height(12.dp))
            PrimaryButton("تغییر رمز", enabled = !accountBusy &&
                currentPassword.isNotEmpty() && newPassword.length >= 8 &&
                newPassword == repeatPassword) {
                accountBusy = true
                scope.launch {
                    runCatching { api.changePassword(currentPassword, newPassword) }
                        .onSuccess {
                            currentPassword = ""; newPassword = ""; repeatPassword = ""
                            status = "رمز عوض شد و بقیه دستگاه‌ها بیرون رفتند." to false
                        }
                        .onFailure { status = (it.message ?: "رمز عوض نشد.") to true }
                    accountBusy = false
                }
            }
            if (newPassword.isNotEmpty() && repeatPassword.isNotEmpty() &&
                newPassword != repeatPassword) {
                Spacer(Modifier.height(8.dp))
                Text("رمز تازه و تکرارش یکی نیست.", color = Danger,
                    style = MaterialTheme.typography.bodySmall)
            }
        }
      }
      item(key = "call") {
        SettingsCard("تماس") {
            SettingToggle(
                "صحبت با نگه داشتن دکمه",
                "Push-to-Talk: میکروفون فقط وقتی دکمه بزرگ تماس را نگه داشته‌ای باز است.",
                pushToTalk,
            ) { pushToTalk = it; prefs.pushToTalk = it }
            SettingToggle(
                "ورود به تماس با میکروفون بسته",
                "هر تماس با میکروفون بسته شروع می‌شود.",
                joinMuted,
            ) { joinMuted = it; prefs.joinMuted = it }
            SettingToggle(
                "صدا و لرزش دکمه‌ها",
                "بازخورد کوتاه هنگام ورود، خروج و بستن میکروفون.",
                feedbackOn,
            ) { feedbackOn = it; prefs.feedback = it }
            SettingToggle(
                "حذف نویز",
                "نویز اضافه حذف می‌شود. خاموشش صدا را خام‌تر و حساس‌تر می‌کند.",
                noiseCancellation,
            ) { noiseCancellation = it; prefs.noiseCancellation = it }
            Spacer(Modifier.height(8.dp))
            Text("حساسیت میکروفون", color = Bone, style = MaterialTheme.typography.bodyLarge)
            Text("زیاد، صدای آرام را هم می‌گیرد. تغییرهای میکروفون از تماس بعدی اعمال می‌شوند.",
                color = Muted, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Charcoal).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    MicSensitivity.LOW to "کم",
                    MicSensitivity.MEDIUM to "متوسط",
                    MicSensitivity.HIGH to "زیاد",
                ).forEach { (value, label) ->
                    val selected = micSensitivity == value
                    Box(
                        Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(11.dp))
                            .background(if (selected) Saffron else Color.Transparent)
                            .clickable { micSensitivity = value; prefs.micSensitivity = value },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (selected) OnSaffron else Muted,
                            style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
      }
      item(key = "server") {
        SettingsCard("سرور") {
            SohBatField(server, { server = it }, "آدرس سرور", Icons.Filled.Link, ltr = true, keyboard = KeyboardType.Uri)
            Spacer(Modifier.height(13.dp))
            PrimaryButton("ذخیره سرور") {
                val changed = Prefs.normalizeServer(server) != prefs.server
                prefs.server = server; server = prefs.server
                prefs.rememberServer(server)
                status = (if (changed) "سرور عوض شد؛ دوباره وارد شو." else "ذخیره شد.") to false
                if (changed) onLogout()
            }
        }
      }
      item(key = "icon") {
        SettingsCard("آیکون برنامه") {
            Text("آیکونی که بیرون اپ روی گوشی دیده می‌شود.", color = Muted, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(false to "روشن", true to "تیره").forEach { (value, label) ->
                    val selected = dark == value
                    // Instant selection colours: three animations per tile
                    // recomposed the card while scrolling past it.
                    val tileColor = if (selected) Saffron.copy(alpha = 0.14f) else Charcoal
                    val tileBorder = if (selected) Saffron else StrokeC
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                            .background(tileColor)
                            .border(1.5.dp, tileBorder, RoundedCornerShape(18.dp))
                            .clickable {
                                dark = value; prefs.darkIcon = value; setAppIcon(context, value)
                                status = "آیکون $label انتخاب شد." to false
                            }
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            // Drawable PNGs, not adaptive-icon mipmaps:
                            // painterResource on an adaptive icon crashed settings.
                            painter = painterResource(if (value) R.drawable.sohbat_logo_dark else R.drawable.sohbat_logo),
                            contentDescription = "آیکون $label",
                            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.height(9.dp))
                        Text(label + if (selected) "، انتخاب شده" else "",
                            color = if (selected) Saffron else Bone,
                            style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
      }
      item(key = "background") {
        SettingsCard("تماس در پس‌زمینه") {
            Text(
                "تماس با سرویس پس‌زمینه برقرار می‌ماند. اگر روی سامسونگ یا شیائومی در بازی یا با صفحه خاموش قطع شد، " +
                    "در تنظیمات برنامه، بخش باتری را روی «بدون محدودیت» بگذار و شروع خودکار را هم اجازه بده. " +
                    "نام دقیق این گزینه‌ها روی هر گوشی فرق می‌کند.",
                color = Muted, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(13.dp))
            OutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}")))
                    }.onFailure { status = "تنظیمات برنامه باز نشد." to true }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text("رفتن به تنظیمات برنامه", color = Bone) }
        }
      }
      item(key = "logs") {
        SettingsCard("لاگ خطا") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = {
                    scope.launch {
                        logs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            SohBatLog.read()
                        }.ifBlank { "لاگی نیست." }
                    }
                }, modifier = Modifier.weight(1f).heightIn(min = 50.dp), shape = RoundedCornerShape(14.dp)) {
                    Text("نمایش لاگ", color = Bone)
                }
                OutlinedButton(onClick = {
                    if (logs.isNotBlank()) clipboard.setText(AnnotatedString(logs))
                    status = "لاگ کپی شد." to false
                }, modifier = Modifier.weight(1f).heightIn(min = 50.dp), shape = RoundedCornerShape(14.dp)) {
                    Text("کپی لاگ", color = Bone)
                }
                OutlinedButton(onClick = { SohBatLog.clear(); logs = "" },
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp), shape = RoundedCornerShape(14.dp)) {
                    Text("پاک کردن", color = Bone)
                }
            }
            // Instant: animating the height of a 20k log re-laid-out the
            // whole settings list every frame.
            if (logs.isNotBlank()) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(logs, fontSize = 11.sp, lineHeight = 17.sp, color = Muted,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(Charcoal).padding(13.dp))
                    }
                }
            }
        }
      }
      item(key = "logout") {
        Button(onClick = onLogout, shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("خروج از حساب", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
}

/** Compact live-call strip so chat stays usable during a voice call
 *  without the full call panel eating the screen. */
@Composable
private fun CallStrip() {
    val call by CallManager.ui.collectAsStateWithLifecycle()
    if (call.state == CallState.IDLE) return
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(SurfaceHigh)
            .border(1.dp, Teal.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LocalVoiceBars()
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(call.channelName, color = Bone, style = MaterialTheme.typography.titleMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when (call.state) {
                    CallState.CONNECTED -> "تماس برقرار است"
                    CallState.CONNECTING -> "در حال اتصال"
                    CallState.RECONNECTING -> "در حال وصل شدن دوباره"
                    else -> "تماس"
                },
                color = Teal, style = MaterialTheme.typography.bodySmall, maxLines = 1,
            )
        }
        IconButton(
            onClick = { CallManager.setMuted(!call.muted) },
            enabled = call.canSpeak,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                if (call.muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                contentDescription = if (call.muted) "باز کردن میکروفون" else "بستن میکروفون",
                tint = if (call.muted) Danger else Bone,
            )
        }
        IconButton(onClick = { CallManager.leave() }, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.CallEnd, contentDescription = "قطع تماس", tint = Danger)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatBubble(
    message: ChatMessage, mine: Boolean, showAuthor: Boolean,
    onLongPress: () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.Start else Arrangement.End,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!mine) {
            if (showAuthor) {
                Avatar(
                    message.authorName, size = 34,
                    userId = if (message.authorHasAvatar) message.authorId else null,
                    refreshKey = message.authorAvatarVersion,
                )
            } else {
                Spacer(Modifier.width(42.dp))
            }
            Spacer(Modifier.width(8.dp))
        }
        Column(
            Modifier.fillMaxWidth(0.78f)
                .combinedClickable(onClick = {}, onLongClick = onLongPress)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp, topEnd = 18.dp,
                        bottomStart = if (mine) 6.dp else 18.dp,
                        bottomEnd = if (mine) 18.dp else 6.dp,
                    )
                )
                .background(if (mine) Saffron.copy(alpha = 0.16f) else SurfaceC)
                .border(
                    1.dp,
                    if (mine) Saffron.copy(alpha = 0.45f) else StrokeC,
                    RoundedCornerShape(
                        topStart = 18.dp, topEnd = 18.dp,
                        bottomStart = if (mine) 6.dp else 18.dp,
                        bottomEnd = if (mine) 18.dp else 6.dp,
                    ),
                )
                .padding(horizontal = 13.dp, vertical = 9.dp),
        ) {
            if (!mine && showAuthor) {
                Text(message.authorName, color = Teal,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
            }
            Text(message.body, color = Bone, style = MaterialTheme.typography.bodyLarge)
            val time = formatChatTime(message.createdAt)
            val meta = listOfNotNull(
                if (message.editedAt != null) "ویرایش‌شده" else null,
                time.ifBlank { null },
            ).joinToString("، ")
            if (meta.isNotBlank()) {
                Text(meta, color = Muted, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.End))
            }
        }
    }
}

/**
 * Text-channel chat. The server also broadcasts over WebSocket, but the
 * Android client has no socket yet, so an open chat polls lightly
 * (3 s, cursor-based) only while it is on screen and foregrounded;
 * closing the chat or backgrounding the app stops polling entirely.
 */
@Composable
private fun ChatScreen(
    api: Api, user: User, channel: Channel, communityName: String,
    permissions: MemberPermissions, onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var messages by remember(channel.id) { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var loading by remember(channel.id) { mutableStateOf(true) }
    var error by remember(channel.id) { mutableStateOf<String?>(null) }
    var draft by remember(channel.id) { mutableStateOf("") }
    var sending by remember(channel.id) { mutableStateOf(false) }
    var hasOlder by remember(channel.id) { mutableStateOf(false) }
    var menuFor by remember(channel.id) { mutableStateOf<ChatMessage?>(null) }
    var editing by remember(channel.id) { mutableStateOf<ChatMessage?>(null) }
    var confirmDelete by remember(channel.id) { mutableStateOf<ChatMessage?>(null) }
    var loadingOlder by remember(channel.id) { mutableStateOf(false) }
    val listState = rememberLazyListState()

    fun scrollToBottom(animated: Boolean = true) {
        scope.launch {
            val last = messages.size - 1
            if (last >= 0) {
                if (animated) listState.animateScrollToItem(last)
                else listState.scrollToItem(last)
            }
        }
    }

    LaunchedEffect(channel.id) {
        runCatching { api.messages(channel.id, limit = 50) }
            .onSuccess { page ->
                messages = ChatMessages.merge(emptyList(), page)
                hasOlder = page.size >= 50
                error = null
            }
            .onFailure { error = it.message ?: "پیام‌ها گرفته نشد." }
        loading = false
        scrollToBottom(animated = false)
    }
    // Live tail while the chat is open and the app is foregrounded.
    LaunchedEffect(channel.id, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(3000)
                val after = messages.lastOrNull()?.seq
                // Empty/failed first load still recovers by polling the
                // latest page instead of waiting for a manual retry.
                val fresh = runCatching {
                    api.messages(channel.id, limit = 50, afterSeq = after)
                }.getOrNull() ?: continue
                if (after == null && fresh.isNotEmpty()) {
                    messages = ChatMessages.merge(messages, fresh)
                    hasOlder = fresh.size >= 50
                    error = null
                    scrollToBottom(animated = false)
                    continue
                }
                if (fresh.isNotEmpty()) {
                    val nearBottom = listState.layoutInfo.visibleItemsInfo
                        .lastOrNull()?.index?.let { it >= messages.size - 2 } ?: true
                    messages = ChatMessages.merge(messages, fresh)
                    if (nearBottom) scrollToBottom()
                }
                // Reconcile the latest page so edits and deletions by
                // others show up too, not only brand-new messages.
                val latest = runCatching { api.messages(channel.id, limit = 50) }
                    .getOrNull()
                if (latest != null && messages.isNotEmpty()) {
                    val floor = latest.minOfOrNull { it.seq }
                    val kept = if (floor == null) messages else messages.filter { old ->
                        old.seq < floor || latest.any { it.id == old.id }
                    }
                    messages = ChatMessages.merge(kept, latest)
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "بازگشت", tint = Bone)
            }
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(SurfaceHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Tag, contentDescription = null, tint = Teal,
                    modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(channel.name, color = Bone, style = MaterialTheme.typography.titleLarge,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (communityName.isBlank()) "کانال متنی" else "$communityName، کانال متنی",
                    color = Muted, style = MaterialTheme.typography.bodySmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(Modifier.padding(horizontal = 16.dp)) { CallStrip() }

        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Saffron, modifier = Modifier.size(26.dp),
                        strokeWidth = 3.dp)
                    Spacer(Modifier.height(12.dp))
                    Text("در حال گرفتن پیام‌ها", color = Muted)
                }
            }
            error != null && messages.isEmpty() -> Box(
                Modifier.weight(1f).fillMaxWidth().padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ErrorNote(error!!)
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            loading = true; error = null
                            scope.launch {
                                runCatching { api.messages(channel.id, limit = 50) }
                                    .onSuccess { page ->
                                        messages = ChatMessages.merge(emptyList(), page)
                                        hasOlder = page.size >= 50
                                        scrollToBottom(animated = false)
                                    }
                                    .onFailure { error = it.message ?: "پیام‌ها گرفته نشد." }
                                loading = false
                            }
                        },
                        modifier = Modifier.heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Saffron, contentColor = OnSaffron),
                    ) { Text("تلاش دوباره") }
                }
            }
            messages.isEmpty() -> Box(
                Modifier.weight(1f).fillMaxWidth().padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(Icons.Filled.Tag, "هنوز پیامی نیست",
                    "اولین پیام این کانال را تو بفرست.")
            }
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (hasOlder) {
                    item(key = "older") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(
                                enabled = !loadingOlder,
                                onClick = {
                                    val before = messages.firstOrNull()?.seq ?: return@TextButton
                                    loadingOlder = true
                                    scope.launch {
                                        runCatching {
                                            api.messages(channel.id, limit = 50, beforeSeq = before)
                                        }.onSuccess { page ->
                                            hasOlder = page.size >= 50
                                            val added = page.count { old ->
                                                messages.none { it.id == old.id }
                                            }
                                            messages = ChatMessages.merge(messages, page)
                                            if (added > 0) listState.scrollToItem(added)
                                        }.onFailure { error = it.message }
                                        loadingOlder = false
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(if (loadingOlder) "در حال گرفتن" else "پیام‌های قدیمی‌تر",
                                    color = Teal)
                            }
                        }
                    }
                }
                itemsIndexed(messages, key = { _, m -> m.id }) { index, message ->
                    val previous = messages.getOrNull(index - 1)
                    ChatBubble(
                        message = message,
                        mine = message.authorId == user.id,
                        showAuthor = previous == null || previous.authorId != message.authorId,
                        onLongPress = {
                            if (message.authorId == user.id ||
                                permissions.deleteOthersMessages) {
                                menuFor = message
                            }
                        },
                    )
                }
            }
        }

        error?.takeIf { messages.isNotEmpty() }?.let {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { ErrorNote(it) }
        }
        if (!permissions.sendMessages && editing == null) {
            Row(
                Modifier.fillMaxWidth().background(SurfaceC)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.MicOff, contentDescription = null, tint = Muted,
                    modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("مجوز ارسال پیام در این جمع را نداری؛ فقط می‌توانی بخوانی.",
                    color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (permissions.sendMessages || editing != null) Row(
            Modifier.fillMaxWidth().background(SurfaceC)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            if (editing != null) {
                IconButton(
                    onClick = { editing = null; draft = "" },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "لغو ویرایش", tint = Muted)
                }
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= ChatMessages.MAX_CHARS) draft = it },
                placeholder = {
                    Text(if (editing != null) "پیام را ویرایش کن" else "پیام بنویس", color = Muted)
                },
                modifier = Modifier.weight(1f),
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Saffron, unfocusedBorderColor = StrokeC,
                    focusedContainerColor = Charcoal, unfocusedContainerColor = Charcoal,
                    cursorColor = Saffron,
                    focusedTextColor = Bone, unfocusedTextColor = Bone,
                ),
            )
            Spacer(Modifier.width(10.dp))
            val canSend = ChatMessages.isSendable(draft) && !sending
            Box(
                Modifier.size(52.dp).clip(CircleShape)
                    .background(if (canSend) Saffron else SurfaceHigh)
                    .clickable(enabled = canSend) {
                        val body = draft.trim()
                        val target = editing
                        sending = true
                        scope.launch {
                            runCatching {
                                if (target != null) api.editMessage(channel.id, target.id, body)
                                else api.sendMessage(channel.id, body)
                            }
                                .onSuccess { sent ->
                                    messages = ChatMessages.merge(messages, listOf(sent))
                                    draft = ""
                                    editing = null
                                    error = null
                                    if (target == null) scrollToBottom()
                                }
                                .onFailure {
                                    error = it.message
                                        ?: if (target != null) "ویرایش ذخیره نشد."
                                        else "پیام فرستاده نشد."
                                }
                            sending = false
                        }
                    }
                    .semantics { contentDescription = if (editing != null) "ذخیره ویرایش" else "فرستادن پیام" },
                contentAlignment = Alignment.Center,
            ) {
                if (sending) {
                    CircularProgressIndicator(color = OnSaffron, modifier = Modifier.size(22.dp),
                        strokeWidth = 3.dp)
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null,
                        tint = if (canSend) OnSaffron else Muted, modifier = Modifier.size(23.dp))
                }
            }
        }
    }

    menuFor?.let { message ->
        val mine = message.authorId == user.id
        AlertDialog(
            onDismissRequest = { menuFor = null },
            containerColor = SurfaceC,
            title = { Text("پیام", color = Bone, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    Text(message.body, color = Muted, style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(14.dp))
                    if (mine) {
                        OutlinedButton(
                            onClick = {
                                editing = message
                                draft = message.body
                                menuFor = null
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, tint = Bone,
                                modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(6.dp)); Text("ویرایش پیام", color = Bone)
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    OutlinedButton(
                        onClick = { confirmDelete = message; menuFor = null },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = Danger,
                            modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp)); Text("حذف پیام", color = Danger)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { menuFor = null },
                    modifier = Modifier.heightIn(min = 48.dp)) { Text("بستن", color = Muted) }
            },
        )
    }

    confirmDelete?.let { message ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = SurfaceC,
            title = { Text("حذف پیام", color = Bone, style = MaterialTheme.typography.titleLarge) },
            text = { Text("این پیام برای همه حذف می‌شود و برگشتی ندارد.",
                color = Muted, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = null
                        scope.launch {
                            runCatching { api.deleteMessage(channel.id, message.id) }
                                .onSuccess {
                                    messages = ChatMessages.remove(messages, message.id)
                                    if (editing?.id == message.id) {
                                        editing = null; draft = ""
                                    }
                                }
                                .onFailure { error = it.message ?: "پیام حذف نشد." }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Danger, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("بله، حذف شود") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)) { Text("لغو", color = Muted) }
            },
        )
    }
}

private fun setAppIcon(context: android.content.Context, dark: Boolean) {
    runCatching {
        val pm = context.packageManager
        val light = ComponentName(context, "ir.sohbat.app.MainActivityLight")
        val darkC = ComponentName(context, "ir.sohbat.app.MainActivityDark")
        // Enable target first so the launcher never has zero icons.
        pm.setComponentEnabledSetting(if (dark) darkC else light,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        pm.setComponentEnabledSetting(if (dark) light else darkC,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        SohBatLog.log("icon_changed", "dark=$dark")
    }.onFailure { SohBatLog.log("icon_change_error", it.javaClass.simpleName) }
}
