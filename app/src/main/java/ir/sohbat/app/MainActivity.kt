package ir.sohbat.app

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

// Warm night-room identity from DESIGN.md: charcoal ground, bone text,
// saffron only for voice activity and the primary action, teal only for
// connection health. Vazirmatn is embedded (OFL, see assets/fonts/OFL.txt)
// because Persian legibility at small sizes is the product's voice.
private val Charcoal = Color(0xFF14100D)
private val CharcoalTop = Color(0xFF211912)
private val SurfaceC = Color(0xFF261E17)
private val SurfaceHigh = Color(0xFF32261B)
private val Stroke = Color(0xFF453626)
private val Bone = Color(0xFFF6EDDC)
private val Muted = Color(0xFFC9B696)
private val Saffron = Color(0xFFF5A623)
private val SaffronDeep = Color(0xFFD97E06)
private val OnSaffron = Color(0xFF2A1700)
private val Teal = Color(0xFF4FB8A2)
private val Danger = Color(0xFFE4572E)

private val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_extrabold, FontWeight.ExtraBold),
)

private fun sohbatTypography() = Typography(
    displaySmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 44.sp),
    headlineMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 36.sp),
    titleLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 26.sp),
    bodyLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 27.sp),
    bodyMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 24.sp),
    labelMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 22.sp),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Saffron, onPrimary = OnSaffron,
                    background = Charcoal, onBackground = Bone,
                    surface = SurfaceC, onSurface = Bone,
                    surfaceVariant = SurfaceHigh, onSurfaceVariant = Muted,
                    outline = Stroke, error = Danger,
                ),
                typography = sohbatTypography(),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(CharcoalTop, Charcoal, Charcoal))
                        )
                    ) { SohBatRoot() }
                }
            }
        }
    }
}

private enum class Screen { AUTH, HOME, SETTINGS }

@Composable
private fun SohBatRoot() {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val api = remember { Api(prefs) }
    var user by remember { mutableStateOf<User?>(null) }
    var screen by remember { mutableStateOf(Screen.AUTH) }
    var loading by remember { mutableStateOf(prefs.token != null) }
    var micGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var micAsked by remember { mutableStateOf(false) }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted; micAsked = true
        SohBatLog.log("mic_permission", "granted=$granted")
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        if (prefs.token != null) {
            runCatching { api.me() }.onSuccess { user = it; screen = Screen.HOME }
                .onFailure { prefs.token = null }
            loading = false
        }
    }

    if (!micGranted && !micAsked) {
        AlertDialog(
            onDismissRequest = { micAsked = true },
            containerColor = SurfaceC,
            icon = { Icon(Icons.Filled.Mic, contentDescription = null, tint = Saffron, modifier = Modifier.size(30.dp)) },
            title = { Text("دسترسی میکروفون", style = MaterialTheme.typography.titleLarge) },
            text = { Text("برای تماس صوتی در صحبت به دسترسی میکروفون نیاز است. بدون آن صدای تو به بقیه نمی‌رسد.", color = Muted) },
            confirmButton = {
                Button(onClick = {
                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }, colors = ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = OnSaffron),
                    modifier = Modifier.heightIn(min = 48.dp)) { Text("اجازه میکروفون") }
            },
            dismissButton = { TextButton(onClick = { micAsked = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("فعلاً نه", color = Muted) } }
        )
    }

    AnimatedContent(screen, transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) }, label = "screen") { s ->
        when {
            loading -> LoadingState()
            s == Screen.AUTH || user == null -> AuthScreen(prefs, api) { u -> user = u; screen = Screen.HOME }
            s == Screen.SETTINGS -> SettingsScreen(prefs, user!!,
                onBack = { screen = Screen.HOME },
                onLogout = { CallManager.leave(); prefs.token = null; user = null; screen = Screen.AUTH })
            else -> HomeScreen(api, user!!, micGranted,
                onRequestMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                onSettings = { screen = Screen.SETTINGS })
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
fun PulseBars(active: Boolean, level: Float, modifier: Modifier = Modifier, big: Boolean = false) {
    val heights = listOf(12, 26, 40, 20, 31)
    val unit = if (big) 1.5f else 1f
    Row(modifier.semantics { contentDescription = if (active) "صدا فعال است" else "صدا ساکت است" },
        horizontalArrangement = Arrangement.spacedBy((4 * unit).dp),
        verticalAlignment = Alignment.CenterVertically) {
        heights.forEachIndexed { i, h ->
            val target = if (active) (h * unit * (0.45f + level.coerceIn(0f, 1f) * 0.95f)) else 9f * unit
            val animated by animateFloatAsState(target, tween(170), label = "bar$i")
            Box(
                Modifier.width((5.5f * unit).dp).height(animated.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (active) Saffron else Muted.copy(alpha = 0.55f))
            )
        }
    }
}

@Composable
private fun BrandMark(compact: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(if (compact) 46.dp else 58.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(Saffron, SaffronDeep))),
            contentAlignment = Alignment.Center
        ) { PulseBars(active = true, level = 0.72f) }
        Spacer(Modifier.width(13.dp))
        Column {
            Text("صحبت", style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium)
            Text("SohBat ۰٫۱", color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SohBatField(
    value: String, onChange: (String) -> Unit, label: String,
    icon: ImageVector, ltr: Boolean = false, password: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
) {
    val content: @Composable () -> Unit = {
        OutlinedTextField(
            value = value, onValueChange = onChange, singleLine = true,
            label = { Text(label) },
            leadingIcon = { Icon(icon, contentDescription = null, tint = Muted) },
            visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Saffron, unfocusedBorderColor = Stroke,
                focusedLabelColor = Saffron, unfocusedLabelColor = Muted,
                focusedContainerColor = SurfaceHigh, unfocusedContainerColor = SurfaceC,
                cursorColor = Saffron,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
        )
    }
    // Latin values (server, username, codes) stay LTR inside the RTL screen.
    if (ltr) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { content() } else content()
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean = true, busy: Boolean = false, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled && !busy,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = OnSaffron,
            disabledContainerColor = SurfaceHigh, disabledContentColor = Muted),
        modifier = Modifier.fillMaxWidth().height(56.dp),
    ) {
        if (busy) {
            CircularProgressIndicator(color = OnSaffron, modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
            Spacer(Modifier.width(10.dp))
        }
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

@Composable
private fun AuthScreen(prefs: Prefs, api: Api, onDone: (User) -> Unit) {
    val scope = rememberCoroutineScope()
    var register by remember { mutableStateOf(false) }
    var server by remember { mutableStateOf(prefs.server) }
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.Center
    ) {
        BrandMark()
        Spacer(Modifier.height(16.dp))
        Text("صدای جمع‌تان، بدون دردسر.", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text("وارد سرور صحبت شو، کانال صدا را انتخاب کن و با رفیق‌ها حرف بزن. تماس وقتی از اپ بیرون می‌روی هم برقرار می‌ماند.",
            color = Muted, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(26.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceC),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, Stroke, RoundedCornerShape(24.dp))
        ) {
            Column(Modifier.padding(20.dp)) {
                // Segmented login/register switch: one clear choice, 48dp targets.
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Charcoal).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(false to "ورود", true to "ساخت حساب").forEach { (value, label) ->
                        val selected = register == value
                        Box(
                            Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(11.dp))
                                .background(if (selected) Saffron else Color.Transparent)
                                .clickable { register = value; error = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (selected) OnSaffron else Muted,
                                style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                SohBatField(server, { server = it }, "آدرس سرور", Icons.Filled.Link, ltr = true, keyboard = KeyboardType.Uri)
                Spacer(Modifier.height(12.dp))
                if (register) {
                    SohBatField(displayName, { displayName = it }, "نام نمایشی", Icons.Filled.Person)
                    Spacer(Modifier.height(12.dp))
                }
                SohBatField(username, { username = it }, "نام کاربری", Icons.Filled.Person, ltr = true)
                Spacer(Modifier.height(12.dp))
                SohBatField(password, { password = it }, "رمز عبور", Icons.Filled.Settings,
                    password = true, keyboard = KeyboardType.Password)
                error?.let { Spacer(Modifier.height(14.dp)); ErrorNote(it) }
                Spacer(Modifier.height(20.dp))
                PrimaryButton(
                    text = if (register) "ساخت حساب و ورود" else "ورود به صحبت",
                    busy = busy,
                    enabled = username.isNotBlank() && password.isNotBlank() && (!register || displayName.isNotBlank()),
                ) {
                    busy = true; error = null; prefs.server = server; server = prefs.server
                    scope.launch {
                        runCatching {
                            if (register) api.register(username.trim(), displayName.trim(), password)
                            else api.login(username.trim(), password)
                        }.onSuccess(onDone).onFailure { error = it.message }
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
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            hint?.let { Text(it, color = Muted, style = MaterialTheme.typography.bodySmall) }
        }
        action?.invoke()
    }
}

@Composable
private fun EmptyState(icon: ImageVector, title: String, body: String) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(SurfaceC).border(1.dp, Stroke, RoundedCornerShape(20.dp))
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
private fun Avatar(name: String, speaking: Boolean = false, size: Int = 48) {
    val ring by animateColorAsState(if (speaking) Saffron else Stroke, tween(160), label = "avatarRing")
    val scale by animateFloatAsState(if (speaking) 1.07f else 1f, tween(160), label = "avatarScale")
    Box(
        Modifier.size(size.dp).scale(scale).clip(CircleShape)
            .background(Brush.linearGradient(listOf(SurfaceHigh, SurfaceC)))
            .border(2.dp, ring, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(name.trim().take(1).ifBlank { "؟" }, style = MaterialTheme.typography.titleMedium, color = Bone)
    }
}

@Composable
private fun HomeScreen(api: Api, user: User, micGranted: Boolean, onRequestMic: () -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val call by CallManager.ui.collectAsState()
    var communities by remember { mutableStateOf<List<Community>>(emptyList()) }
    var selected by remember { mutableStateOf<Community?>(null) }
    var channels by remember { mutableStateOf<List<Channel>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(true) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var input by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        refreshing = true
        scope.launch {
            runCatching { api.communities() }.onSuccess { list ->
                communities = list
                if (selected == null) selected = list.firstOrNull()
                selected?.let { sel -> channels = runCatching { api.channels(sel.id) }.getOrDefault(emptyList()) }
            }.onFailure { error = it.message }
            refreshing = false
        }
    }
    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(selected?.id) {
        selected?.let { sel -> channels = runCatching { api.channels(sel.id) }.getOrDefault(emptyList()) }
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
                    Icon(Icons.Filled.Refresh, contentDescription = "تازه‌سازی", tint = Muted)
                }
                IconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Settings, contentDescription = "تنظیمات", tint = Bone)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = SurfaceC), shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, Stroke, RoundedCornerShape(22.dp))) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(user.displayName, speaking = call.state == CallState.CONNECTED && !call.muted, size = 54)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(user.displayName, style = MaterialTheme.typography.titleLarge,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (user.isAdmin) "ادمین سرور" else "عضو سرور",
                            color = if (user.isAdmin) Saffron else Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    if (call.state == CallState.CONNECTED) PulseBars(active = true,
                        level = call.participants.maxOfOrNull { it.audioLevel } ?: 0f)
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
        if (call.state != CallState.IDLE) {
            item { CallPanel(call) }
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
                    if (user.isAdmin) "اولین جمع را بساز، کانال صدا اضافه کن و کد دعوت را برای رفیق‌ها بفرست."
                    else "کد دعوت را از ادمین بگیر و با دکمه عضویت با کد وارد شو.")
            }
        }
        items(communities, key = { it.id }) { c ->
            val active = c.id == selected?.id
            Card(
                colors = CardDefaults.cardColors(containerColor = if (active) SurfaceHigh else SurfaceC),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
                    .border(1.dp, if (active) Saffron.copy(alpha = 0.65f) else Stroke, RoundedCornerShape(22.dp))
                    .clickable { selected = c }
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
                    }
                    if (active) {
                        Spacer(Modifier.height(16.dp))
                        if (channels.isEmpty()) {
                            Text("کانالی نیست.", color = Muted, style = MaterialTheme.typography.bodyMedium)
                        }
                        channels.forEach { ch ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(16.dp)).background(Charcoal)
                                    .border(1.dp, Stroke, RoundedCornerShape(16.dp))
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
                                    Text(if (ch.type == "voice") "کانال صدا" else "کانال متن",
                                        color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                                if (ch.type == "voice") {
                                    Button(
                                        enabled = !busy && micGranted && call.state == CallState.IDLE,
                                        modifier = Modifier.height(48.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = OnSaffron,
                                            disabledContainerColor = SurfaceHigh, disabledContentColor = Muted),
                                        onClick = {
                                            busy = true; error = null
                                            scope.launch {
                                                runCatching {
                                                    val token = api.voiceToken(ch.id)
                                                    CallManager.join(context, ch, token)
                                                }.onFailure { error = it.message ?: "اتصال برقرار نشد." }
                                                busy = false
                                            }
                                        }) {
                                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(5.dp)); Text("ورود")
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (user.isAdmin) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { dialog = "channel"; input = "" },
                                    modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(14.dp)) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = Bone, modifier = Modifier.size(19.dp))
                                    Spacer(Modifier.width(5.dp)); Text("کانال تازه", color = Bone)
                                }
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
                        } else {
                            Text("ساخت کانال و دعوت با ادمین است.", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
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
        val title = when (kind) { "community" -> "جمع تازه"; "channel" -> "کانال صدای تازه"; else -> "عضویت با کد دعوت" }
        AlertDialog(
            onDismissRequest = { dialog = null }, containerColor = SurfaceC,
            title = { Text(title, style = MaterialTheme.typography.titleLarge) },
            text = {
                SohBatField(input, { input = it },
                    if (kind == "join") "کد دعوت" else "نام",
                    if (kind == "join") Icons.Filled.Link else Icons.Filled.Group,
                    ltr = kind == "join")
            },
            confirmButton = {
                Button(enabled = input.isNotBlank() && !busy, onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            when (kind) {
                                "community" -> { val c = api.createCommunity(input.trim()); selected = c }
                                "channel" -> selected?.let { api.createChannel(it.id, input.trim(), "voice") }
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
private fun CallPanel(call: CallUiState) {
    val stateText = when (call.state) {
        CallState.CONNECTING -> "در حال اتصال"
        CallState.CONNECTED -> "متصل و در حال صحبت"
        CallState.RECONNECTING -> "اتصال قطع شد، در حال وصل شدن دوباره"
        CallState.DISCONNECTED -> "اتصال قطع شد"
        CallState.ERROR -> call.error ?: "خطای اتصال"
        CallState.IDLE -> ""
    }
    val stateColor by animateColorAsState(
        when (call.state) {
            CallState.CONNECTED -> Teal
            CallState.RECONNECTING, CallState.CONNECTING -> Saffron
            else -> Danger
        }, tween(300), label = "callState"
    )
    // Speaking ring breathes only while someone is actually speaking.
    val anyoneSpeaking = call.participants.any { it.speaking }
    val transition = rememberInfiniteTransition(label = "speakingRing")
    val ringAlpha by transition.animateFloat(
        initialValue = 0.35f, targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "ringAlpha"
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceHigh),
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.fillMaxWidth().border(
            1.5.dp,
            if (anyoneSpeaking) Saffron.copy(alpha = ringAlpha) else stateColor.copy(alpha = 0.55f),
            RoundedCornerShape(26.dp)
        )
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(Charcoal),
                    contentAlignment = Alignment.Center) {
                    PulseBars(active = call.state == CallState.CONNECTED,
                        level = call.participants.maxOfOrNull { it.audioLevel } ?: 0f)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(call.channelName, style = MaterialTheme.typography.titleLarge,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(stateColor))
                        Spacer(Modifier.width(7.dp))
                        Text(stateText, color = stateColor, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("کیفیت", color = Muted, style = MaterialTheme.typography.bodySmall)
                    Text(call.quality, style = MaterialTheme.typography.labelLarge,
                        color = if (call.quality == "ضعیف" || call.quality == "قطع") Saffron else Teal)
                }
            }
            if (call.quality == "ضعیف" || call.quality == "قطع") {
                Spacer(Modifier.height(12.dp))
                Text("شبکه ضعیف است؛ صدا با بیت‌ریت کمتر و جبران خطا ادامه پیدا می‌کند.",
                    color = Saffron, style = MaterialTheme.typography.bodySmall)
            }
            if (call.participants.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                call.participants.forEach { p ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (p.speaking) Saffron.copy(alpha = 0.10f) else Color.Transparent)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(p.name, speaking = p.speaking, size = 46)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name + if (p.isLocal) " (تو)" else "",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(when { p.muted -> "میکروفون بسته"; p.speaking -> "در حال صحبت"; else -> "ساکت" },
                                color = if (p.speaking) Saffron else Muted,
                                style = MaterialTheme.typography.bodySmall)
                        }
                        if (p.speaking) PulseBars(active = true, level = p.audioLevel)
                        Spacer(Modifier.width(10.dp))
                        Text(p.quality, color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CallControl(
                    icon = if (call.muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    label = if (call.muted) "باز کردن میک" else "بستن میک",
                    active = call.muted, modifier = Modifier.weight(1f)
                ) { CallManager.setMuted(!call.muted) }
                CallControl(
                    icon = if (call.deafened) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                    label = if (call.deafened) "شنیدن صدا" else "قطع صدای بقیه",
                    active = call.deafened, modifier = Modifier.weight(1f)
                ) { CallManager.setDeafened(!call.deafened) }
                Button(
                    onClick = { CallManager.leave() },
                    modifier = Modifier.weight(1f).height(62.dp),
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
private fun CallControl(icon: ImageVector, label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick, modifier = modifier.height(62.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (active) Danger else Charcoal,
            contentColor = Bone
        ),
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
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceC), shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, Stroke, RoundedCornerShape(22.dp))) {
        Column(Modifier.padding(19.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(13.dp))
            content()
        }
    }
}

@Composable
private fun SettingsScreen(prefs: Prefs, user: User, onBack: () -> Unit, onLogout: () -> Unit) {
    val context = LocalContext.current
    var server by remember { mutableStateOf(prefs.server) }
    var dark by remember { mutableStateOf(prefs.darkIcon) }
    var logs by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "بازگشت", tint = Bone)
            }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text("تنظیمات", style = MaterialTheme.typography.headlineMedium)
                Text("${user.displayName}، ${if (user.isAdmin) "ادمین سرور" else "عضو سرور"}",
                    color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            BrandMark(compact = true)
        }
        saved?.let {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Teal.copy(alpha = 0.14f))
                .border(1.dp, Teal.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Teal))
                Spacer(Modifier.width(10.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
        }
        SettingsCard("سرور") {
            SohBatField(server, { server = it }, "آدرس سرور", Icons.Filled.Link, ltr = true, keyboard = KeyboardType.Uri)
            Spacer(Modifier.height(13.dp))
            PrimaryButton("ذخیره سرور") {
                val changed = Prefs.normalizeServer(server) != prefs.server
                prefs.server = server; server = prefs.server
                saved = if (changed) "سرور عوض شد؛ دوباره وارد شو." else "ذخیره شد."
                if (changed) onLogout()
            }
        }
        SettingsCard("آیکون برنامه") {
            Text("آیکونی که بیرون اپ روی گوشی دیده می‌شود.", color = Muted, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(false to "روشن", true to "تیره").forEach { (value, label) ->
                    val selected = dark == value
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                            .background(if (selected) Saffron.copy(alpha = 0.14f) else Charcoal)
                            .border(1.5.dp, if (selected) Saffron else Stroke, RoundedCornerShape(18.dp))
                            .clickable {
                                dark = value; prefs.darkIcon = value; setAppIcon(context, value)
                                saved = "آیکون $label انتخاب شد."
                            }
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(if (value) R.mipmap.ic_launcher_dark else R.mipmap.ic_launcher),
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
        SettingsCard("تماس در پس‌زمینه") {
            Text("اگر روی گوشی سامسونگ یا شیائومی تماس در پس‌زمینه قطع شد، در تنظیمات باتری گوشی مصرف باتری صحبت را روی «بدون محدودیت» بگذار.",
                color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
        SettingsCard("لاگ خطا") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { logs = SohBatLog.read().ifBlank { "لاگی نیست." } },
                    modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(14.dp)) {
                    Text("نمایش لاگ", color = Bone)
                }
                OutlinedButton(onClick = { SohBatLog.clear(); logs = "" },
                    modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(14.dp)) {
                    Text("پاک کردن", color = Bone)
                }
            }
            if (logs.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(logs, fontSize = 11.sp, lineHeight = 17.sp, color = Muted,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(Charcoal).padding(13.dp))
                }
            }
        }
        Button(onClick = onLogout, shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("خروج از حساب", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(6.dp))
    }
}

private fun setAppIcon(context: android.content.Context, dark: Boolean) {
    val pm = context.packageManager
    val light = ComponentName(context, "ir.sohbat.app.MainActivityLight")
    val darkC = ComponentName(context, "ir.sohbat.app.MainActivityDark")
    // Enable target first so the launcher never has zero icons.
    pm.setComponentEnabledSetting(if (dark) darkC else light,
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
    pm.setComponentEnabledSetting(if (dark) light else darkC,
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
    SohBatLog.log("icon_changed", "dark=$dark")
}
