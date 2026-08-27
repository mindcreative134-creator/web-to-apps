package com.webtoapp.core.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import com.google.android.gms.ads.*
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.webtoapp.data.model.webapp.config.AdConfig

/**
 * Ad manager for Google AdMob integration.
 */
class AdManager(private val context: Context) {

    private var isInitialized = false
    private var adConfig: AdConfig? = null
    
    private var interstitialAd: InterstitialAd? = null
    private var appOpenAd: AppOpenAd? = null
    private var isAppOpenAdLoading = false

    /**
     * Update ad configuration
     */
    fun updateConfig(config: AdConfig) {
        val configChanged = adConfig != config
        adConfig = config
        if (configChanged && isInitialized) {
            Log.d(TAG, "AdConfig updated, re-initializing if necessary...")
            if (config.interstitialEnabled) {
                loadInterstitialAd({}, {})
            }
        }
    }

    /**
     * Initialize MobileAds SDK
     */
    fun initialize(context: Context) {
        if (isInitialized) return
        
        Log.d(TAG, "Initializing MobileAds SDK...")
        MobileAds.initialize(context) { status ->
            val adapterStatus = status.adapterStatusMap
            Log.d(TAG, "AdMob initialized. Adapter status: $adapterStatus")
            
            adConfig?.let { config ->
                if (config.interstitialEnabled) {
                    loadInterstitialAd({}, {})
                }
            }
        }

        isInitialized = true
    }

    /**
     * Initialize ad SDKs with config
     */
    fun initialize(config: AdConfig) {
        updateConfig(config)
        initialize(context)
    }

    /**
     * Show banner ad
     */
    fun showBannerAd(container: ViewGroup) {
        val config = adConfig ?: run {
            Log.e(TAG, "Cannot show banner: AdConfig is null")
            return
        }
        
        if (!config.bannerEnabled) {
            Log.d(TAG, "Banner ads are disabled in config")
            return
        }
        
        if (config.bannerId.isBlank()) {
            Log.e(TAG, "Cannot show banner: Banner Ad Unit ID is blank")
            return
        }

        try {
            Log.d(TAG, "Creating AdView for Banner ID: ${config.bannerId}")
            val adView = AdView(container.context)
            adView.adUnitId = config.bannerId
            adView.setAdSize(AdSize.BANNER)
            
            adView.adListener = object : AdListener() {
                override fun onAdLoaded() {
                    Log.i(TAG, "Banner ad loaded successfully")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    val errorMessage = getErrorMessage(error.code)
                    Log.e(TAG, "Banner ad failed to load: Code ${error.code} ($errorMessage). Message: ${error.message}")
                    Log.e(TAG, "Domain: ${error.domain}, Cause: ${error.cause}")
                }

                override fun onAdOpened() {
                    Log.d(TAG, "Banner ad opened")
                }

                override fun onAdClicked() {
                    Log.d(TAG, "Banner ad clicked")
                }

                override fun onAdClosed() {
                    Log.d(TAG, "Banner ad closed")
                }
            }

            container.removeAllViews()
            container.addView(adView)
            
            val adRequest = AdRequest.Builder().build()
            adView.loadAd(adRequest)
            Log.d(TAG, "Banner ad request sent")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error showing banner ad", e)
        }
    }

    /**
     * Load interstitial ad
     */
    fun loadInterstitialAd(onLoaded: () -> Unit, onError: () -> Unit) {
        val config = adConfig ?: run {
            Log.e(TAG, "Cannot load interstitial: AdConfig is null")
            onError()
            return
        }
        
        if (!config.interstitialEnabled || config.interstitialId.isBlank()) {
            Log.d(TAG, "Interstitial ads disabled or ID blank")
            onError()
            return
        }

        Log.d(TAG, "Loading Interstitial ad for ID: ${config.interstitialId}")
        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(context, config.interstitialId, adRequest, object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                Log.i(TAG, "Interstitial ad loaded successfully")
                interstitialAd = ad
                onLoaded()
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                val errorMessage = getErrorMessage(error.code)
                Log.e(TAG, "Interstitial ad failed to load: Code ${error.code} ($errorMessage). Message: ${error.message}")
                interstitialAd = null
                onError()
            }
        })
    }

    /**
     * Show interstitial ad
     */
    fun showInterstitialAd(activity: Activity, onFinished: () -> Unit = {}) {
        val ad = interstitialAd
        if (ad != null) {
            Log.d(TAG, "Showing Interstitial ad")
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "Interstitial ad dismissed")
                    interstitialAd = null
                    onFinished()
                    // Pre-load next
                    loadInterstitialAd({}, {})
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    Log.e(TAG, "Interstitial ad failed to show: ${error.message}")
                    interstitialAd = null
                    onFinished()
                }

                override fun onAdShowedFullScreenContent() {
                    Log.d(TAG, "Interstitial ad showed full screen content")
                }
            }
            ad.show(activity)
        } else {
            Log.w(TAG, "Interstitial ad not ready, loading and proceeding")
            onFinished()
            loadInterstitialAd({}, {})
        }
    }

    private fun getErrorMessage(code: Int): String {
        return when (code) {
            AdRequest.ERROR_CODE_INTERNAL_ERROR -> "Internal Error"
            AdRequest.ERROR_CODE_INVALID_REQUEST -> "Invalid Request"
            AdRequest.ERROR_CODE_NETWORK_ERROR -> "Network Error"
            AdRequest.ERROR_CODE_NO_FILL -> "No Fill"
            else -> "Unknown Error"
        }
    }

    /**
     * Show splash ad (App Open Ad)
     */
    fun showSplashAd(
        activity: Activity,
        onFinished: () -> Unit = {}
    ) {
        val config = adConfig ?: run {
            onFinished()
            return
        }

        if (!config.splashEnabled || config.splashId.isBlank()) {
            onFinished()
            return
        }

        Log.d(TAG, "Loading App Open Ad (Splash): ${config.splashId}")
        
        val adRequest = AdRequest.Builder().build()
        AppOpenAd.load(context, config.splashId, adRequest,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            appOpenAd = null
                            onFinished()
                        }

                        override fun onAdFailedToShowFullScreenContent(error: AdError) {
                            appOpenAd = null
                            onFinished()
                        }
                    }
                    ad.show(activity)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.e(TAG, "Splash ad failed to load: ${error.message}")
                    onFinished()
                }
            })
            
        // Timeout handling based on config.splashDuration
        Handler(Looper.getMainLooper()).postDelayed({
            if (appOpenAd == null) {
                Log.d(TAG, "Splash ad timeout, continuing")
                onFinished()
            }
        }, (config.splashDuration * 1000).toLong())
    }

    /**
     * Show splash ad (App Open Ad) with full params
     */
    fun showSplashAd(
        activity: Activity,
        container: ViewGroup,
        onFinished: () -> Unit,
        onSkipped: () -> Unit
    ) {
        showSplashAd(activity, onFinished)
    }

    /**
     * Release resources
     */
    fun destroy() {
        Log.d(TAG, "AdManager destroyed")
        interstitialAd = null
        appOpenAd = null
        adConfig = null
        isInitialized = false
    }

    companion object {
        private const val TAG = "AdManager"
    }

    /**
     * Check if the requested ad type is ready
     */
    fun isAdReady(adType: AdType): Boolean {
        val config = adConfig ?: return false
        return when (adType) {
            AdType.BANNER -> config.bannerEnabled && config.bannerId.isNotBlank()
            AdType.INTERSTITIAL -> config.interstitialEnabled && config.interstitialId.isNotBlank() && interstitialAd != null
            AdType.SPLASH -> config.splashEnabled && config.splashId.isNotBlank()
        }
    }
}

/**
 * Ad types
 */
enum class AdType {
    BANNER,
    INTERSTITIAL,
    SPLASH
}

/**
 * Ad callback interface
 */
interface AdCallback {
    fun onAdLoaded()
    fun onAdFailed(error: String)
    fun onAdClicked()
    fun onAdClosed()
}

