package com.gatewayx.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Stage { SPLASH, AUTH, PENDING, BANK, PERMS, DASHBOARD }

fun hasSmsPerms(ctx: Context): Boolean =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

// Login ke baad agla step: bank naam nahi hai to bank screen, phir permissions, phir dashboard
fun stageAfterLogin(ctx: Context, store: Store): Stage = when {
    store.bank.isNullOrBlank() -> Stage.BANK
    !hasSmsPerms(ctx) -> Stage.PERMS
    else -> Stage.DASHBOARD
}

@Composable
fun GatewayXApp(store: Store) {
    val ctx = LocalContext.current
    var stage by remember { mutableStateOf(Stage.SPLASH) }
    var pendingUser by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        delay(2200)
        stage = if (store.token == null) Stage.AUTH else stageAfterLogin(ctx, store)
    }

    Box(Modifier.fillMaxSize().background(GxBlack)) {
        AnimatedContent(
            targetState = stage,
            transitionSpec = {
                (fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 10 }) togetherWith
                    fadeOut(tween(250))
            },
            label = "stage"
        ) { s ->
            when (s) {
                Stage.SPLASH -> SplashScreen()
                Stage.AUTH -> AuthScreen(
                    store = store,
                    onPending = { pendingUser = it; stage = Stage.PENDING },
                    onLoggedIn = { stage = stageAfterLogin(ctx, store) }
                )
                Stage.PENDING -> PendingScreen(username = pendingUser, onBack = { stage = Stage.AUTH })
                Stage.BANK -> BankScreen(
                    store = store,
                    onDone = { stage = stageAfterLogin(ctx, store) },
                    onLogout = { store.clear(); stage = Stage.AUTH }
                )
                Stage.PERMS -> PermsScreen(onGranted = {
                    HeartbeatService.start(ctx)
                    stage = Stage.DASHBOARD
                })
                Stage.DASHBOARD -> DashboardScreen(
                    store = store,
                    onLogout = {
                        HeartbeatService.stop(ctx)
                        store.clear()
                        stage = Stage.AUTH
                    }
                )
            }
        }
    }
}

@Composable
fun SplashScreen() {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = show,
            enter = fadeIn(tween(900)) + scaleIn(tween(900), initialScale = 0.6f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedLogo(120.dp)
                Spacer(Modifier.height(16.dp))
                Text("GATEWAY X", color = GxWhite, fontSize = 28.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                Text("payments, verified.", color = GxGreen, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun AuthScreen(store: Store, onPending: (String) -> Unit, onLoggedIn: () -> Unit) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf("login") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedLogo(90.dp)
        Spacer(Modifier.height(10.dp))
        Text("GATEWAY X", color = GxWhite, fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
        Text("secure payment verification", color = GxMuted, fontSize = 12.sp)
        Spacer(Modifier.height(22.dp))
        SegmentedToggle(
            options = listOf("login" to "Login", "signup" to "Create account"),
            selected = mode,
            onSelect = { mode = it; error = null }
        )
        Spacer(Modifier.height(18.dp))
        GlassCard {
            AnimatedVisibility(visible = mode == "signup") {
                Column {
                    PremiumField(email, { email = it }, "Email")
                    Spacer(Modifier.height(12.dp))
                }
            }
            PremiumField(username, { username = it }, "Username")
            Spacer(Modifier.height(12.dp))
            PremiumField(password, { password = it }, "Password", secret = true)
            AnimatedVisibility(visible = error != null) {
                Text(error ?: "", color = GxRed, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
            }
            Spacer(Modifier.height(16.dp))
            PremiumButton(
                text = if (mode == "login") "Login" else "Account banayein",
                loading = busy
            ) {
                scope.launch {
                    busy = true
                    error = null
                    try {
                        if (mode == "signup") {
                            Api.signup(username.trim(), email.trim(), password)
                            onPending(username.trim())
                        } else {
                            val r = Api.login(username.trim(), password)
                            store.token = r.getString("token")
                            store.username = r.getString("username")
                            store.bank = r.optString("bank_name", "")
                            onLoggedIn()
                        }
                    } catch (e: ApiException) {
                        if (e.message?.contains("pending", ignoreCase = true) == true) {
                            onPending(username.trim())
                        } else {
                            error = e.message
                        }
                    } catch (e: Exception) {
                        error = "Network error. Internet check karo."
                    } finally {
                        busy = false
                    }
                }
            }
        }
    }
}

@Composable
fun PendingScreen(username: String, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedLogo(90.dp)
        Spacer(Modifier.height(20.dp))
        Text("Approval pending", color = GxWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "@$username ka account owner ki approval ka wait kar raha hai.",
            color = GxMuted, fontSize = 13.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        PulseDot(on = true)
        Spacer(Modifier.height(24.dp))
        PremiumButton("Login par wapas jao", outlined = true, onClick = onBack)
    }
}

@Composable
fun BankScreen(store: Store, onDone: () -> Unit, onLogout: () -> Unit) {
    val scope = rememberCoroutineScope()
    var bank by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Spacer(Modifier.height(30.dp))
        Text("Apne bank ka naam likho", color = GxWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            "Bank ka naam English me likho, jis bank se tumhe payment notification aate hain.",
            color = GxMuted, fontSize = 13.sp
        )
        Spacer(Modifier.height(20.dp))
        GlassCard {
            PremiumField(bank, { bank = it }, "Bank name (e.g. Airtel Payments Bank)")
        }
        Spacer(Modifier.height(20.dp))
        Text("Enter your bank SMS received format", color = GxWhite, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        GreenBox(Config.SAMPLE_SMS)
        Spacer(Modifier.height(10.dp))
        Text(
            "Ye sample hai. Tumhare bank ka payment SMS isi tarah ka hota hai (debited / credited).",
            color = GxMuted, fontSize = 12.sp
        )
        AnimatedVisibility(visible = error != null) {
            Text(error ?: "", color = GxRed, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
        }
        Spacer(Modifier.height(24.dp))
        PremiumButton("Continue", loading = busy) {
            val name = bank.trim()
            if (name.isBlank()) {
                error = "Bank ka naam likho"
            } else {
                scope.launch {
                    busy = true
                    error = null
                    try {
                        Api.setBank(store.token.orEmpty(), name)
                        store.bank = name
                        onDone()
                    } catch (e: ApiException) {
                        if (e.code == 401) { store.clear(); onLogout() } else error = e.message
                    } catch (e: Exception) {
                        error = "Network error. Internet check karo."
                    } finally {
                        busy = false
                    }
                }
            }
        }
    }
}

@Composable
fun PermsScreen(onGranted: () -> Unit) {
    val ctx = LocalContext.current
    var error by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        if (hasSmsPerms(ctx)) onGranted() else error = "SMS permission zaruri hai. Allow karo."
    }
    val perms = buildList {
        add(Manifest.permission.RECEIVE_SMS)
        add(Manifest.permission.READ_SMS)
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
    }.toTypedArray()

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedLogo(80.dp)
        Spacer(Modifier.height(18.dp))
        Text("Permissions chahiye", color = GxWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Payment SMS apne aap pakadne ke liye ye permissions zaruri hain.",
            color = GxMuted, fontSize = 13.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        listOf(
            "SMS" to "Bank SMS padhna aur pakadna",
            "Notifications" to "Live status dikhana",
            "Background" to "Net band ho to bhi queue chalana"
        ).forEach { (title, desc) ->
            GlassCard(Modifier.padding(vertical = 5.dp)) {
                Text(title, color = GxGreen, fontWeight = FontWeight.Bold)
                Text(desc, color = GxMuted, fontSize = 12.sp)
            }
        }
        AnimatedVisibility(visible = error != null) {
            Text(error ?: "", color = GxRed, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
        }
        Spacer(Modifier.height(24.dp))
        PremiumButton("Sab permissions allow karo") { launcher.launch(perms) }
    }
}
