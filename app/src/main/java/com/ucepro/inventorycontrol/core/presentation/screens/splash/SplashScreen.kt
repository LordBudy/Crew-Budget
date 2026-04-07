package com.ucepro.inventorycontrol.core.presentation.screens.splash

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ucepro.inventorycontrol.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val AUTO_EXIT_MS = 3500L

@Composable
fun SplashScreenTypingBoom(
    onFinished: () -> Unit
) {
    val titleAlpha    = remember { Animatable(0f) }
    val subtitleAlpha = remember { Animatable(0f) }
    val logoAlpha     = remember { Animatable(0f) }
    val logoScale     = remember { Animatable(0.62f) }
    val logoShine     = remember { Animatable(0f) }
    val titleShine    = remember { Animatable(0f) }
    val subShine      = remember { Animatable(0f) }
    val breathe       = remember { Animatable(0f) }
    val ringScale     = remember { Animatable(0.5f) }
    val ringAlpha     = remember { Animatable(0f) }
    val boomWave      = remember { Animatable(0f) }
    val exitVortex    = remember { Animatable(0f) }
    val autoProgress  = remember { Animatable(0f) }

    var titleShown    by remember { mutableStateOf("") }
    var subtitleShown by remember { mutableStateOf("") }
    var glitchActive  by remember { mutableStateOf(false) }
    var glitchOffset  by remember { mutableStateOf(0f) }
    var canExit       by remember { mutableStateOf(false) }
    var exiting       by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    // --- runExit объявлена ДО LaunchedEffect ---
    fun runExit() {
        if (exiting) return
        exiting = true
        scope.launch {
            exitVortex.snapTo(0f)
            exitVortex.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
            onFinished()
        }
    }

    // --- Основная последовательность ---
    LaunchedEffect(Unit) {
        delay(200)

        // Глитч + typing тайтла
        titleAlpha.animateTo(1f, tween(180))
        val titleParts = listOf("IN", "VENTORY", " ", "CONTROL")
        titleShown = ""
        for ((i, part) in titleParts.withIndex()) {
            titleShown += part
            if (i < 2) {
                glitchActive = true
                glitchOffset = Random.nextFloat() * 6f - 3f
                delay(60)
                glitchOffset = Random.nextFloat() * 4f - 2f
                delay(40)
                glitchActive = false
                glitchOffset = 0f
            }
            delay(120)
        }

        // Subtitle typing
        delay(120)
        subtitleAlpha.animateTo(1f, tween(200))
        val subParts = listOf("товар", " • ", "финансы", " • ", "отчёты")
        subtitleShown = ""
        for (part in subParts) {
            subtitleShown += part
            delay(110)
        }

        // Logo BOOM
        delay(180)
        logoAlpha.animateTo(1f, tween(160, easing = FastOutSlowInEasing))

        // Кольцо и волна параллельно
        launch {
            ringAlpha.animateTo(0.9f, tween(120))
            ringScale.animateTo(2.2f, tween(600, easing = FastOutSlowInEasing))
            ringAlpha.animateTo(0f, tween(400))
        }
        launch {
            boomWave.snapTo(0f)
            boomWave.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        }

        logoScale.animateTo(1.18f, tween(200, easing = FastOutSlowInEasing))
        logoScale.animateTo(0.95f, tween(180, easing = FastOutSlowInEasing))
        logoScale.animateTo(1.04f, tween(160, easing = FastOutSlowInEasing))
        logoScale.animateTo(1.0f,  tween(140, easing = FastOutSlowInEasing))

        // Shine passes
        logoShine.snapTo(0f)
        logoShine.animateTo(1f, tween(850, easing = LinearEasing))
        titleShine.snapTo(0f)
        titleShine.animateTo(1f, tween(600, easing = LinearEasing))
        subShine.snapTo(0f)
        subShine.animateTo(1f, tween(600, easing = LinearEasing))

        // Пульс дыхания
        repeat(3) {
            if (!isActive) return@repeat
            breathe.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
            breathe.animateTo(0f, tween(800, easing = FastOutSlowInEasing))
        }

        canExit = true

        // Запускаем прогресс автовыхода
        launch {
            autoProgress.animateTo(1f, tween(AUTO_EXIT_MS.toInt(), easing = LinearEasing))
        }
        delay(AUTO_EXIT_MS)
        if (!exiting) runExit()
    }

    // --- Пульсирующее кольцо после появления ---
    LaunchedEffect(canExit) {
        if (!canExit) return@LaunchedEffect
        while (isActive && !exiting) {
            ringAlpha.snapTo(0.35f)
            ringScale.snapTo(0.85f)
            ringScale.animateTo(1.6f, tween(1100, easing = FastOutSlowInEasing))
            ringAlpha.animateTo(0f, tween(900))
            delay(600)
        }
    }

    val p = exitVortex.value.coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(canExit, exiting) {
                detectTapGestures {
                    if (canExit && !exiting) runExit()
                }
            }
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0D1B2A),
                        Color(0xFF050D18)
                    )
                )
            )
    ) {
        DustLayer(
            modifier = Modifier
                .matchParentSize()
                .alpha(0.5f)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = 720f * p
                    scaleX = 1f - 0.55f * p
                    scaleY = 1f - 0.55f * p
                    alpha = 1f - p
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                // --- LOGO ---
                Box(
                    modifier = Modifier.size(300.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BoomParticles(
                        modifier = Modifier.matchParentSize(),
                        progress = boomWave.value
                    )

                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .scale(ringScale.value)
                            .alpha(ringAlpha.value)
                            .border(
                                width = 2.dp,
                                brush = Brush.sweepGradient(
                                    listOf(
                                        Color(0xFF38BDF8),
                                        Color(0xFF22C55E),
                                        Color(0xFF6366F1),
                                        Color(0xFF38BDF8)
                                    )
                                ),
                                shape = CircleShape
                            )
                    )

                    SparklesLayer(
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(logoAlpha.value * 0.9f)
                    )

                    val breatheScale = 1f + 0.012f * breathe.value
                    Image(
                        painter = painterResource(id = R.drawable.logo_splash),
                        contentDescription = null,
                        modifier = Modifier
                            .size(260.dp)
                            .alpha(logoAlpha.value)
                            .scale(logoScale.value * breatheScale)
                    )

                    val s = logoShine.value.coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                translationX = (-1.1f + 2.2f * s) * size.width
                                translationY = (-0.12f + 0.24f * sin(s * PI).toFloat()) * size.height
                                rotationZ = -18f
                                alpha = 0.9f * logoAlpha.value
                                clip = true
                            }
                            .width(50.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color(0xFF38BDF8).copy(alpha = 0f),
                                        Color(0xFF38BDF8).copy(alpha = 0.7f),
                                        Color.White.copy(alpha = 0.5f),
                                        Color(0xFF22C55E).copy(alpha = 0.85f),
                                        Color(0xFF22C55E).copy(alpha = 0f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                Spacer(Modifier.height(4.dp))

                // --- TITLE с глитчем ---
                Box {
                    if (glitchActive) {
                        ShinyText(
                            text = titleShown,
                            baseColor = Color(0xFF38BDF8).copy(alpha = 0.6f),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.5.sp
                            ),
                            alpha = titleAlpha.value,
                            shineProgress = 0f,
                            modifier = Modifier.offset(x = glitchOffset.dp, y = (-1).dp)
                        )
                        ShinyText(
                            text = titleShown,
                            baseColor = Color(0xFFFF4C6A).copy(alpha = 0.45f),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.5.sp
                            ),
                            alpha = titleAlpha.value,
                            shineProgress = 0f,
                            modifier = Modifier.offset(x = (-glitchOffset).dp, y = 1.dp)
                        )
                    }
                    ShinyText(
                        text = titleShown,
                        baseColor = Color.White,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.5.sp,
                            shadow = Shadow(
                                color = Color(0xFF6366F1).copy(alpha = 0.7f),
                                offset = Offset(0f, 0f),
                                blurRadius = 20f
                            )
                        ),
                        alpha = titleAlpha.value,
                        shineProgress = titleShine.value
                    )
                }

                // --- SUBTITLE ---
                ShinyText(
                    text = subtitleShown,
                    baseColor = Color.White.copy(alpha = 0.88f),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        shadow = Shadow(
                            color = Color(0xFF22C55E).copy(alpha = 0.4f),
                            offset = Offset(0f, 0f),
                            blurRadius = 14f
                        )
                    ),
                    alpha = subtitleAlpha.value,
                    shineProgress = subShine.value
                )

                Spacer(Modifier.height(20.dp))

                // --- Прогресс-бар автовыхода ---
                if (canExit) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Нажмите для продолжения",
                            color = Color.White.copy(alpha = 0.55f),
                            style = MaterialTheme.typography.labelMedium.copy(
                                letterSpacing = 0.5.sp
                            )
                        )
                        LinearProgressIndicator(
                            progress = { autoProgress.value },
                            modifier = Modifier
                                .width(160.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(1.dp)),
                            color = Color(0xFF6366F1),
                            trackColor = Color.White.copy(alpha = 0.12f)
                        )
                    }
                }
            }

            // Подпись разработчика
            Text(
                text = "Developer: Lord Budy",
                color = Color.White.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.8.sp,
                    shadow = Shadow(
                        color = Color(0xFF38BDF8).copy(alpha = 0.2f),
                        blurRadius = 10f
                    )
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp)
                    .alpha((1f - p) * 0.9f)
            )
        }
    }
}

// --- Частицы взрыва ---
@Composable
private fun BoomParticles(
    modifier: Modifier = Modifier,
    progress: Float
) {
    val particles = remember {
        List(20) {
            val angle = (it / 20f) * 2f * PI.toFloat()
            val speed = 0.3f + Random.nextFloat() * 0.7f
            val size  = 2f + Random.nextFloat() * 4f
            Triple(angle, speed, size)
        }
    }
    Box(modifier = modifier.drawWithCache {
        onDrawBehind {
            if (progress <= 0f || progress >= 1f) return@onDrawBehind
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxRadius = size.width * 0.6f
            particles.forEach { (angle, speed, sz) ->
                val r = maxRadius * progress * speed
                val x = cx + cos(angle) * r
                val y = cy + sin(angle) * r
                val a = (1f - progress) * 0.85f
                val color = if (speed > 0.6f) Color(0xFF38BDF8) else Color(0xFF22C55E)
                drawCircle(
                    color = color.copy(alpha = a),
                    radius = sz * (1f - progress * 0.5f),
                    center = Offset(x, y)
                )
            }
        }
    })
}

// --- Пылинки на фоне ---
@Composable
private fun DustLayer(modifier: Modifier = Modifier) {
    val dust = remember {
        List(40) {
            DustDot(
                x     = Random.nextFloat(),
                y     = Random.nextFloat(),
                r     = 0.6f + Random.nextFloat() * 1.6f,
                speed = 0.12f + Random.nextFloat() * 0.4f,
                phase = Random.nextFloat()
            )
        }
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (isActive) {
            t.animateTo(1f, tween(2400, easing = LinearEasing))
            t.snapTo(0f)
        }
    }
    Box(modifier = modifier.drawWithCache {
        onDrawBehind {
            val time = t.value
            for (d in dust) {
                val drift = (time * d.speed + d.phase) % 1f
                val cx = size.width * d.x
                val cy = size.height * ((d.y + drift * 0.2f) % 1f)
                val tw = (sin((time + d.phase) * 2f * PI).toFloat() * 0.5f + 0.5f)
                val a  = 0.04f + 0.09f * tw
                drawCircle(Color.White.copy(alpha = a), d.r, Offset(cx, cy))
            }
        }
    })
}

private data class DustDot(
    val x: Float, val y: Float, val r: Float,
    val speed: Float, val phase: Float
)

// --- Искры вокруг логотипа ---
@Composable
private fun SparklesLayer(modifier: Modifier = Modifier) {
    val sparkles = remember {
        List(22) {
            Sparkle(
                x     = 0.1f + Random.nextFloat() * 0.8f,
                y     = 0.1f + Random.nextFloat() * 0.8f,
                r     = 1.0f + Random.nextFloat() * 2.8f,
                phase = Random.nextFloat()
            )
        }
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (isActive) {
            t.animateTo(1f, tween(1400, easing = LinearEasing))
            t.snapTo(0f)
        }
    }
    Box(modifier = modifier.drawWithCache {
        onDrawBehind {
            val time = t.value
            for (sp in sparkles) {
                val tw = (sin((time + sp.phase) * 2f * PI).toFloat() * 0.5f + 0.5f)
                val a  = 0.2f + 0.6f * tw
                val cx = size.width * sp.x
                val cy = size.height * sp.y
                drawCircle(Color(0xFF38BDF8).copy(alpha = a * 0.4f), sp.r * 2.5f, Offset(cx, cy))
                drawCircle(Color(0xFF22C55E).copy(alpha = a * 0.35f), sp.r * 2.0f, Offset(cx + 3f, cy + 2f))
                drawCircle(Color.White.copy(alpha = a * 0.75f), sp.r, Offset(cx, cy))
            }
        }
    })
}

private data class Sparkle(
    val x: Float, val y: Float,
    val r: Float, val phase: Float
)

// --- Текст с волной блика ---
@Composable
private fun ShinyText(
    text: String,
    baseColor: Color,
    style: TextStyle,
    alpha: Float,
    shineProgress: Float,
    modifier: Modifier = Modifier,
    waveWidthPx: Float = 150f
) {
    val measurer = rememberTextMeasurer()
    Text(
        text = text,
        style = style,
        color = baseColor,
        modifier = modifier
            .alpha(alpha)
            .drawWithCache {
                val layout = measurer.measure(AnnotatedString(text), style = style)
                val textW  = layout.size.width.toFloat().coerceAtLeast(1f)
                val textH  = layout.size.height.toFloat().coerceAtLeast(1f)
                val s = shineProgress.coerceIn(0f, 1f)
                val x = (-waveWidthPx) + (textW + waveWidthPx * 2f) * s
                val brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF38BDF8).copy(alpha = 0f),
                        Color(0xFF38BDF8).copy(alpha = 0.85f),
                        Color.White.copy(alpha = 0.6f),
                        Color(0xFF22C55E).copy(alpha = 0.9f),
                        Color(0xFF22C55E).copy(alpha = 0f),
                        Color.Transparent
                    ),
                    start = Offset(x - waveWidthPx, 0f),
                    end   = Offset(x + waveWidthPx, textH)
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(brush = brush, size = Size(textW, textH), blendMode = BlendMode.SrcAtop)
                }
            }
    )
}