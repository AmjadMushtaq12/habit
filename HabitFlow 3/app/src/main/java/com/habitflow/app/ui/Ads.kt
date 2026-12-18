package com.habitflow.app.ui

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/** Google's public TEST ad unit ids. Replace with your own AdMob ids before release. */
object Ads {
    const val BANNER = "ca-app-pub-3940256099942544/6300978111"
    const val INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
    private var interstitial: InterstitialAd? = null

    fun load(c: Context) {
        InterstitialAd.load(c, INTERSTITIAL, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
            override fun onAdFailedToLoad(e: LoadAdError) { interstitial = null }
        })
    }

    fun showInterstitial(a: Activity) {
        val ad = interstitial ?: return
        interstitial = null
        ad.show(a)
        load(a)
    }
}

/** Banner slot (free plan only). Slot ids match the design: HOME_BANNER, HABITS_BANNER, ... */
@Composable
fun AdBanner(premium: Boolean) {
    if (premium) return
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { ctx -> AdView(ctx).apply { setAdSize(AdSize.BANNER); adUnitId = Ads.BANNER; loadAd(AdRequest.Builder().build()) } },
            modifier = Modifier.height(50.dp)
        )
    }
}
