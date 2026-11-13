
package com.waterejector.ui.ads

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.waterejector.R

// ===============================
// BANNER AD
// ===============================

@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = context.getString(
                    R.string.admob_banner_ad_unit_id
                )
                loadAd(AdRequest.Builder().build())
            }
        }
    )
}

// ===============================
// INTERSTITIAL AD MANAGER
// ===============================

object InterstitialAdManager {

    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false

    // Load Interstitial Ad
    fun load(context: Context) {
        if (interstitialAd != null || isLoading) return

        isLoading = true

        val adRequest = AdRequest.Builder().build()

        InterstitialAd.load(
            context.applicationContext,
            context.getString(R.string.admob_interstitial_ad_unit_id),
            adRequest,
            object : InterstitialAdLoadCallback() {

                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    isLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    isLoading = false
                }
            }
        )
    }

    // Show Interstitial Ad
    fun show(
        activity: Activity,
        onAdDismissed: () -> Unit = {}
    ) {
        val ad = interstitialAd

        if (ad == null) {
            load(activity)
            onAdDismissed()
            return
        }

        interstitialAd = null

        ad.fullScreenContentCallback =
            object : FullScreenContentCallback() {

                override fun onAdDismissedFullScreenContent() {
                    load(activity)
                    onAdDismissed()
                }

                override fun onAdFailedToShowFullScreenContent(
                    adError: com.google.android.gms.ads.AdError
                ) {
                    load(activity)
                    onAdDismissed()
                }
            }

        ad.show(activity)
    }
}
