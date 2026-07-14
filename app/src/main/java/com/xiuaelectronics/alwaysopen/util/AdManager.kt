package com.xiuaelectronics.alwaysopen.util

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

object AdManager {
    private var mInterstitialAd: InterstitialAd? = null
    private const val TAG = "AdManager"
    
    // CONTADOR DE SEGURIDAD: Controla qué tan seguido sale el anuncio
    private var actionCounter = 0
    private const val SHOW_EVERY_N_ACTIONS = 4

    fun loadInterstitial(context: Context) {
        if (AdConfig.IS_PRO_VERSION) return
        
        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(context, AdConfig.INTERSTITIAL_ID, adRequest, object : InterstitialAdLoadCallback() {
            override fun onAdFailedToLoad(adError: LoadAdError) {
                Log.d(TAG, "Ad failed to load: ${adError.message}")
                mInterstitialAd = null
            }

            override fun onAdLoaded(interstitialAd: InterstitialAd) {
                Log.d(TAG, "Ad loaded successfully.")
                mInterstitialAd = interstitialAd
            }
        })
    }

    fun showInterstitial(activity: Activity, onAdClosed: () -> Unit) {
        if (AdConfig.IS_PRO_VERSION) {
            onAdClosed()
            return
        }

        // INCREMENTAMOS EL CONTADOR
        actionCounter++
        Log.d(TAG, "Action counter: $actionCounter / $SHOW_EVERY_N_ACTIONS")

        // SOLO MOSTRAR SI EL CONTADOR LLEGA AL LÍMITE
        if (actionCounter >= SHOW_EVERY_N_ACTIONS && mInterstitialAd != null) {
            mInterstitialAd?.fullScreenContentCallback = object : com.google.android.gms.ads.FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "Ad dismissed.")
                    mInterstitialAd = null
                    actionCounter = 0 // Reiniciamos el contador
                    loadInterstitial(activity) // Precargamos el siguiente
                    onAdClosed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: com.google.android.gms.ads.AdError) {
                    Log.e(TAG, "Ad failed to show: ${adError.message}")
                    mInterstitialAd = null
                    onAdClosed()
                }
            }
            mInterstitialAd?.show(activity)
        } else {
            Log.d(TAG, "Ad skipped by frequency cap or not ready.")
            // Si el anuncio no estaba listo pero tocaba mostrarlo, intentamos cargar uno para la próxima
            if (mInterstitialAd == null) loadInterstitial(activity)
            onAdClosed()
        }
    }
}

