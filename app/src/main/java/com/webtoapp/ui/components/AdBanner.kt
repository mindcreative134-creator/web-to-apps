package com.webtoapp.ui.components

import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.webtoapp.core.ads.AdManager
import org.koin.compose.koinInject

@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    val adManager: AdManager = koinInject()
    
    AndroidView(
        factory = { context ->
            FrameLayout(context).apply {
                adManager.showBannerAd(this)
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
    )
}
