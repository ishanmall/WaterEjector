package com.waterejector.ui.screens.home

import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlin.math.*

// --- Mock Classes (Replace with your actual Engine & Enums) ---
enum class WaveType { SINE, COSINE, SIN_COS }
enum class PlayMode { FIXED, SWEEP_EXP_UP, SWEEP_EXP_DOWN, PULSE, BEAT_FREQUENCY, FM_MODULATION, AM_MODULATION, CHIRP }
enum class Preset(val hz: Int, val label: String) { S165(165, "Standard") }
class Engine {
    var onFrequencyChanged: ((Float) -> Unit)? = null
    fun playMode(freq: Int, wave: WaveType, mode: PlayMode) {}
    fun setFrequency(freq: Int) {}
    fun setPhase(phase: Float) {}
    fun setVolume(vol: Float) {}
    fun stop() {}
    fun pause() {}
    fun resume() {}
}
// --------------------------------------------------------------

// --- Premium Design System Colors ---
val PrimaryBlue = Color(0xFF2563EB)
val AccentCyan = Color(0xFF00C2FF)
val SuccessGreen = Color(0xFF22C55E)
val StopRed = Color(0xFFEF4444)
val AppBackground = Color(0xFFF7F9FC)
val GlassWhite = Color.White.copy(alpha = 0.85f)
val GradientPrimary = Brush.horizontalGradient(listOf(PrimaryBlue, AccentCyan))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController? = null) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat() }
    val haptic = LocalHapticFeedback.current

    val engine = remember { Engine() }
    var isPlaying by remember { mutableStateOf(false) }
    var freq by remember { mutableStateOf(165f) }
    var wave by remember { mutableStateOf(WaveType.SINE) }
    var playMode by remember { mutableStateOf(PlayMode.FIXED) }
    var phase by remember { mutableStateOf(0f) }
    var vol by remember { mutableStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    var timerOpt by remember { mutableStateOf(180) }
    var elapsed by remember { mutableStateOf(0) }
    var showAdvanced by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(1000)
            elapsed++
            if (elapsed >= timerOpt) {
                isPlaying = false
                engine.stop()
                elapsed = 0
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = AppBackground) {
                Spacer(Modifier.height(24.dp))
                Text("Water Ejector", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
                HorizontalDivider()
                NavigationDrawerItem(label = { Text("History") }, selected = false, onClick = { /* Navigate */ }, icon = { Icon(Icons.Default.List, null) })
                NavigationDrawerItem(label = { Text("Settings") }, selected = false, onClick = { /* Navigate */ }, icon = { Icon(Icons.Default.Settings, null) })
                NavigationDrawerItem(label = { Text("About") }, selected = false, onClick = { /* Navigate */ }, icon = { Icon(Icons.Default.Info, null) })
            }
        }
    ) {
        Scaffold(
            containerColor = AppBackground,
            topBar = {
                TopAppBar(
                    title = { Text("Laboratory", fontWeight = FontWeight.Medium, fontSize = 18.sp) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        IconButton(onClick = { /* Coroutine to open drawer */ }) {
                            Icon(Icons.Default.Menu, "Menu")
                        }
                    }
                )
            }
        ) { padding ->
            Box(modifier = Modifier
                .fillMaxSize()
                .padding(padding)) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(500)) }, label = "ScreenState"
                ) { playing ->
                    if (playing) {
                        PlayingView(
                            freq = freq.toInt(), wave = wave, mode = playMode, elapsed = elapsed, total = timerOpt,
                            onStop = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                isPlaying = false
                                elapsed = 0
                                engine.stop()
                            }
                        )
                    } else {
                        IdleView(
                            freq = freq, wave = wave, playMode = playMode, phase = phase, vol = vol, maxVol = maxVol,
                            timerOpt = timerOpt, showAdvanced = showAdvanced,
                            onFreqChange = { newFreq ->
                                if (newFreq.toInt() != freq.toInt()) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                freq = newFreq
                            },
                            onWaveChange = { wave = it }, onModeChange = { playMode = it },
                            onPhaseChange = { phase = it }, onVolChange = { vol = it },
                            onTimerChange = { timerOpt = it }, onToggleAdvanced = { showAdvanced = !showAdvanced },
                            onStart = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                isPlaying = true
                                engine.setVolume(vol)
                                engine.setFrequency(freq.toInt())
                                engine.playMode(freq.toInt(), wave, playMode)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IdleView(
    freq: Float, wave: WaveType, playMode: PlayMode, phase: Float, vol: Float, maxVol: Float,
    timerOpt: Int, showAdvanced: Boolean,
    onFreqChange: (Float) -> Unit, onWaveChange: (WaveType) -> Unit, onModeChange: (PlayMode) -> Unit,
    onPhaseChange: (Float) -> Unit, onVolChange: (Float) -> Unit, onTimerChange: (Int) -> Unit,
    onToggleAdvanced: () -> Unit, onStart: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero Section
        HeroFrequencyDisplay(freq = freq.toInt(), isPlaying = false)

        Spacer(modifier = Modifier.height(32.dp))

        // DJ Style Dial
        CircularFrequencyDial(
            currentValue = freq,
            onValueChange = onFreqChange,
            modifier = Modifier.size(220.dp)
        )

        Spacer(modifier = Modifier.height(40.dp))

        // Play Modes (Horizontal Chips)
        SectionTitle("Play Mode")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(PlayMode.entries) { mode ->
                PremiumChip(
                    text = mode.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                    isSelected = mode == playMode,
                    onClick = { onModeChange(mode) }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Waveforms
        SectionTitle("Waveform")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WaveType.entries.forEach { w ->
                PremiumChip(
                    text = w.name,
                    isSelected = wave == w,
                    onClick = { onWaveChange(w) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Start Button
        BreathingStartButton(onClick = onStart)

        Spacer(modifier = Modifier.height(24.dp))

        // Advanced Settings Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onToggleAdvanced() }
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Advanced Settings", color = Color.Gray, fontWeight = FontWeight.Medium)
            Icon(
                imageVector = if (showAdvanced) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = Color.Gray
            )
        }

        AnimatedVisibility(visible = showAdvanced) {
            Column(modifier = Modifier.fillMaxWidth()) {
                GlassCard {
                    Text("Phase Shift: ${phase.toInt()}°", fontWeight = FontWeight.Medium)
                    Slider(value = phase, onValueChange = onPhaseChange, valueRange = 0f..360f, colors = defaultSliderColors())
                }
                Spacer(modifier = Modifier.height(16.dp))
                GlassCard {
                    Text("Volume: ${(vol / maxVol * 100).toInt()}%", fontWeight = FontWeight.Medium)
                    Slider(value = vol, onValueChange = onVolChange, valueRange = 0f..maxVol, colors = defaultSliderColors())
                }
                Spacer(modifier = Modifier.height(16.dp))
                GlassCard {
                    Text("Timer", fontWeight = FontWeight.Medium)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf(30 to "30s", 60 to "1m", 120 to "2m", 180 to "3m").forEach { (t, l) ->
                            FilterChip(
                                selected = timerOpt == t,
                                onClick = { onTimerChange(t) },
                                label = { Text(l) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlue, selectedLabelColor = Color.White)
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(100.dp)) // Space for scrolling
    }
}

@Composable
fun PlayingView(freq: Int, wave: WaveType, mode: PlayMode, elapsed: Int, total: Int, onStop: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Animated Speaker ripples
        Box(modifier = Modifier
            .size(200.dp)
            .padding(top = 20.dp), contentAlignment = Alignment.Center) {
            RippleEffect()
            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(64.dp), tint = PrimaryBlue)
        }

        Spacer(modifier = Modifier.height(24.dp))
        HeroFrequencyDisplay(freq = freq, isPlaying = true)
        Text("${wave.name} • ${mode.name.replace("_", " ")}", color = Color.Gray)

        Spacer(modifier = Modifier.height(40.dp))

        // DSP Real-time Oscilloscope
        GlassCard(modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)) {
            Text("LIVE TELEMETRY", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AccentCyan)
            Spacer(modifier = Modifier.height(8.dp))
            OscilloscopeView(frequency = freq)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Power: 84%", fontSize = 12.sp, color = Color.Gray)
                Text("Energy: 0.92 J", fontSize = 12.sp, color = Color.Gray)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Progress
        val progress = (elapsed.toFloat() / total).coerceIn(0f, 1f)
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = PrimaryBlue,
            trackColor = Color.LightGray.copy(alpha = 0.5f)
        )
        Text(String.format("%02d:%02d / %02d:%02d", elapsed / 60, elapsed % 60, total / 60, total % 60), modifier = Modifier.padding(top = 8.dp), color = Color.Gray)

        Spacer(modifier = Modifier.height(32.dp))

        // Stop Button
        Button(
            onClick = onStop,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            colors = ButtonDefaults.buttonColors(containerColor = StopRed),
            shape = RoundedCornerShape(32.dp)
        ) {
            Text("STOP CLEANING", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}

// --- Custom Premium Components ---

@Composable
fun HeroFrequencyDisplay(freq: Int, isPlaying: Boolean) {
    val floatAnim by rememberInfiniteTransition("float").animateFloat(
        initialValue = 0f, targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(2000, easing = EaseInOutSine), RepeatMode.Reverse), label = ""
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (!isPlaying) {
            Icon(
                Icons.Rounded.WaterDrop,
                contentDescription = null,
                tint = PrimaryBlue,
                modifier = Modifier
                    .size(48.dp)
                    .offset(y = floatAnim.dp)
            )
        }

        Row(verticalAlignment = Alignment.Bottom) {
            AnimatedContent(
                targetState = freq,
                transitionSpec = {
                    if (targetState > initialState) {
                        slideInVertically { height -> height } + fadeIn() togetherWith slideOutVertically { height -> -height } + fadeOut()
                    } else {
                        slideInVertically { height -> -height } + fadeIn() togetherWith slideOutVertically { height -> height } + fadeOut()
                    }
                }, label = "FreqAnim"
            ) { targetFreq ->
                Text(
                    text = targetFreq.toString(),
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.Black
                )
            }
            Text(" Hz", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.padding(bottom = 12.dp))
        }
    }
}

@Composable
fun CircularFrequencyDial(currentValue: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val minFreq = 20f
    val maxFreq = 500f

    // Map value to angle (-140 to 140 degrees)
    val angleRange = 280f
    val progress = (currentValue - minFreq) / (maxFreq - minFreq)
    val currentAngle = -140f + (progress * angleRange)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val touchAngle = Math
                        .toDegrees(atan2((change.position.y - center.y).toDouble(), (change.position.x - center.x).toDouble()))
                        .toFloat()

                    // Normalize angle to put bottom gap at the bottom
                    var normalizedAngle = touchAngle + 90f
                    if (normalizedAngle < -180f) normalizedAngle += 360f
                    if (normalizedAngle > 180f) normalizedAngle -= 360f

                    if (normalizedAngle in -140f..140f) {
                        val newProgress = (normalizedAngle + 140f) / angleRange
                        val newFreq = (minFreq + (newProgress * (maxFreq - minFreq))).coerceIn(minFreq, maxFreq)
                        onValueChange(newFreq)
                    }
                }
            }) {
            val strokeWidth = 12.dp.toPx()
            val radius = size.minDimension / 2f - strokeWidth

            // Background Track
            drawArc(
                color = Color.LightGray.copy(alpha = 0.3f),
                startAngle = 130f, sweepAngle = angleRange, useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                topLeft = Offset(strokeWidth, strokeWidth),
                size = Size(radius * 2, radius * 2)
            )

            // Active Track Gradient
            drawArc(
                brush = GradientPrimary,
                startAngle = 130f, sweepAngle = currentAngle + 140f, useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                topLeft = Offset(strokeWidth, strokeWidth),
                size = Size(radius * 2, radius * 2)
            )

            // Knob Indicator
            val knobAngleRad = Math.toRadians((currentAngle + 90f).toDouble())
            val knobX = center.x + radius * sin(knobAngleRad).toFloat()
            val knobY = center.y - radius * cos(knobAngleRad).toFloat()
            drawCircle(color = Color.White, radius = 16.dp.toPx(), center = Offset(knobX, knobY))
            drawCircle(color = PrimaryBlue, radius = 16.dp.toPx(), center = Offset(knobX, knobY), style = Stroke(width = 4.dp.toPx()))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("SWIPE TO TUNE", fontSize = 10.sp, color = Color.Gray, letterSpacing = 2.sp)
        }
    }
}

@Composable
fun OscilloscopeView(frequency: Int) {
    val infiniteTransition = rememberInfiniteTransition(label = "")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart), label = ""
    )

    Canvas(modifier = Modifier
        .fillMaxWidth()
        .height(60.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(Color.Black.copy(alpha = 0.8f))) {
        val path = Path()
        val width = size.width
        val height = size.height
        val centerY = height / 2f
        val amplitude = height * 0.4f

        val points = 100
        val freqFactor = (frequency / 500f) * 10f // Visual mapping

        for (i in 0..points) {
            val x = (i.toFloat() / points) * width
            // Simulate complex wave interaction
            val y = centerY + sin((i * 0.1f * freqFactor) + phase) * amplitude * sin(i * 0.05f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(path, color = AccentCyan, style = Stroke(width = 2.dp.toPx()))
    }
}

@Composable
fun BreathingStartButton(onClick: () -> Unit) {
    val scale by rememberInfiniteTransition("pulse").animateFloat(
        initialValue = 1f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1500, easing = EaseInOutSine), RepeatMode.Reverse), label = ""
    )

    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .scale(scale)
            .shadow(16.dp, RoundedCornerShape(36.dp), spotColor = PrimaryBlue),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(36.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(GradientPrimary),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("START CLEANING", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
fun PremiumChip(text: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) PrimaryBlue else Color.White,
        border = if (!isSelected) BorderStroke(1.dp, Color.LightGray.copy(0.5f)) else null,
        shadowElevation = if (isSelected) 8.dp else 2.dp
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            color = if (isSelected) Color.White else Color.DarkGray,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 14.sp
        )
    }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(24.dp), ambientColor = PrimaryBlue, spotColor = PrimaryBlue.copy(alpha = 0.2f))
            .background(GlassWhite, RoundedCornerShape(24.dp))
            .border(1.dp, Color.White, RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Column { content() }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = Color.Gray,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp, start = 4.dp)
    )
}

@Composable
fun RippleEffect() {
    val infiniteTransition = rememberInfiniteTransition(label = "ripple")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart), label = "scale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart), label = "alpha"
    )

    Box(
        modifier = Modifier
            .size(100.dp)
            .scale(scale)
            .border(2.dp, PrimaryBlue.copy(alpha = alpha), CircleShape)
    )
}

@Composable
fun defaultSliderColors() = SliderDefaults.colors(
    thumbColor = PrimaryBlue,
    activeTrackColor = PrimaryBlue,
    inactiveTrackColor = Color.LightGray
)