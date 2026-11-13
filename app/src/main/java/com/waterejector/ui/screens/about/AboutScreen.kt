package com.waterejector.ui.screens.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen() {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "About & Privacy",
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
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

            AboutCard("How It Works", Icons.Default.Build, MaterialTheme.colorScheme.secondary) {
                Text("Liquid trapped in the speaker grill muffles audio. This app uses specific low-frequency, high-intensity sound waves (like the 165Hz resonance) to create kinetic acoustic vibrations. These vibrations physically push trapped moisture and dust out of the audio chamber.", style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp)
            }

            AboutCard("Usage Disclaimer", Icons.Default.Warning, MaterialTheme.colorScheme.error) {
                Text("This tool is designed to expel superficial water from the speaker grill. It cannot repair internal hardware damage or short circuits caused by severe liquid submersion. If your device is deeply compromised, power it off immediately and seek authorized service.", style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp)
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

// --- EXTRACTED COMPOSABLES ---

@Composable
private fun AboutCard(title: String, icon: ImageVector, color: Color, content: @Composable ColumnScope.() -> Unit) {
    Card(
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
}

@Composable
private fun InfoItem(title: String, desc: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("• $title", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp))
    }
}