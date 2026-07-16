package com.waterejector

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.google.android.gms.ads.MobileAds
import com.waterejector.ui.navigation.Navgraph
import com.waterejector.ui.theme.WaterEjectorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize the Google Mobile Ads SDK
        MobileAds.initialize(this) {}

        enableEdgeToEdge()
        setContent {
            WaterEjectorTheme {
                // Call the Setup() composable function from your Navgraph class
                Navgraph().Setup()
            }
        }
    }
}