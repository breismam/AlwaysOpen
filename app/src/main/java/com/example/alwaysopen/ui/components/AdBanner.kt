package com.example.alwaysopen.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.alwaysopen.util.AdConfig
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb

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
                setBackgroundColor(bgColor) // Forzar que el fondo del banner sea el del tema
                loadAd(AdRequest.Builder().build())
            }
        },
        update = { adView ->
            adView.setBackgroundColor(bgColor)
        }
    )
}
