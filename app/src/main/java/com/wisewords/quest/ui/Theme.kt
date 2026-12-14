package com.wisewords.quest.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object WW {
    val Indigo = Color(0xFF4F46E5)
    val Violet = Color(0xFF7C3AED)
    val Amber = Color(0xFFF59E0B)
    val Mint = Color(0xFF10B981)
    val Coral = Color(0xFFF43F5E)
    val Sky = Color(0xFF0EA5E9)
    val Bg = Color(0xFFF5F3FF)
    val Ink = Color(0xFF1E1B4B)
    val Muted = Color(0xFF6B7280)
    val Soft = Color(0xFFEDE9FE)
    val HeaderBrush = Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF7C3AED), Color(0xFFDB2777)))
    val GoldBrush = Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFF97316)))
    val MintBrush = Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF0EA5E9)))
}

@Composable
fun WiseWordsTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = WW.Indigo, onPrimary = Color.White,
        secondary = WW.Amber, onSecondary = Color.White,
        tertiary = WW.Mint, background = WW.Bg, surface = Color.White,
        onBackground = WW.Ink, onSurface = WW.Ink, primaryContainer = WW.Soft,
        error = WW.Coral,
    )
    val base = Typography()
    val typo = base.copy(
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
    )
    MaterialTheme(colorScheme = colors, typography = typo, content = content)
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
fun GradientBox(brush: Brush, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(brush)
            .padding(18.dp)
    ) { content() }
}

@Composable
fun ProgressBar(value: Float, color: Color = WW.Indigo, height: Dp = 10.dp, track: Color = WW.Soft) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(track)
    ) {
        Box(
            Modifier
                .fillMaxWidth(value.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
fun Ring(value: Float, size: Dp, color: Color, label: String, sub: String) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = this.size.minDimension * 0.11f
            drawArc(
                Color.White.copy(alpha = 0.25f), -90f, 360f, false,
                style = Stroke(stroke, cap = StrokeCap.Round),
                topLeft = Offset(stroke / 2, stroke / 2),
                size = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke)
            )
            drawArc(
                color, -90f, 360f * value.coerceIn(0f, 1f), false,
                style = Stroke(stroke, cap = StrokeCap.Round),
                topLeft = Offset(stroke / 2, stroke / 2),
                size = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
            Text(sub, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
        }
    }
}

@Composable
fun Pill(text: String, bg: Color, fg: Color = Color.White) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) { Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun StatTile(emoji: String, value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 22.sp)
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = WW.Ink)
            Text(label, fontSize = 11.sp, color = WW.Muted, textAlign = TextAlign.Center)
        }
    }
}

/** Maskot: burung hantu "Prof. Owly" dengan gelembung kata. */
@Composable
fun Mascot(message: String, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "owl")
    val bob by t.animateFloat(
        0f, 6f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "bob"
    )
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .padding(top = bob.dp)
                .size(54.dp)
                .clip(CircleShape)
                .background(WW.GoldBrush),
            contentAlignment = Alignment.Center
        ) { Text("🦉", fontSize = 30.sp) }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .padding(12.dp)
        ) { Text(message, color = WW.Ink, fontSize = 14.sp) }
    }
}

/** Efek konfeti sederhana untuk perayaan. */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "confetti")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2600)), label = "p")
    val pieces = remember {
        val r = Random(7)
        List(60) {
            Triple(r.nextFloat(), r.nextFloat(), listOf(WW.Amber, WW.Coral, WW.Mint, WW.Sky, WW.Violet)[r.nextInt(5)])
        }
    }
    Canvas(modifier) {
        pieces.forEachIndexed { i, (x, phase, c) ->
            val y = ((p + phase) % 1f) * size.height
            val sway = sin((p * 6.28f + i) * 2f) * 18f
            val ang = (p * 360f + i * 30f) * 0.01745f
            val w = 14f; val h = 8f
            val cx = x * size.width + sway
            drawLine(
                c, Offset(cx - cos(ang) * w / 2, y - sin(ang) * h / 2),
                Offset(cx + cos(ang) * w / 2, y + sin(ang) * h / 2), strokeWidth = 7f, cap = StrokeCap.Round
            )
        }
    }
}

fun formatDuration(sec: Long): String {
    val h = sec / 3600; val m = (sec % 3600) / 60; val s = sec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

fun rupiah(v: Int): String {
    val s = v.toString().reversed().chunked(3).joinToString(".").reversed()
    return "Rp$s"
}

val Header = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WW.Muted, letterSpacing = 0.5.sp)

@Composable
fun SectionTitle(text: String) {
    Text(text.uppercase(), style = Header, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
}

@Composable
fun VSpace(h: Int) = Spacer(Modifier.height(h.dp))

@Composable
fun RowSpaced(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { content() }
}
