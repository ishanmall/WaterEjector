package com.waterejector.ui.screens.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class AboutScreen {

    private data class FormulaData(
        val name: String,
        val code: String,
        val math: String,
        val purpose: String
    )

    private val formulas = listOf(
        FormulaData(
            "Frequency Clamping",
            "hz.coerceIn(20f, 500f)",
            "f = min(max(f, 20), 500)",
            "Limits frequencies to a safe acoustic range (20 Hz - 500 Hz) to prevent physical speaker damage."
        ),
        FormulaData(
            "Degree → Radian Conversion",
            "phaseShift = deg * (PI / 180.0)",
            "θ_rad = θ_deg * (π / 180.0)",
            "Translates standard degree-based inputs to radians for trigonometric waveform calculations."
        ),
        FormulaData(
            "Time Calculation",
            "t = samples.toDouble() / rate",
            "t = n / f_s",
            "Tracks continuous progress based on sample count 'n' and a standard sample rate 'f_s' of 44100 Hz."
        ),
        FormulaData(
            "Phase Increment",
            "angle += (2.0 * PI * f) / rate",
            "θ_new = θ_old + (2 * π * f) / f_s",
            "The Direct Digital Synthesis (DDS) equation used to continuously step the wave generator forward."
        ),
        FormulaData(
            "Phase Wrap",
            "angle %= (2.0 * PI)",
            "θ = θ mod 2π",
            "Keeps the escalating phase angle strictly between 0 and 2π to avoid float calculation overflows."
        ),
        FormulaData(
            "Sine Wave",
            "sin(r)",
            "y = sin(θ)",
            "Generates a pure sinusoidal wave to produce predictable, symmetrical diaphragm movement."
        ),
        FormulaData(
            "Cosine Wave",
            "cos(r)",
            "y = cos(θ)",
            "Generates a 90° phase-shifted wave to address distinct physical air gaps in the speaker grill."
        ),
        FormulaData(
            "Mixed Wave",
            "(sin(r) + cos(r)) / sqrt(2.0)",
            "y = (sin(θ) + cos(θ)) / √2",
            "Combines sine and cosine components while keeping the peak output normalized to 1.0."
        ),
        FormulaData(
            "Exponential Sweep Up",
            "100 * 3.0.pow((t % 1.5) / 1.5)",
            "f(t) = 100 * 3^(t / 1.5)",
            "Sweeps the pitch up from 100 Hz to 300 Hz to trigger resonant responses in smaller cavities."
        ),
        FormulaData(
            "Exponential Sweep Down",
            "300 * (1.0 / 3.0).pow((t % 1.5) / 1.5)",
            "f(t) = 300 * (1/3)^(t / 1.5)",
            "Sweeps pitch down from 300 Hz to 100 Hz to physically pump/draw moisture outward."
        ),
        FormulaData(
            "Sweep Cycle",
            "if (t % 3.0 < 1.5) sweepUp else sweepDown",
            "f(t) = Piecewise (Up 100→300, Down 300→100)",
            "Alternates frequency sweeps up and down continuously to shake off stubborn liquid barriers."
        ),
        FormulaData(
            "Pulse Mode",
            "if (t % 0.8 >= 0.5) 0.0 else 1.0",
            "A = 1 (t < 0.5) else 0 (t >= 0.5)",
            "Creates rapid ON/OFF acoustic shock bursts to physically disrupt surface tension."
        ),
        FormulaData(
            "AM Modulation",
            "1.0 + 0.5 * sin(10.0 * PI * t)",
            "A(t) = 1 + 0.5 * sin(10πt)",
            "Modulates overall amplitude with a rhythmic 5 Hz pulse to turn the speaker into a kinetic pump."
        ),
        FormulaData(
            "FM Modulation",
            "f += 10.0 * sin(4.0 * PI * t)",
            "f(t) = f_c + 10 * sin(4πt)",
            "Applies a 2 Hz vibrato to the frequency, preventing water droplets from clinging to static nodal points."
        ),
        FormulaData(
            "Damped Oscillation",
            "exp(-4.0 * (t % 1.0))",
            "A(t) = e^(-4t)",
            "Models a physics-inspired acoustic impact decay to snap moisture off speaker grills."
        ),
        FormulaData(
            "Chirp",
            "100.0 + 100.0 * (t % 2.0)",
            "f(t) = 100 + 100t",
            "A linear sweep from 100 Hz to 300 Hz over 2 seconds to progressively search for exact physical resonance."
        ),
        FormulaData(
            "Beat Frequency",
            "(sin(2π*165*t) + sin(2π*170*t)) / 2.0",
            "y = (sin(2π * 165t) + sin(2π * 170t)) / 2",
            "Uses acoustic interference patterns to produce a violent 5 Hz wobble that pushes out water."
        ),
        FormulaData(
            "Multi Tone",
            "(sin(150.0) + sin(165.0) + sin(180.0)) / 3.0",
            "y = (sin(150) + sin(165) + sin(180)) / 3",
            "Averages three distinct resonant frequencies to target and clear multiple speaker chamber zones simultaneously."
        ),
        FormulaData(
            "Fade In / Fade Out",
            "fade += fadeStep",
            "fade = fade ± Δfade",
            "Ramps volumes smoothly at start/stop triggers to shield delicate speaker coils from sudden power spikes."
        ),
        FormulaData(
            "Hann Window Envelope",
            "0.5 * (1.0 - cos(PI * fade))",
            "w = 0.5 * (1 - cos(π * x))",
            "Applies a bell-curve fade to eliminate sharp digital audio clicks and pops."
        ),
        FormulaData(
            "Final Amplitude",
            "waveAmp * ampMult * volume * window",
            "A = wave * modulation * volume * window",
            "Synthesizes multiple active factors to compute the absolute displacement coordinate for the audio driver."
        ),
        FormulaData(
            "PCM Conversion",
            "sample * 32767",
            "PCM = A * 32767",
            "Normalizes floating-point wave values [-1.0, 1.0] to standard 16-bit signed PCM integers."
        ),
        FormulaData(
            "RMS (Root Mean Square)",
            "sqrt(bufSq / buf.size)",
            "RMS = √( (1/N) * Σ(x_i^2) )",
            "Measures dynamic acoustic energy output over a tracking buffer window."
        ),
        FormulaData(
            "SPL (Sound Pressure Level)",
            "20.0 * log10(rms / 1e-5)",
            "SPL = 20 * log10(RMS / 10^-5)",
            "Calculates visual and statistical decibel levels relative to an absolute electronic reference pressure."
        ),
        FormulaData(
            "Exponential Moving Average (EMA)",
            "ema = (ema * 0.95) + (new * 0.05)",
            "EMA_n = 0.95 * EMA_n-1 + 0.05 * x_n",
            "Smooths calculated energy changes to drive responsive, jitter-free UI visualization meters."
        ),
        FormulaData(
            "Frequency Change Detection",
            "abs(uiFreq - lastFreq)",
            "|f_1 - f_2|",
            "Reduces UI rendering loads by ignoring minor frequency changes smaller than 1 Hz."
        ),
        FormulaData(
            "Absolute Value",
            "abs(x)",
            "|x|",
            "Used for checking distance limits and wave power bounds independently of directional phase."
        ),
        FormulaData(
            "Square Root",
            "sqrt(x)",
            "√x",
            "Core math used to analyze RMS energy levels and calculate mixed vector wave shapes."
        ),
        FormulaData(
            "Exponential Function",
            "exp(x)",
            "e^x",
            "Fires math decays modeling natural atmospheric dampening of audio waves."
        ),
        FormulaData(
            "Logarithm",
            "log10(x)",
            "log10(x)",
            "Translates linear wave outputs into dynamic decibels aligned with human auditory perception."
        ),
        FormulaData(
            "Modulo",
            "t % 1.5",
            "x mod y",
            "Cycles time variables in endless loops to maintain repeating sweeps and periodic waveforms."
        )
    )

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun Content() = Scaffold(
        topBar = { TopAppBar(title = { Text("About & Privacy", fontWeight = FontWeight.Bold) }) }
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(Icons.Default.Info, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Water Ejector & Speaker Cleaner", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Version 1.0.0 | 100% Offline", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            AboutCard("Privacy & Security", Icons.Default.Lock, MaterialTheme.colorScheme.error) {
                InfoItem("No Microphone Access", "We generate sound; we don't record it. This app never requests audio recording permissions.")
                InfoItem("100% Offline", "No internet connection is required. The audio engine runs entirely on your local hardware.")
                InfoItem("Zero Data Collection", "No analytics, no trackers, no crash logs. Your usage is strictly private.")
                InfoItem("No Login Required", "Full access to all features instantly, without accounts or credentials.")
            }

            AboutCard("App Features", Icons.Default.Star, MaterialTheme.colorScheme.primary) {
                InfoItem("Precision Audio Engine", "Generate frequencies from 20 Hz to 500 Hz manually or via targeted presets.")
                InfoItem("Dynamic Waveforms", "Switch between Sine (Standard), Cosine (Shifted), and Mixed (Combined) for varying acoustic pressure.")
                InfoItem("Advanced Play Modes", "Utilize Fixed tones, Sweeps (Up/Down/Cycle 100-300Hz), and Pulse modes for stubborn water droplets.")
                InfoItem("Smart Controls", "Integrated volume control, live frequency tracking, and auto-stop timers (30s to 5m).")
            }

            AboutCard("Acoustic & DSP Engine Formulas", Icons.Default.Build, MaterialTheme.colorScheme.tertiary) {
                Text(
                    text = "To eject trapped liquid, this app generates highly tailored sound patterns. These formulas construct exact sine/cosine vibrations, sweeps, and modulations to generate physical acoustic displacement. Here are the 31 DSP and physics equations powering the core audio synthesis engine:",
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 20.sp
                )

                Spacer(Modifier.height(12.dp))

                formulas.forEachIndexed { index, formula ->
                    FormulaItem(index = index + 1, formula = formula)
                }
            }

            AboutCard("How It Works", Icons.Default.Build, MaterialTheme.colorScheme.secondary) {
                Text("Liquid trapped in the speaker grill muffles audio. This app uses specific low-frequency, high-intensity sound waves (like the 165Hz resonance) to create kinetic acoustic vibrations. These vibrations physically push trapped moisture and dust out of the audio chamber.", style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp)
            }

            AboutCard("Usage Disclaimer", Icons.Default.Warning, MaterialTheme.colorScheme.error) {
                Text("This tool is designed to expel superficial water from the speaker grill. It cannot repair internal hardware damage or short circuits caused by severe liquid submersion. If your device is deeply compromised, power it off immediately and seek authorized service.", style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp)
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    @Composable
    private fun AboutCard(title: String, icon: ImageVector, color: Color, content: @Composable ColumnScope.() -> Unit) = Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = color
                )
                Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }

    @Composable
    private fun InfoItem(title: String, desc: String) = Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("• $title", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp))
    }

    @Composable
    private fun FormulaItem(index: Int, formula: FormulaData) = Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(MaterialTheme.colorScheme.primary, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = index.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            Text(
                text = formula.name,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Math: ${formula.math}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Code: ${formula.code}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = formula.purpose,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 28.dp)
        )

        HorizontalDivider(
            modifier = Modifier.padding(top = 8.dp),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    }
}