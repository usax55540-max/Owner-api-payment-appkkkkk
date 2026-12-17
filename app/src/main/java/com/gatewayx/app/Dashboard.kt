package com.gatewayx.app

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun DashboardScreen(store: Store, onLogout: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var apiKey by remember { mutableStateOf(store.apiKey) }
    var revealed by remember { mutableStateOf<String?>(null) }
    var orders by remember { mutableStateOf<JSONObject?>(null) }
    var online by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var utr by remember { mutableStateOf("") }
    var output by remember { mutableStateOf<String?>(null) }
    var outputIsError by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var confirmVerify by remember { mutableStateOf(false) }

    // Live refresh: har 2 second me orders ka status
    LaunchedEffect(apiKey) {
        while (true) {
            val k = apiKey
            if (k != null) {
                try {
                    orders = Api.orders(k)
                    online = true
                } catch (e: Exception) {
                    online = false
                }
            }
            delay(2000)
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {

        // ---- Header ----
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedLogo(44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("GATEWAY X", color = GxWhite, fontWeight = FontWeight.Black, fontSize = 18.sp, letterSpacing = 2.sp)
                Text("Hi, ${store.username ?: "user"}", color = GxMuted, fontSize = 12.sp)
            }
            PulseDot(online)
            Spacer(Modifier.width(6.dp))
            Text(
                if (online) "LIVE" else "OFFLINE",
                color = if (online) GxGreen else GxMuted,
                fontSize = 11.sp, fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(18.dp))

        // ---- Bank ----
        GlassCard {
            Text("BANK", color = GxMuted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Text(store.bank ?: "-", color = GxWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(14.dp))

        // ---- API key ----
        GlassCard {
            Text("API KEY", color = GxMuted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(8.dp))
            val rev = revealed
            when {
                rev != null -> {
                    GreenBox(rev)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Ye key ek baar dikh rahi hai. Save kar lo, dobara nahi dikhegi.",
                        color = GxMuted, fontSize = 12.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    PremiumButton("Done", outlined = true) { revealed = null }
                }
                apiKey != null -> {
                    Text(
                        "gx_****************" + (apiKey?.takeLast(4) ?: ""),
                        color = GxGreen, fontFamily = FontFamily.Monospace, fontSize = 14.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    PremiumButton("Revoke key", outlined = true, loading = busy) {
                        val t = store.token.orEmpty()
                        scope.launch {
                            busy = true
                            try { Api.revokeKey(t) } catch (e: Exception) { }
                            store.apiKey = null
                            apiKey = null
                            busy = false
                        }
                    }
                }
                else -> {
                    Text("Key nahi hai. Banao, phir phone sync aur live status chalega.", color = GxMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    PremiumButton("API key banao", loading = busy) {
                        val t = store.token.orEmpty()
                        scope.launch {
                            busy = true
                            try {
                                val k = Api.createKey(t)
                                store.apiKey = k
                                apiKey = k
                                revealed = k
                                HeartbeatService.start(ctx)
                            } catch (e: Exception) {
                                output = e.message ?: "Key nahi bani"
                                outputIsError = true
                            } finally {
                                busy = false
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---- Orders stats ----
        GlassCard {
            Text("ORDERS", color = GxMuted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(12.dp))
            val c = orders?.optJSONObject("counts")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatTile("generated", c?.optInt("generated") ?: 0, GxMuted)
                StatTile("pending", c?.optInt("pending") ?: 0, GxWhite)
                StatTile("confirmed", c?.optInt("confirmed") ?: 0, GxGreen)
                StatTile("expired", c?.optInt("expired") ?: 0, GxRed)
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---- New order ----
        GlassCard {
            Text("NAYA ORDER", color = GxMuted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(10.dp))
            PremiumField(
                amountText,
                { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                "Amount (₹)"
            )
            Spacer(Modifier.height(12.dp))
            PremiumButton("Order banao") {
                val k = apiKey
                val amt: Double = amountText.toDoubleOrNull() ?: 0.0
                when {
                    k == null -> { output = "Pehle API key banao"; outputIsError = true }
                    amt <= 0.0 -> { output = "Sahi amount daalo"; outputIsError = true }
                    else -> scope.launch {
                        busy = true
                        try {
                            output = Api.createOrder(k, amt).toString(2)
                            outputIsError = false
                            amountText = ""
                        } catch (e: Exception) {
                            output = e.message ?: "Error"
                            outputIsError = true
                        } finally {
                            busy = false
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---- Orders list ----
        GlassCard {
            Text("ORDERS LIST", color = GxMuted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            val arr = orders?.optJSONArray("orders")
            if (arr == null || arr.length() == 0) {
                Spacer(Modifier.height(8.dp))
                Text("Abhi koi order nahi", color = GxMuted, fontSize = 13.sp)
            } else {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("₹ ${o.optDouble("amount")}", color = GxWhite, fontWeight = FontWeight.Bold)
                            Text(
                                "UTR: ${o.optString("payment_utr", "-").ifBlank { "-" }}",
                                color = GxMuted, fontSize = 11.sp
                            )
                        }
                        StatusPill(o.optString("status"))
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---- UTR lookup + verify ----
        GlassCard {
            Text("UTR", color = GxMuted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(10.dp))
            PremiumField(utr, { utr = it.trim() }, "UTR number")
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PremiumButton("Payment dekho", outlined = true, modifier = Modifier.weight(1f)) {
                    val k = apiKey
                    when {
                        k == null -> { output = "Pehle API key banao"; outputIsError = true }
                        utr.isBlank() -> { output = "UTR daalo"; outputIsError = true }
                        else -> scope.launch {
                            busy = true
                            try {
                                output = Api.lookup(k, utr).toString(2)
                                outputIsError = false
                            } catch (e: Exception) {
                                output = e.message ?: "Error"
                                outputIsError = true
                            } finally {
                                busy = false
                            }
                        }
                    }
                }
                PremiumButton("Verify payment", modifier = Modifier.weight(1f)) {
                    when {
                        apiKey == null -> { output = "Pehle API key banao"; outputIsError = true }
                        utr.isBlank() -> { output = "UTR daalo"; outputIsError = true }
                        else -> confirmVerify = true
                    }
                }
            }
            AnimatedVisibility(visible = output != null) {
                Column(Modifier.padding(top = 12.dp)) {
                    if (outputIsError) {
                        Text(output ?: "", color = GxRed, fontSize = 13.sp)
                    } else {
                        GreenBox(output ?: "")
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---- Endpoints ----
        GlassCard {
            Text("ENDPOINTS", color = GxMuted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(10.dp))
            GreenBox(Config.endpointsText())
        }
        Spacer(Modifier.height(20.dp))

        // ---- Footer ----
        PremiumButton("Telegram par contact karo", outlined = true) {
            ctx.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(Config.TELEGRAM_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
            Text("Logout", color = GxMuted)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Thanks for using GATEWAY X",
            color = GxMuted, fontSize = 11.sp,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
        )
    }

    // ---- Verify confirmation ----
    if (confirmVerify) {
        AlertDialog(
            onDismissRequest = { confirmVerify = false },
            containerColor = GxCard,
            title = { Text("Verify karein?", color = GxWhite) },
            text = {
                Text(
                    "Ye UTR ek hi baar verify hoga. Dobara verify nahi hoga, lekin lookup se data kabhi bhi dekh sakte ho.",
                    color = GxMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmVerify = false
                    val k = apiKey
                    if (k != null) {
                        scope.launch {
                            busy = true
                            try {
                                output = Api.verify(k, utr).toString(2)
                                outputIsError = false
                            } catch (e: ApiException) {
                                output = e.message ?: "Error"
                                outputIsError = true
                            } catch (e: Exception) {
                                output = "Network error"
                                outputIsError = true
                            } finally {
                                busy = false
                            }
                        }
                    }
                }) {
                    Text("Haan, verify", color = GxGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmVerify = false }) {
                    Text("Cancel", color = GxMuted)
                }
            }
        )
    }
}

@Composable
fun StatTile(label: String, value: Int, color: Color) {
    val animated by animateIntAsState(targetValue = value, animationSpec = tween(600), label = label)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$animated", color = color, fontSize = 22.sp, fontWeight = FontWeight.Black)
        Text(label, color = GxMuted, fontSize = 10.sp)
    }
}
