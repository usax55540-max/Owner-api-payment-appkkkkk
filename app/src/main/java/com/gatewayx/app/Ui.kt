package com.gatewayx.app

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val GxBlack = Color(0xFF000000)
val GxWhite = Color(0xFFFFFFFF)
val GxGreen = Color(0xFF22C55E)
val GxMuted = Color(0xFF8A8A8A)
val GxRed = Color(0xFFEF4444)
val GxCard = Color(0xFF0A0A0A)

private val GxScheme = darkColorScheme(
    background = GxBlack, surface = GxBlack,
    primary = GxGreen, onPrimary = GxBlack,
    onBackground = GxWhite, onSurface = GxWhite
)

@Composable
fun GatewayXTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = GxScheme, content = content)
}

// Ghoomta hua gradient logo
@Composable
fun AnimatedLogo(logoSize: Dp = 80.dp) {
    val t = rememberInfiniteTransition(label = "logo")
    val rot by t.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "rot"
    )
    val pulse by t.animateFloat(
        initialValue = 0.94f, targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    Box(Modifier.size(logoSize).scale(pulse), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().rotate(rot)) {
            val w = size.minDimension * 0.07f
            drawCircle(
                brush = Brush.sweepGradient(listOf(GxGreen, GxWhite, GxGreen, Color.Transparent, GxGreen)),
                radius = size.minDimension / 2f - w / 2f,
                style = Stroke(width = w)
            )
        }
        Text("GX", color = GxWhite, fontWeight = FontWeight.Black, fontSize = (logoSize.value * 0.28f).sp)
    }
}

@Composable
fun PulseDot(on: Boolean) {
    val t = rememberInfiniteTransition(label = "dot")
    val a by t.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "dota"
    )
    Box(
        Modifier.size(9.dp).clip(CircleShape)
            .background(if (on) GxGreen.copy(alpha = a) else GxMuted)
    )
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(GxCard)
            .border(1.dp, GxGreen.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            .padding(18.dp),
        content = content
    )
}

// Press karne par thoda dab jata hai (spring animation)
@Composable
fun PremiumButton(
    text: String,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    outlined: Boolean = false,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.5f),
        label = "btn"
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(if (outlined) Color.Transparent else GxGreen)
            .border(1.dp, if (outlined) GxGreen else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(interactionSource = src, indication = null, enabled = !loading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = if (outlined) GxGreen else GxBlack,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text,
                color = if (outlined) GxGreen else GxBlack,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
fun PremiumField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    secret: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = if (secret) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GxWhite,
            unfocusedTextColor = GxWhite,
            focusedBorderColor = GxGreen,
            unfocusedBorderColor = GxMuted,
            focusedLabelColor = GxGreen,
            unfocusedLabelColor = GxMuted,
            cursorColor = GxGreen
        )
    )
}

@Composable
fun SegmentedToggle(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF111111)).padding(4.dp)
    ) {
        options.forEach { (key, label) ->
            val active = key == selected
            val bg by animateColorAsState(
                targetValue = if (active) GxGreen else Color.Transparent,
                animationSpec = tween(300),
                label = "seg"
            )
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .clickable { onSelect(key) }
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(label, color = if (active) GxBlack else GxMuted, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// Green JSON / endpoint box. Yaha SelectionContainer nahi hai, isliye copy nahi hota.
@Composable
fun GreenBox(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GxBlack)
            .border(1.dp, GxGreen, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Text(text, color = GxGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
    }
}

@Composable
fun StatusPill(status: String) {
    val c = when (status) {
        "confirmed" -> GxGreen
        "expired" -> GxRed
        "pending" -> GxWhite
        else -> GxMuted
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, c, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(status.uppercase(), color = c, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
