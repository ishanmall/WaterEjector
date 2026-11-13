package com.waterejector.ui.screens.home

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.util.Log
import android.view.WindowManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.waterejector.ui.ads.BannerAd
import com.waterejector.ui.ads.InterstitialAdManager
import com.waterejector.ui.engine.*
import com.waterejector.ui.navigation.Routes
import kotlinx.coroutines.delay
import kotlin.math.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController? = null) {
    val context = LocalContext.current
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val maxVol = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat() }

    val engine = remember { Engine() }

    // Preload Interstitial Ad
    LaunchedEffect(Unit) {
        InterstitialAdManager.load(context)
    }

    val haptic = LocalHapticFeedback.current

    val isDark = isSystemInDarkTheme()
    val spaceNavy = if (isDark) Color(0xFF040814) else Color(0xFFE8EEF6)
    val deepBlue = if (isDark) Color(0xFF0A1128) else Color(0xFFFFFFFF)
    val cyberCyan = if (isDark) Color(0xFF00E5FF) else Color(0xFF0091EA)
    val neonPurple = Color(0xFF7000FF)
    val glassWhite = if (isDark) Color(0x12FFFFFF) else Color(0x99FFFFFF)
    val glassBorder = if (isDark) Color(0x24FFFFFF) else Color(0x1A000000)
    val textPrimary = if (isDark) Color.White else Color(0xFF111111)
    val textSecondary = if (isDark) Color.Gray else Color(0xFF555555)

    var isPlaying by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var freq by remember { mutableStateOf(165f) }
    var phase by remember { mutableStateOf(0f) }
    var liveFreq by remember { mutableStateOf(165f) }
    var wave by remember { mutableStateOf(WaveType.SINE) }
    var playMode by remember { mutableStateOf(PlayMode.FIXED) }
    var preset by remember { mutableStateOf(Preset.S165) }
    var isManual by remember { mutableStateOf(false) }
    var vol by remember { mutableStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    var timerOpt by remember { mutableStateOf(180) }
    var elapsed by remember { mutableStateOf(0) }
    var telemetry by remember { mutableStateOf(TelemetryData(0f, 0f, 0f)) }

    var showWaveSheet by remember { mutableStateOf(false) }
    var showModeSheet by remember { mutableStateOf(false) }
    var showPresetMenu by remember { mutableStateOf(false) }
    var showTopMenu by remember { mutableStateOf(false) }
    var showAd by remember { mutableStateOf(true) }

    // Screen On Lock while playing
    DisposableEffect(isPlaying) {
        val activity = context as? Activity
        if (isPlaying) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Engine Lifecycle & Telemetry Hooks
    DisposableEffect(Unit) {
        engine.onFrequencyChanged = { liveFreq = it }
        engine.onTelemetryUpdate = { telemetry = it }
        onDispose {
            isPlaying = false
            try {
                engine.destroy()
            } catch (e: Exception) {
                Log.e("SpeakerCleaner", "Failed to destroy engine on dispose", e)
            }
        }
    }

    // Broadcast receiver for hardware volume button sync
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.action == "android.media.VOLUME_CHANGED_ACTION") {
                    vol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
                    engine.setVolume(vol / maxVol) // Update engine volume ratio
                }
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    LaunchedEffect(isPlaying, isPaused) {
        while (isPlaying && !isPaused) {
            delay(1000)
            elapsed++
            if (elapsed >= timerOpt) {
                isPlaying = false
                isPaused = false

                try {
                    engine.stop()
                } catch (e: Exception) {
                    Log.e("SpeakerCleaner", "Failed to stop engine on timer", e)
                }

                elapsed = 0

                (context as? Activity)?.let { activity ->
                    InterstitialAdManager.show(activity)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(spaceNavy)) {
        PremiumBackgroundEffect(spaceNavy, deepBlue)

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = textPrimary
                    ),
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "💧",
                                    fontSize = 24.sp,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                                Text(
                                    "Speaker Cleaner",
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    fontSize = 20.sp,
                                    fontFamily = FontFamily.SansSerif
                                )
                            }
                            Text(
                                "Acoustic Water Ejection",
                                fontSize = 11.sp,
                                color = cyberCyan,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showTopMenu = true }) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Menu",
                                tint = textPrimary
                            )
                        }

                        DropdownMenu(
                            expanded = showTopMenu,
                            onDismissRequest = { showTopMenu = false },
                            modifier = Modifier.background(deepBlue.copy(alpha = 0.95f))
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text("About App", color = textPrimary)
                                },
                                onClick = {
                                    showTopMenu = false
                                    navController?.navigate(Routes.ABOUT)
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = "About App Info",
                                        tint = cyberCyan
                                    )
                                }
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (showAd) {
                    Column(modifier = Modifier.fillMaxWidth().background(deepBlue.copy(alpha = 0.9f)).border(1.dp, glassBorder, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("SPONSORED", style = MaterialTheme.typography.labelSmall, color = cyberCyan, fontWeight = FontWeight.Bold)
                            IconButton(
                                onClick = { showAd = false },
                                modifier = Modifier.size(20.dp).semantics { contentDescription = "Close Ad" }
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp), tint = textSecondary)
                            }
                        }
                        Box(modifier = Modifier.padding(bottom = 8.dp)) { BannerAd() }
                    }
                }
            }
        ) { pad ->
            Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(400)) },
                    label = "screen_transition"
                ) { playing ->
                    if (playing) {
                        PlayingScreen(
                            liveFreq = liveFreq.toInt(), phase = phase, wave = wave, playMode = playMode, isPaused = isPaused, elapsed = elapsed, total = timerOpt,
                            volumeRatio = vol / maxVol, telemetry = telemetry,
                            textPrimary = textPrimary, textSecondary = textSecondary, cyberCyan = cyberCyan, neonPurple = neonPurple, glassWhite = glassWhite, glassBorder = glassBorder,
                            onToggle = {
                                isPaused = !isPaused
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                try {
                                    if (isPaused) engine.pause() else engine.resume()
                                } catch (e: Exception) {
                                    Log.e("SpeakerCleaner", "Failed to toggle pause/resume", e)
                                }
                            },
                            onStop = {
                                isPlaying = false
                                isPaused = false
                                elapsed = 0

                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                try {
                                    engine.stop()
                                } catch (e: Exception) {
                                    Log.e("SpeakerCleaner", "Failed to stop engine", e)
                                }

                                (context as? Activity)?.let { activity ->
                                    InterstitialAdManager.show(activity)
                                }
                            }
                        )
                    } else {
                        IdleScreen(
                            preset = preset, freq = freq, phase = phase, isManual = isManual, wave = wave, playMode = playMode, timer = timerOpt, vol = vol, maxVol = maxVol, showMenu = showPresetMenu,
                            textPrimary = textPrimary, textSecondary = textSecondary, cyberCyan = cyberCyan, neonPurple = neonPurple, glassWhite = glassWhite, glassBorder = glassBorder, deepBlue = deepBlue,
                            onPresetMenu = { showPresetMenu = it },
                            onPreset = {
                                preset = it; isManual = false; freq = it.hz.toFloat(); liveFreq = freq
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onFreq = { freq = it; isManual = true; liveFreq = it },
                            onPhase = { phase = it },
                            onWaveClick = { showWaveSheet = true },
                            onModeClick = { showModeSheet = true },
                            onTimer = { timerOpt = it; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                            onVol = {
                                vol = it;
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, it.toInt(), 0)
                            },
                            onStart = {
                                isPlaying = true; isPaused = false; elapsed = 0
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                try {
                                    engine.setVolume(vol / maxVol)
                                    engine.setFrequency(freq.toInt())
                                    engine.setPhase(phase)
                                    engine.playMode(freq.toInt(), wave, playMode)
                                } catch (e: Exception) {
                                    Log.e("SpeakerCleaner", "Failed to start playback", e)
                                    isPlaying = false
                                }
                            }
                        )
                    }
                }
            }

            if (showWaveSheet) WaveSheet(current = wave, textPrimary = textPrimary, textSecondary = textSecondary, deepBlue = deepBlue, glassWhite = glassWhite, cyberCyan = cyberCyan, onSelect = { wave = it; showWaveSheet = false }, onDismiss = { showWaveSheet = false })
            if (showModeSheet) ModeSheet(current = playMode, textPrimary = textPrimary, textSecondary = textSecondary, deepBlue = deepBlue, glassWhite = glassWhite, cyberCyan = cyberCyan, onSelect = { playMode = it; showModeSheet = false }, onDismiss = { showModeSheet = false })
        }
    }
}

@Composable
private fun IdleScreen(
    preset: Preset, freq: Float, phase: Float, isManual: Boolean, wave: WaveType, playMode: PlayMode, timer: Int, vol: Float, maxVol: Float, showMenu: Boolean,
    textPrimary: Color, textSecondary: Color, cyberCyan: Color, neonPurple: Color, glassWhite: Color, glassBorder: Color, deepBlue: Color,
    onPresetMenu: (Boolean) -> Unit, onPreset: (Preset) -> Unit, onFreq: (Float) -> Unit, onPhase: (Float) -> Unit, onWaveClick: () -> Unit, onModeClick: () -> Unit, onTimer: (Int) -> Unit, onVol: (Float) -> Unit, onStart: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroDropletSection(cyberCyan, neonPurple, textSecondary)
        Spacer(modifier = Modifier.height(24.dp))

        GlassCard(modifier = Modifier.fillMaxWidth(), radius = 12.dp, glassWhite = glassWhite, glassBorder = glassBorder) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("RECOMMENDED USAGE", color = cyberCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(12.dp))
                InstructionRow("1.", "Set device volume to maximum.", textPrimary, textSecondary)
                InstructionRow("2.", "Keep the speaker facing downward.", textPrimary, textSecondary)
                InstructionRow("3.", "Use the 165Hz tone for 2-3 minutes.", textPrimary, textSecondary)
            }
        }
        Spacer(modifier = Modifier.height(24.dp))

        RollingFrequencyCounter(frequency = freq.toInt(), cyberCyan = cyberCyan, textPrimary = textPrimary)
        Spacer(modifier = Modifier.height(8.dp))
        FrequencyRotaryDial(freq = freq, onFreqChange = onFreq, range = 20f..500f, cyberCyan = cyberCyan, neonPurple = neonPurple, glassBorder = glassBorder)
        Spacer(modifier = Modifier.height(32.dp))

        GlassCard(modifier = Modifier.fillMaxWidth(), radius = 16.dp, glassWhite = glassWhite, glassBorder = glassBorder) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Cleaning Preset", color = textSecondary, fontSize = 12.sp)
                    Text(if (isManual) "Custom Calibration" else preset.label, color = textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Box {
                    Button(
                        onClick = { onPresetMenu(true) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = cyberCyan.copy(alpha = 0.2f)),
                        border = BorderStroke(1.dp, cyberCyan.copy(alpha = 0.4f))
                    ) { Text("Presets", color = cyberCyan, fontWeight = FontWeight.Bold) }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { onPresetMenu(false) }, modifier = Modifier.background(deepBlue)) {
                        Preset.entries.forEach { p ->
                            DropdownMenuItem(text = { Text(p.label, color = textPrimary) }, onClick = { onPreset(p); onPresetMenu(false) })
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassCard(modifier = Modifier.weight(1f).clickable(role = Role.Button) { onWaveClick() }, radius = 12.dp, glassWhite = glassWhite, glassBorder = glassBorder) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Waveform", color = textSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(waveName(wave), color = textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.weight(1f))
                        MiniWavePreview(wave = wave, modifier = Modifier.size(36.dp, 16.dp), cyberCyan = cyberCyan)
                    }
                }
            }
            GlassCard(modifier = Modifier.weight(1f).clickable(role = Role.Button) { onModeClick() }, radius = 12.dp, glassWhite = glassWhite, glassBorder = glassBorder) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Cleaning Mode", color = textSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(modeName(playMode), color = cyberCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))

        GlassCard(modifier = Modifier.fillMaxWidth(), radius = 24.dp, glassWhite = glassWhite, glassBorder = glassBorder) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text("Phase Alignment: ${phase.toInt()}°", color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Slider(value = phase, onValueChange = onPhase, valueRange = 0f..360f, colors = SliderDefaults.colors(activeTrackColor = cyberCyan, inactiveTrackColor = glassWhite, thumbColor = textPrimary))
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        GlassCard(modifier = Modifier.fillMaxWidth(), radius = 12.dp, glassWhite = glassWhite, glassBorder = glassBorder) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Auto Shutdown Timer", color = textSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf(30 to "30s", 60 to "1m", 120 to "2m", 180 to "3m", 300 to "5m").forEach { (t, label) ->
                        val selected = timer == t
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) cyberCyan else glassWhite)
                                .clickable(role = Role.Button) { onTimer(t) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) { Text(text = label, color = if (selected) Color.White else textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        GlassCard(modifier = Modifier.fillMaxWidth(), radius = 12.dp, glassWhite = glassWhite, glassBorder = glassBorder) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Speaker Volume", color = textPrimary, fontWeight = FontWeight.Medium)
                    Text("MAX RECOMMENDED", color = Color(0xFFFF3D00), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = vol,
                    onValueChange = onVol,
                    valueRange = 0f..maxVol,
                    colors = SliderDefaults.colors(activeTrackColor = cyberCyan, inactiveTrackColor = glassWhite, thumbColor = textPrimary)
                )
            }
        }
        Spacer(modifier = Modifier.height(32.dp))

        var isPressed by remember { mutableStateOf(false) }
        val btnScale by animateFloatAsState(targetValue = if (isPressed) 0.95f else 1f, animationSpec = tween(100), label = "btn_scale")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .scale(btnScale)
                .shadow(if (isPressed) 4.dp else 16.dp, RoundedCornerShape(32.dp), spotColor = cyberCyan)
                .clip(RoundedCornerShape(32.dp))
                .background(Brush.horizontalGradient(colors = listOf(cyberCyan, neonPurple)))
                .semantics {
                    contentDescription = "Start Cleaning"
                    role = Role.Button
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            tryAwaitRelease()
                            isPressed = false
                            onStart()
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("START CLEANING", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            }
        }
        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
private fun InstructionRow(step: String, instruction: String, textPrimary: Color, textSecondary: Color) {
    Row(modifier = Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.Top) {
        Text(text = step, color = textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.width(20.dp))
        Text(text = instruction, color = textSecondary, fontSize = 13.sp)
    }
}

@Composable
private fun PlayingScreen(
    liveFreq: Int, phase: Float, wave: WaveType, playMode: PlayMode, isPaused: Boolean, elapsed: Int, total: Int,
    volumeRatio: Float, telemetry: TelemetryData,
    textPrimary: Color, textSecondary: Color, cyberCyan: Color, neonPurple: Color, glassWhite: Color, glassBorder: Color,
    onToggle: () -> Unit, onStop: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "CLEANING SPEAKER", color = cyberCyan, fontWeight = FontWeight.Black, letterSpacing = 2.sp, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "${waveName(wave)} | ${modeName(playMode)}", color = textSecondary, fontSize = 14.sp)
        }

        InteractiveSpeakerDome(isPaused = isPaused, cyberCyan = cyberCyan)

        GlassCard(modifier = Modifier.fillMaxWidth().height(120.dp), radius = 16.dp, glassWhite = glassWhite, glassBorder = glassBorder) {
            LiveGlowOscilloscope(wave = wave, isPaused = isPaused, cyberCyan = cyberCyan, neonPurple = neonPurple, freq = liveFreq)
        }

        TelemetryDashboardGrid(frequency = liveFreq, volumeRatio = volumeRatio, energy = telemetry.energy, textPrimary = textPrimary, textSecondary = textSecondary, cyberCyan = cyberCyan, glassWhite = glassWhite, glassBorder = glassBorder)

        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            val progress = (elapsed.toFloat() / total).coerceIn(0f, 1f)
            val animatedProgress by animateFloatAsState(targetValue = progress, animationSpec = tween(1000, easing = LinearEasing), label = "prog")
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = cyberCyan, trackColor = glassWhite
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = String.format("%02d:%02d / %02d:%02d", elapsed / 60, elapsed % 60, total / 60, total % 60), color = textPrimary, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            var isTermPressed by remember { mutableStateOf(false) }
            val termScale by animateFloatAsState(targetValue = if (isTermPressed) 0.95f else 1f, label = "term_scale")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .scale(termScale)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color(0x22FF3D00))
                    .border(2.dp, Color(0xFFFF3D00).copy(alpha = 0.5f), RoundedCornerShape(32.dp))
                    .semantics {
                        contentDescription = "Stop Cleaning"
                        role = Role.Button
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isTermPressed = true; tryAwaitRelease(); isTermPressed = false; onStop()
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) { Text("STOP", color = Color(0xFFFF3D00), fontWeight = FontWeight.Black, letterSpacing = 1.sp) }

            var isPausePressed by remember { mutableStateOf(false) }
            val pauseScale by animateFloatAsState(targetValue = if (isPausePressed) 0.95f else 1f, label = "pause_scale")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .scale(pauseScale)
                    .clip(RoundedCornerShape(32.dp))
                    .background(cyberCyan)
                    .semantics {
                        contentDescription = if (isPaused) "Resume Cleaning" else "Pause Cleaning"
                        role = Role.Button
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isPausePressed = true; tryAwaitRelease(); isPausePressed = false; onToggle()
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) { Text(text = if (isPaused) "RESUME" else "PAUSE", color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 1.sp) }
        }
    }
}

@Composable
private fun PremiumBackgroundEffect(spaceNavy: Color, deepBlue: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "bg_transition")
    val gradientShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(12000, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
        label = "bg_shift"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val shiftX = width * 0.3f * gradientShift

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(deepBlue, spaceNavy),
                center = Offset(width * 0.2f + shiftX, height * 0.3f),
                radius = max(width, height)
            )
        )
    }
}

@Composable
private fun HeroDropletSection(cyberCyan: Color, neonPurple: Color, textSecondary: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "droplet")
    val floatOffset by infiniteTransition.animateFloat(initialValue = -8f, targetValue = 8f, animationSpec = infiniteRepeatable(animation = tween(2500, easing = SineIntensityEasing), repeatMode = RepeatMode.Reverse), label = "float")
    val isDark = isSystemInDarkTheme()
    val highlightColor = if (isDark) Color.White else Color.Black

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(100.dp).padding(8.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { translationY = floatOffset }) {
                val w = size.width
                val h = size.height
                val path = Path().apply {
                    moveTo(w / 2f, h * 0.15f)
                    cubicTo(w * 0.2f, h * 0.55f, w * 0.1f, h * 0.85f, w / 2f, h * 0.9f)
                    cubicTo(w * 0.9f, h * 0.85f, w * 0.8f, h * 0.55f, w / 2f, h * 0.15f)
                }
                drawPath(path = path, brush = Brush.verticalGradient(colors = listOf(cyberCyan, neonPurple), startY = h * 0.15f, endY = h * 0.9f))
                drawPath(path = Path().apply {
                    moveTo(w * 0.45f, h * 0.35f)
                    cubicTo(w * 0.35f, h * 0.5f, w * 0.3f, h * 0.65f, w * 0.32f, h * 0.75f)
                }, color = highlightColor.copy(alpha = 0.5f), style = Stroke(width = 4f, cap = StrokeCap.Round))
                drawCircle(color = highlightColor.copy(alpha = 0.7f), radius = 4f, center = Offset(w * 0.42f, h * 0.32f))
            }
            Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.5f / (1f + (floatOffset + 8f) / 30f) }) {
                val scaleFactor = 1f - (floatOffset + 8f) / 60f
                drawOval(color = cyberCyan.copy(alpha = 0.3f), topLeft = Offset(size.width * 0.35f, size.height * 0.92f), size = Size(size.width * 0.3f * scaleFactor, size.height * 0.05f))
            }
        }
        Text("SPEAKER CLEANING TONE", color = cyberCyan.copy(alpha = 0.9f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text("Ready to Clean Speaker", color = textSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun FrequencyRotaryDial(freq: Float, onFreqChange: (Float) -> Unit, range: ClosedFloatingPointRange<Float>, cyberCyan: Color, neonPurple: Color, glassBorder: Color) {
    val minAngle = -135f
    val maxAngle = 135f
    val currentAngle = minAngle + ((freq - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f) * (maxAngle - minAngle)
    val isDark = isSystemInDarkTheme()
    var dialRadius by remember { mutableFloatStateOf(0f) }
    var centerOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .size(200.dp)
            .semantics {
                contentDescription = "Frequency Rotary Dial"
            }
            .onSizeChanged {
                centerOffset = Offset(it.width / 2f, it.height / 2f)
                dialRadius = min(it.width, it.height) / 2.3f
            }
            .pointerInput(Unit) {
                var dragging = false

                detectDragGestures(
                    onDragStart = { offset ->
                        val dx = offset.x - centerOffset.x
                        val dy = offset.y - centerOffset.y
                        val distance = hypot(dx, dy)

                        dragging = distance in (dialRadius * 0.55f)..(dialRadius * 1.05f)
                    },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false }
                ) { change, _ ->
                    if (!dragging) return@detectDragGestures
                    change.consume()

                    val dx = change.position.x - centerOffset.x
                    val dy = change.position.y - centerOffset.y

                    var angle = Math.toDegrees(
                        atan2(dy.toDouble(), dx.toDouble())
                    ).toFloat() + 90f

                    if (angle > 180f) angle -= 360f
                    if (angle < -180f) angle += 360f

                    angle = angle.coerceIn(minAngle, maxAngle)

                    onFreqChange(
                        range.start +
                                ((angle - minAngle) / (maxAngle - minAngle)) *
                                (range.endInclusive - range.start)
                    )
                }
            }
            .drawWithCache {
                val radius = size.minDimension / 2.3f
                val center = Offset(size.width / 2, size.height / 2)
                val dialBaseColors = if (isDark) listOf(Color(0xFF2C3240), Color(0xFF10141D)) else listOf(Color(0xFFE0E5EC), Color(0xFFB8C2D1))
                val innerCapColors = if (isDark) listOf(Color(0xFF131A2D), Color(0xFF04060C)) else listOf(Color(0xFFF0F4F8), Color(0xFFD9E2EC))

                onDrawBehind {
                    drawCircle(brush = Brush.radialGradient(colors = dialBaseColors, center = center, radius = radius), radius = radius, center = center)
                    drawCircle(color = glassBorder, radius = radius, center = center, style = Stroke(width = 3f))

                    drawArc(
                        color = if (isDark) Color(0xFF1A1A1A) else Color(0xFFE0E0E0),
                        startAngle = minAngle - 90f, sweepAngle = maxAngle - minAngle,
                        useCenter = false,
                        topLeft = Offset(center.x - radius + 15f, center.y - radius + 15f),
                        size = Size((radius - 15f) * 2, (radius - 15f) * 2),
                        style = Stroke(width = 8f, cap = StrokeCap.Round)
                    )

                    rotate(degrees = minAngle - 90f, pivot = center) {
                        if (currentAngle > minAngle) {
                            drawArc(
                                brush = Brush.sweepGradient(colors = listOf(cyberCyan, neonPurple, cyberCyan), center = center),
                                startAngle = 0f, sweepAngle = currentAngle - minAngle,
                                useCenter = false,
                                topLeft = Offset(center.x - radius + 15f, center.y - radius + 15f),
                                size = Size((radius - 15f) * 2, (radius - 15f) * 2),
                                style = Stroke(width = 8f, cap = StrokeCap.Round)
                            )
                        }
                    }

                    rotate(degrees = currentAngle, pivot = center) {
                        drawStrokeLine(color = cyberCyan, start = Offset(center.x, center.y - radius + 18f), end = Offset(center.x, center.y - 10f), strokeWidth = 6f)
                        drawCircle(color = cyberCyan, radius = 4f, center = Offset(center.x, center.y - radius + 14f))
                    }

                    drawCircle(brush = Brush.linearGradient(colors = innerCapColors, start = Offset(0f, 0f), end = Offset(size.width, size.height)), radius = radius * 0.6f, center = center)
                    drawArc(color = Color.White.copy(alpha = 0.25f), startAngle = -120f, sweepAngle = 100f, useCenter = false, topLeft = Offset(center.x - radius * 0.55f, center.y - radius * 0.55f), size = Size(radius * 1.1f, radius * 1.1f), style = Stroke(width = 2f))
                }
            },
        contentAlignment = Alignment.Center
    ) {}
}

@Composable
private fun RollingFrequencyCounter(frequency: Int, cyberCyan: Color, textPrimary: Color) {
    val animatedFreq by animateIntAsState(targetValue = frequency, animationSpec = tween(150), label = "freq_anim")

    Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = animatedFreq.toString(),
            fontSize = 48.sp,
            fontWeight = FontWeight.Black,
            color = cyberCyan,
            letterSpacing = 1.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = "Hz", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = textPrimary, modifier = Modifier.alignByBaseline())
    }
}

@Composable
private fun MiniWavePreview(wave: WaveType, modifier: Modifier, cyberCyan: Color) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(0f, size.height / 2f)
            for (x in 0..size.width.toInt()) {
                val normalX = x.toFloat() / size.width
                val y = when (wave) {
                    WaveType.SINE -> sin(normalX * 2 * Math.PI.toFloat())
                    WaveType.COSINE -> cos(normalX * 2 * Math.PI.toFloat())
                    WaveType.SIN_COS -> (sin(normalX * 2 * Math.PI.toFloat()) + cos(normalX * 4 * Math.PI.toFloat())) * 0.5f
                }
                lineTo(x.toFloat(), size.height / 2f + (y * (size.height * 0.4f)))
            }
        }
        drawPath(path = path, color = cyberCyan, style = Stroke(width = 3f, cap = StrokeCap.Round))
    }
}

@Composable
private fun InteractiveSpeakerDome(isPaused: Boolean, cyberCyan: Color) {
    val p by rememberInfiniteTransition("speaker_anim").animateFloat(
        initialValue = 0f, targetValue = if (isPaused) 0f else 1f,
        animationSpec = infiniteRepeatable(tween(if (isPaused) 1000 else 300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "v"
    )
    val dk = isSystemInDarkTheme()
    Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(cyberCyan.copy(alpha = 0.15f * p), Color.Transparent),
                    center = c,
                    radius = size.minDimension * 0.45f
                ),
                radius = size.minDimension * 0.45f,
                center = c
            )
        }
        Canvas(modifier = Modifier.size(160.dp)) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.minDimension / 2f
            drawCircle(Brush.linearGradient(if (dk) listOf(Color(0xFF323B4A), Color(0xFF14171E)) else listOf(Color(0xFFB0B7C1), Color(0xFF7E889A)), Offset.Zero, Offset(size.width, size.height)), r, c)
            drawCircle(if (dk) Color(0xFF0D0F12) else Color(0xFF323A48), r - 8f, c, style = Stroke(16f))
            withTransform({ scale(1f, 1f + (p * 0.08f), c) }) {
                drawCircle(Brush.radialGradient(if (dk) listOf(Color(0xFF1C222D), Color(0xFF080B10)) else listOf(Color(0xFFD5D9E0), Color(0xFFAAB3C3)), c, r - 16f), r - 16f, c)
                drawCircle(Brush.radialGradient(if (dk) listOf(cyberCyan.copy(alpha = 0.8f + (p * 0.2f)), Color(0xFF101622)) else listOf(cyberCyan, Color(0xFF72A1EF)), c + Offset(-4f, -4f), r * 0.35f), r * 0.35f, c)
                drawArc(Color.White.copy(0.4f), -120f, 80f, false, Offset(c.x - r * 0.2f, c.y - r * 0.2f), Size(r * 0.4f, r * 0.4f), style = Stroke(2f))
            }
        }
    }
}

@Composable
private fun LiveGlowOscilloscope(wave: WaveType, isPaused: Boolean, cyberCyan: Color, neonPurple: Color, freq: Int) {
    val phaseOffset by rememberInfiniteTransition(label = "oscilloscope").animateFloat(
        initialValue = 0f, targetValue = if (isPaused) 0f else (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(animation = tween(1200, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "offset"
    )
    val isDark = isSystemInDarkTheme()

    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("FREQUENCY ANALYSIS", color = cyberCyan.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopStart))
        Text("${freq}Hz", color = cyberCyan.copy(alpha = 0.7f), fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.align(Alignment.TopEnd))

        Canvas(modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {
            val gridColor = cyberCyan.copy(alpha = 0.1f)
            val hSteps = 6
            val vSteps = 4
            for (i in 1 until hSteps) {
                val x = (size.width / hSteps) * i
                drawLine(gridColor, start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = 1f)
            }
            for (i in 1 until vSteps) {
                val y = (size.height / vSteps) * i
                drawLine(gridColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1f)
            }

            val path = Path().apply {
                moveTo(0f, size.height / 2f)
                val density = 100
                for (x in 0..density) {
                    val realX = (x.toFloat() / density) * size.width
                    val progress = x.toFloat() / density
                    val formula = when (wave) {
                        WaveType.SINE -> sin(progress * 3f * 2 * Math.PI + phaseOffset).toFloat()
                        WaveType.COSINE -> cos(progress * 3f * 2 * Math.PI + phaseOffset).toFloat()
                        WaveType.SIN_COS -> ((sin(progress * 3f * 2 * Math.PI + phaseOffset) + cos(progress * 3f * 4 * Math.PI + phaseOffset)) * 0.5f).toFloat()
                    }
                    lineTo(realX, size.height / 2f + (formula * (size.height * 0.35f)))
                }
            }

            drawPath(path = path, color = neonPurple.copy(alpha = 0.3f), style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path = path, color = cyberCyan.copy(alpha = 0.6f), style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path = path, color = if(isDark) Color.White else cyberCyan, style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun TelemetryDashboardGrid(frequency: Int, volumeRatio: Float, energy: Float, textPrimary: Color, textSecondary: Color, cyberCyan: Color, glassWhite: Color, glassBorder: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TelemetryBlock(
            title = "VOLUME",
            stat = "${(volumeRatio * 100).toInt()}%",
            progress = volumeRatio,
            modifier = Modifier.weight(1f),
            textPrimary = textPrimary, textSecondary = textSecondary, cyberCyan = cyberCyan, glassWhite = glassWhite, glassBorder = glassBorder
        )
        TelemetryBlock(
            title = "ENERGY",
            stat = String.format("%.2f J", energy),
            progress = (energy / 2f).coerceIn(0f, 1f),
            modifier = Modifier.weight(1f),
            textPrimary = textPrimary, textSecondary = textSecondary, cyberCyan = cyberCyan, glassWhite = glassWhite, glassBorder = glassBorder
        )
        TelemetryBlock(
            title = "SPECTRUM",
            stat = "$frequency Hz",
            progress = (frequency - 20f) / 480f,
            modifier = Modifier.weight(1f),
            textPrimary = textPrimary, textSecondary = textSecondary, cyberCyan = cyberCyan, glassWhite = glassWhite, glassBorder = glassBorder
        )
    }
}

@Composable
private fun TelemetryBlock(title: String, stat: String, progress: Float, modifier: Modifier = Modifier, textPrimary: Color, textSecondary: Color, cyberCyan: Color, glassWhite: Color, glassBorder: Color) {
    GlassCard(modifier = modifier, radius = 12.dp, glassWhite = glassWhite, glassBorder = glassBorder) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = title, color = textSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
            Text(text = stat, color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black)
            Box(modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(glassWhite)) {
                Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(cyberCyan))
            }
        }
    }
}

@Composable
private fun GlassCard(modifier: Modifier = Modifier, radius: androidx.compose.ui.unit.Dp = 16.dp, glassWhite: Color, glassBorder: Color, content: @Composable () -> Unit) {
    Box(modifier = modifier.clip(RoundedCornerShape(radius)).background(glassWhite).border(1.dp, glassBorder, RoundedCornerShape(radius))) { content() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WaveSheet(current: WaveType, textPrimary: Color, textSecondary: Color, deepBlue: Color, glassWhite: Color, cyberCyan: Color, onSelect: (WaveType) -> Unit, onDismiss: () -> Unit) = ModalBottomSheet(onDismissRequest = onDismiss, containerColor = deepBlue) {
    Column(modifier = Modifier.padding(16.dp).padding(bottom = 32.dp)) {
        Text("Select Waveform", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = textPrimary)
        Spacer(modifier = Modifier.height(16.dp))
        WaveType.entries.forEach { w ->
            Surface(modifier = Modifier.fillMaxWidth().clickable { onSelect(w) }, color = if (current == w) glassWhite else Color.Transparent, shape = RoundedCornerShape(12.dp)) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = (current == w), onClick = null, colors = RadioButtonDefaults.colors(selectedColor = cyberCyan))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(waveName(w), fontWeight = FontWeight.Bold, color = textPrimary)
                        Text(when (w) { WaveType.SINE -> "Standard pure acoustic tone." ; WaveType.COSINE -> "Phase aligned offset output." ; WaveType.SIN_COS -> "High-density molecular mixing." }, style = MaterialTheme.typography.bodySmall, color = textSecondary)
                    }
                    MiniWavePreview(wave = w, modifier = Modifier.size(60.dp, 30.dp), cyberCyan = cyberCyan)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeSheet(current: PlayMode, textPrimary: Color, textSecondary: Color, deepBlue: Color, glassWhite: Color, cyberCyan: Color, onSelect: (PlayMode) -> Unit, onDismiss: () -> Unit) = ModalBottomSheet(onDismissRequest = onDismiss, containerColor = deepBlue) {
    Column(modifier = Modifier.padding(16.dp).padding(bottom = 32.dp).verticalScroll(rememberScrollState())) {
        Text("Select Cleaning Mode", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = textPrimary)
        Spacer(modifier = Modifier.height(16.dp))
        val curatedModes = listOf(PlayMode.FIXED, PlayMode.SWEEP_EXP_UP, PlayMode.SWEEP_EXP_DOWN, PlayMode.SWEEP_CYCLE, PlayMode.PULSE)
        curatedModes.forEach { m ->
            Surface(modifier = Modifier.fillMaxWidth().clickable { onSelect(m) }, color = if (current == m) glassWhite else Color.Transparent, shape = RoundedCornerShape(12.dp)) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = (current == m), onClick = null, colors = RadioButtonDefaults.colors(selectedColor = cyberCyan))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(modeName(m), fontWeight = FontWeight.Bold, color = textPrimary)
                        Text(when (m) { PlayMode.FIXED -> "Constant selected frequency." ; PlayMode.SWEEP_EXP_UP -> "Log sweep from 100Hz up to 300Hz." ; PlayMode.SWEEP_EXP_DOWN -> "Log sweep down from 300Hz to 100Hz." ; PlayMode.SWEEP_CYCLE -> "Oscillates between 100Hz and 300Hz." ; PlayMode.PULSE -> "Intermittent acoustic pressure bursts." ; else -> "" }, style = MaterialTheme.typography.bodySmall, color = textSecondary)
                    }
                }
            }
        }
    }
}

private fun waveName(w: WaveType) = when (w) { WaveType.SINE -> "Sine" ; WaveType.COSINE -> "Cosine" ; WaveType.SIN_COS -> "Mixed" }
private fun modeName(m: PlayMode) = when (m) { PlayMode.FIXED -> "Fixed Tone" ; PlayMode.SWEEP_EXP_UP -> "Sweep Up" ; PlayMode.SWEEP_EXP_DOWN -> "Sweep Down" ; PlayMode.SWEEP_CYCLE -> "Sweep Cycle" ; PlayMode.PULSE -> "Pulse" ; else -> m.name }

private fun DrawScope.drawStrokeLine(color: Color, start: Offset, end: Offset, strokeWidth: Float) {
    drawLine(color = color, start = start, end = end, strokeWidth = strokeWidth, cap = StrokeCap.Round)
}

private val SineIntensityEasing = Easing { fraction -> sin(fraction * Math.PI / 2f).toFloat() }