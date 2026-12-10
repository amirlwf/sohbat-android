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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

private val Charcoal = Color(0xFF171310)
private val SurfaceC = Color(0xFF241D18)
private val Bone = Color(0xFFF3EAD9)
private val Muted = Color(0xFFB8A88F)
private val Saffron = Color(0xFFF5A623)
private val Teal = Color(0xFF3FA08C)
private val Danger = Color(0xFFE4572E)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Saffron, background = Charcoal, surface = SurfaceC,
                onBackground = Bone, onSurface = Bone, onPrimary = Color(0xFF241600),
            )) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(Modifier.fillMaxSize(), color = Charcoal) { SohBatRoot() }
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
    val scope = rememberCoroutineScope()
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
        if (!micGranted) micAsked = false
        if (prefs.token != null) {
            runCatching { api.me() }.onSuccess { user = it; screen = Screen.HOME }
                .onFailure { prefs.token = null }
            loading = false
        }
    }

    if (!micGranted && !micAsked) {
        AlertDialog(
            onDismissRequest = { micAsked = true },
            title = { Text("دسترسی میکروفون") },
            text = { Text("برای تماس صوتی در SohBat به دسترسی میکروفون نیاز است. بدون آن صدای تو به بقیه نمی‌رسد.") },
            confirmButton = {
                Button(onClick = {
                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) { Text("اجازه میکروفون") }
            },
            dismissButton = { TextButton(onClick = { micAsked = true }) { Text("فعلاً نه") } }
        )
    }

    AnimatedContent(screen, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) }, label = "screen") { s ->
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Saffron)
            }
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
private fun BrandHeader() {
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PulseBars(active = true, level = 0.7f)
        Spacer(Modifier.height(8.dp))
        Text("SohBat", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Bone)
        Text("صحبت ۰٫۱", color = Muted, fontSize = 13.sp)
    }
}

@Composable
fun PulseBars(active: Boolean, level: Float, modifier: Modifier = Modifier) {
    val heights = listOf(10, 22, 34, 18, 26)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        heights.forEachIndexed { i, h ->
            val target = if (active) (h * (0.45f + level.coerceIn(0f, 1f) * 0.9f)).dp else 8.dp
            val animated by animateFloatAsState(target.value, tween(180), label = "bar$i")
            Box(
                Modifier.width(5.dp).height(animated.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (active) Saffron else Muted)
            )
        }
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
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        BrandHeader()
        OutlinedTextField(server, { server = it }, label = { Text("آدرس سرور") }, singleLine = true,
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        if (register) {
            OutlinedTextField(displayName, { displayName = it }, label = { Text("نام نمایشی") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
        }
        OutlinedTextField(username, { username = it }, label = { Text("نام کاربری") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(password, { password = it }, label = { Text("رمز عبور") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth())
        error?.let { Spacer(Modifier.height(10.dp)); Text(it, color = Danger) }
        Spacer(Modifier.height(18.dp))
        Button(
            enabled = !busy && username.isNotBlank() && password.isNotBlank() && (!register || displayName.isNotBlank()),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Saffron),
            onClick = {
                busy = true; error = null; prefs.server = server; server = prefs.server
                scope.launch {
                    runCatching {
                        if (register) api.register(username.trim(), displayName.trim(), password)
                        else api.login(username.trim(), password)
                    }.onSuccess(onDone).onFailure { error = it.message }
                    busy = false
                }
            }) { Text(if (register) "ساخت حساب" else "ورود", fontWeight = FontWeight.Bold) }
        TextButton(onClick = { register = !register; error = null }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(if (register) "حساب دارم، ورود" else "حساب ندارم، ثبت‌نام", color = Teal)
        }
        Text("اولین حساب روی هر سرور، ادمین آن سرور می‌شود.", color = Muted, fontSize = 12.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally))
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
    var dialog by remember { mutableStateOf<String?>(null) }
    var input by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        scope.launch {
            runCatching { api.communities() }.onSuccess { list ->
                communities = list
                if (selected == null) selected = list.firstOrNull()
                selected?.let { sel -> channels = runCatching { api.channels(sel.id) }.getOrDefault(emptyList()) }
            }.onFailure { error = it.message }
        }
    }
    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(selected?.id) {
        selected?.let { sel -> channels = runCatching { api.channels(sel.id) }.getOrDefault(emptyList()) }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(user.displayName, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(if (user.isAdmin) "ادمین سرور" else "کاربر", color = if (user.isAdmin) Saffron else Muted, fontSize = 12.sp)
            }
            OutlinedButton(onClick = onSettings) { Text("تنظیمات") }
        }
        if (!micGranted) {
            Spacer(Modifier.height(10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3A2418))) {
                Column(Modifier.padding(14.dp)) {
                    Text("دسترسی میکروفون داده نشده است؛ تماس صوتی بدون آن کار نمی‌کند.", color = Bone)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onRequestMic, colors = ButtonDefaults.buttonColors(containerColor = Saffron)) {
                            Text("دادن دسترسی")
                        }
                        OutlinedButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}")))
                        }) { Text("تنظیمات گوشی") }
                    }
                }
            }
        }
        error?.let { Spacer(Modifier.height(8.dp)); Text(it, color = Danger) }

        if (call.state != CallState.IDLE) {
            Spacer(Modifier.height(12.dp))
            CallPanel(call)
        }

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("جمع‌ها", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (user.isAdmin) TextButton(onClick = { dialog = "community"; input = "" }) { Text("جمع تازه", color = Saffron) }
            TextButton(onClick = { dialog = "join"; input = "" }) { Text("عضویت با کد", color = Teal) }
        }
        if (communities.isEmpty()) {
            Text(if (user.isAdmin) "هنوز جمعی نیست. اولین جمع را بساز." else "هنوز عضو جمعی نیستی. با کد دعوت ادمین عضو شو.",
                color = Muted)
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(communities) { c ->
                val active = c.id == selected?.id
                Card(
                    colors = CardDefaults.cardColors(containerColor = if (active) Color(0xFF332619) else SurfaceC),
                    modifier = Modifier.fillMaxWidth().clickable { selected = c }
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(c.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${c.memberCount} عضو", color = Muted, fontSize = 12.sp)
                    }
                }
                if (active) {
                    Column(Modifier.padding(start = 8.dp, top = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        channels.forEach { ch ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(SurfaceC).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (ch.type == "voice") "صدا" else "متن", color = Teal, fontSize = 12.sp)
                                Spacer(Modifier.width(10.dp))
                                Text(ch.name, modifier = Modifier.weight(1f))
                                if (ch.type == "voice") {
                                    Button(
                                        enabled = !busy && micGranted && call.state == CallState.IDLE,
                                        colors = ButtonDefaults.buttonColors(containerColor = Saffron),
                                        onClick = {
                                            busy = true; error = null
                                            scope.launch {
                                                runCatching {
                                                    val token = api.voiceToken(ch.id)
                                                    CallManager.join(context, ch, token)
                                                }.onFailure { error = it.message ?: "اتصال برقرار نشد." }
                                                busy = false
                                            }
                                        }) { Text("ورود") }
                                }
                            }
                        }
                        if (channels.isEmpty()) Text("کانالی نیست.", color = Muted, fontSize = 13.sp)
                        if (user.isAdmin) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { dialog = "channel"; input = "" }) { Text("کانال تازه") }
                                OutlinedButton(onClick = {
                                    scope.launch {
                                        runCatching { api.createInvite(c.id) }
                                            .onSuccess { inviteCode = it }
                                            .onFailure { error = it.message }
                                    }
                                }) { Text("کد دعوت") }
                            }
                        } else {
                            Text("ساخت کانال و دعوت با ادمین است.", color = Muted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    inviteCode?.let { code ->
        AlertDialog(onDismissRequest = { inviteCode = null }, title = { Text("کد دعوت") },
            text = { Text(code, fontWeight = FontWeight.Bold, fontSize = 20.sp) },
            confirmButton = { Button(onClick = { inviteCode = null }) { Text("بستن") } })
    }
    dialog?.let { kind ->
        val title = when (kind) { "community" -> "جمع تازه"; "channel" -> "کانال صدای تازه"; else -> "عضویت با کد دعوت" }
        AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(title) },
            text = {
                OutlinedTextField(input, { input = it }, singleLine = true,
                    label = { Text(if (kind == "join") "کد دعوت" else "نام") })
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
                }) { Text("انجام") }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text("لغو") } }
        )
    }
}

@Composable
private fun CallPanel(call: CallUiState) {
    val stateText = when (call.state) {
        CallState.CONNECTING -> "در حال اتصال..."
        CallState.CONNECTED -> "متصل"
        CallState.RECONNECTING -> "اتصال قطع شد، در حال وصل شدن دوباره..."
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
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF2A2018)),
        modifier = Modifier.fillMaxWidth().border(1.dp, stateColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PulseBars(active = call.state == CallState.CONNECTED,
                    level = call.participants.maxOfOrNull { it.audioLevel } ?: 0f)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(call.channelName, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(stateText, color = stateColor, fontSize = 13.sp)
                }
                Text("کیفیت: ${call.quality}", color = Muted, fontSize = 12.sp)
            }
            if (call.quality == "ضعیف" || call.quality == "قطع") {
                Spacer(Modifier.height(6.dp))
                Text("شبکه ضعیف است؛ صدا با بیت‌ریت کمتر و جبران خطا ادامه پیدا می‌کند.", color = Saffron, fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
            call.participants.forEach { p ->
                val ring by animateColorAsState(if (p.speaking) Saffron else Color.Transparent, tween(150), label = "ring")
                val scale by animateFloatAsState(if (p.speaking) 1.06f else 1f, tween(150), label = "scale")
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).scale(scale).clip(CircleShape)
                            .background(SurfaceC).border(2.dp, ring, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Text(p.name.take(1), fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name + if (p.isLocal) " (تو)" else "")
                        Text(when { p.muted -> "میکروفون بسته"; p.speaking -> "در حال صحبت"; else -> "ساکت" },
                            color = Muted, fontSize = 12.sp)
                    }
                    if (p.speaking) PulseBars(active = true, level = p.audioLevel)
                    Spacer(Modifier.width(8.dp))
                    Text(p.quality, color = Muted, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { CallManager.setMuted(!call.muted) }, modifier = Modifier.weight(1f).height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (call.muted) Danger else SurfaceC)) {
                    Text(if (call.muted) "باز کردن میک" else "بستن میک", color = Bone)
                }
                Button(onClick = { CallManager.setDeafened(!call.deafened) }, modifier = Modifier.weight(1f).height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (call.deafened) Danger else SurfaceC)) {
                    Text(if (call.deafened) "شنیدن صدا" else "قطع صدای بقیه", color = Bone)
                }
                Button(onClick = { CallManager.leave() }, modifier = Modifier.weight(1f).height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Danger)) {
                    Text("قطع تماس", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("تنظیمات", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onBack) { Text("بازگشت") }
        }
        Spacer(Modifier.height(16.dp))
        Text("${user.displayName}  •  ${if (user.isAdmin) "ادمین" else "کاربر"}", color = Muted)
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(server, { server = it }, label = { Text("آدرس سرور") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            val changed = Prefs.normalizeServer(server) != prefs.server
            prefs.server = server; server = prefs.server
            saved = if (changed) "سرور عوض شد؛ دوباره وارد شو." else "ذخیره شد."
            if (changed) onLogout()
        }, colors = ButtonDefaults.buttonColors(containerColor = Saffron)) { Text("ذخیره سرور") }
        saved?.let { Spacer(Modifier.height(6.dp)); Text(it, color = Teal) }
        Spacer(Modifier.height(22.dp))
        Text("آیکون برنامه", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(false to "روشن", true to "تیره").forEach { (value, label) ->
                Button(
                    onClick = {
                        dark = value; prefs.darkIcon = value; setAppIcon(context, value)
                        saved = "آیکون $label انتخاب شد."
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (dark == value) Saffron else SurfaceC)
                ) { Text(label + if (dark == value) " (انتخاب شده)" else "", color = if (dark == value) Color(0xFF241600) else Bone) }
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("تماس در پس‌زمینه", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("اگر روی گوشی سامسونگ یا شیائومی تماس در پس‌زمینه قطع شد، در تنظیمات باتری گوشی مصرف باتری SohBat را روی «بدون محدودیت» بگذار.",
            color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(22.dp))
        Text("لاگ خطا", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { logs = SohBatLog.read().ifBlank { "لاگی نیست." } }) { Text("نمایش لاگ") }
            OutlinedButton(onClick = { SohBatLog.clear(); logs = "" }) { Text("پاک کردن") }
        }
        if (logs.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(logs, fontSize = 11.sp, color = Muted)
        }
        Spacer(Modifier.height(28.dp))
        Button(onClick = onLogout, colors = ButtonDefaults.buttonColors(containerColor = Danger),
            modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("خروج از حساب", color = Color.White) }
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
