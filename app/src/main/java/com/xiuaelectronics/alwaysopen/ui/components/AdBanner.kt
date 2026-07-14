package com.xiuaelectronics.alwaysopen.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.xiuaelectronics.alwaysopen.util.AdConfig
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb

import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.LoadAdError

@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    if (AdConfig.IS_PRO_VERSION) return
    
    val bgColor = MaterialTheme.colorScheme.surface.toArgb()
    
    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = AdConfig.BANNER_ID
                adListener = object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        super.onAdFailedToLoad(error)
                        android.util.Log.e("AdBanner", "Error al cargar banner: ${error.message} (Código: ${error.code})")
                    }
                    override fun onAdLoaded() {
                        super.onAdLoaded()
                        android.util.Log.d("AdBanner", "Banner cargado con éxito ✅")
                    }
                }
                setBackgroundColor(bgColor)
                loadAd(AdRequest.Builder().build())
            }
        },
        update = { adView ->
            adView.setBackgroundColor(bgColor)
        }
    )
}

