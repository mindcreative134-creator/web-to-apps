package com.webtoapp.core.webview

import android.app.Activity
import com.webtoapp.core.logging.AppLogger
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.Toast
import com.webtoapp.core.ads.AdManager
import com.webtoapp.core.ads.AdType
import com.webtoapp.core.i18n.AppStringsProvider
import com.webtoapp.util.MediaSaver
import com.webtoapp.util.getUrlScheme
import com.webtoapp.util.isAllowedUrlScheme
import com.webtoapp.util.normalizeExternalIntentUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 
 * 
 * Extension Modules Android  JavaScript API
 *  WebView  window.NativeBridge 
 */
class NativeBridge(
    private val context: Context,
    private val scope: CoroutineScope,
    private val adManager: AdManager? = null,
    private val webViewProvider: () -> WebView? = { null }
) {
    companion object {
        const val JS_INTERFACE_NAME = "NativeBridge"
        
        /**
         *  API （ AI ）
         */
        fun getApiDocumentation(): String = """
## NativeBridge API 

Extension Modules `window.NativeBridge` ：

### 

#### showToast(message, duration?)
 Toast Notice
- `message`: string - Notice
- `duration`: string - ，"short"(Default)  "long"
```javascript
NativeBridge.showToast('Success');
NativeBridge.showToast('Please wait...', 'long');
```

#### vibrate(milliseconds?)

- `milliseconds`: number - ，Default 100ms
```javascript
NativeBridge.vibrate(); // 
NativeBridge.vibrate(500); //  500ms
```

#### vibratePattern(pattern, repeat?)

- `pattern`: string - ，， "100,200,100"
- `repeat`: number - ，-1 
```javascript
NativeBridge.vibratePattern('100,200,100,200'); // ---
```

### 

#### copyToClipboard(text)
Copy
- `text`: string - Copy
- Back: boolean - Success
```javascript
const success = NativeBridge.copyToClipboard('Copy');
if (success) NativeBridge.showToast('Copied');
```

#### getClipboardText()
（）
- Back: string - ，FailedBack
```javascript
const text = NativeBridge.getClipboardText();
```

### Share

#### share(title, text, url?)
Share
- `title`: string - Share
- `text`: string - Share
- `url`: string - ，ShareLink
```javascript
NativeBridge.share('Share', 'Share', 'https://example.com');
```

#### shareImage(imageUrl, title?)
Share
- `imageUrl`: string -  URL
- `title`: string - ，Share
```javascript
NativeBridge.shareImage('https://example.com/image.jpg', 'Share');
```

### 

#### openUrl(url)
Link
- `url`: string -  URL
```javascript
NativeBridge.openUrl('https://www.google.com');
```

#### openApp(packageName)
App
- `packageName`: string - AppPackage Name
- Back: boolean - Success
```javascript
NativeBridge.openApp('com.tencent.mm'); // 
```

### Save

#### saveImageToGallery(imageUrl, filename?)
Save
- `imageUrl`: string -  URL
- `filename`: string - ，
```javascript
NativeBridge.saveImageToGallery('https://example.com/image.jpg', 'my_image.jpg');
```

#### saveVideoToGallery(videoUrl, filename?)
Save
- `videoUrl`: string -  URL
- `filename`: string - ，
```javascript
NativeBridge.saveVideoToGallery('https://example.com/video.mp4', 'my_video.mp4');
```

### 

#### downloadVideo(url, filename)

- `url`: string -  URL
- `filename`: string - 
```javascript
NativeBridge.downloadVideo('https://example.com/video.mp4', 'my_video.mp4');
```

#### downloadWithHeaders(url, filename, headersJson)
Custom Headers （ Referer ）
- `url`: string -  URL
- `filename`: string - 
- `headersJson`: string - JSON  Headers
```javascript
NativeBridge.downloadWithHeaders(
    'https://example.com/video.mp4',
    'video.mp4',
    JSON.stringify({ 'Referer': 'https://example.com' })
);
```

### 

#### getDeviceInfo()

- Back: string - JSON 
```javascript
const info = JSON.parse(NativeBridge.getDeviceInfo());
console.log(info.model, info.sdkVersion, info.screenWidth);
```

#### getAppInfo()
App
- Back: string - JSON App
```javascript
const info = JSON.parse(NativeBridge.getAppInfo());
console.log(info.packageName, info.versionName);
```

### 

#### isNetworkAvailable()

- Back: boolean
```javascript
if (NativeBridge.isNetworkAvailable()) {
    // Note
}
```

#### getNetworkType()

- Back: string - "wifi", "mobile", "none", "unknown"
```javascript
const type = NativeBridge.getNetworkType();
```

### 

#### saveToFile(content, filename, mimeType?)
Save
- `content`: string - 
- `filename`: string - 
- `mimeType`: string - ，MIME 
```javascript
NativeBridge.saveToFile('', 'note.txt', 'text/plain');
```

### 

#### log(message)
 Android Logcat
- `message`: string - 
```javascript
NativeBridge.log('');
```

### 

#### setOrientation(orientation)
Settings
- `orientation`: string - "portrait"(), "landscape"(), "auto"()
```javascript
NativeBridge.setOrientation('landscape'); // 
NativeBridge.setOrientation('portrait');  // 
NativeBridge.setOrientation('auto');      // 
```

#### getOrientation()
Current
- Back: string - "portrait", "landscape", "unknown"
```javascript
const orientation = NativeBridge.getOrientation();
```

#### lockOrientation()
Current
```javascript
NativeBridge.lockOrientation();
```

#### unlockOrientation()

```javascript
NativeBridge.unlockOrientation();
```

### 

#### setScreenBrightness(brightness)
Settings
- `brightness`: number -  0.0-1.0，-1 
```javascript
NativeBridge.setScreenBrightness(0.8); // Set 80% 
NativeBridge.setScreenBrightness(-1);  // 
```

#### setKeepScreenOn(keepOn)

- `keepOn`: boolean - true ，false 
```javascript
NativeBridge.setKeepScreenOn(true);  // 
NativeBridge.setKeepScreenOn(false); // 
```

### Fullscreen

#### enterFullscreen()
Fullscreen（）
```javascript
NativeBridge.enterFullscreen();
```

#### exitFullscreen()
Exit Fullscreen
```javascript
NativeBridge.exitFullscreen();
```

#### isFullscreen()
Fullscreen
- Back: boolean
```javascript
if (NativeBridge.isFullscreen()) {
    // CurrentFullscreen
}
```
        """.trimIndent()
    }
    
    // ====================  ====================
    
    @JavascriptInterface
    fun showToast(message: String, duration: String = "short") {
        scope.launch(Dispatchers.Main) {
            val length = if (duration == "long") Toast.LENGTH_LONG else Toast.LENGTH_SHORT
            Toast.makeText(context, message, length).show()
        }
    }
    
    @JavascriptInterface
    fun vibrate(milliseconds: Long = 100) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(milliseconds, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(milliseconds)
            }
        } catch (e: Exception) {
            AppLogger.e("NativeBridge", "Failed", e)
        }
    }
    
    @JavascriptInterface
    fun vibratePattern(pattern: String, repeat: Int = -1) {
        try {
            val timings = pattern.split(",").mapNotNull { it.trim().toLongOrNull() }.toLongArray()
            if (timings.isEmpty()) return
            
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, repeat))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, repeat)
            }
        } catch (e: Exception) {
            AppLogger.e("NativeBridge", "Failed", e)
        }
    }

    
    // ====================  ====================
    
    @JavascriptInterface
    fun copyToClipboard(text: String): Boolean {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("text", text)
            clipboard.setPrimaryClip(clip)
            true
        } catch (e: Exception) {
            AppLogger.e("NativeBridge", "Duplication failed", e)
            false
        }
    }
    
    @JavascriptInterface
    fun getClipboardText(): String {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
        } catch (e: Exception) {
            AppLogger.e("NativeBridge", "Failed", e)
            ""
        }
    }
    
    // ==================== Share ====================
    
    @JavascriptInterface
    fun share(title: String, text: String, url: String = "") {
        scope.launch(Dispatchers.Main) {
            try {
                val shareText = if (url.isNotBlank()) "$text\n$url" else text
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, title)
                    putExtra(Intent.EXTRA_TEXT, shareText)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(intent, title).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            } catch (e: Exception) {
                AppLogger.e("NativeBridge", "Share failed", e)
                Toast.makeText(context, AppStringsProvider.current().shareFailed, Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    @JavascriptInterface
    fun shareImage(imageUrl: String, title: String = AppStringsProvider.current().shareImage) {
        scope.launch(Dispatchers.Main) {
            Toast.makeText(context, AppStringsProvider.current().preparingShare, Toast.LENGTH_SHORT).show()
        }
        // ImageShare，
        share(title, imageUrl)
    }
    
    // ====================  ====================
    
    // Allowed URL schemes for openUrl — block dangerous protocols like intent://, file://, content://
    private val ALLOWED_SCHEMES = setOf("http", "https", "tel", "mailto", "sms", "geo")
    
    @JavascriptInterface
    fun openUrl(url: String) {
        scope.launch(Dispatchers.Main) {
            try {
                val safeUrl = normalizeExternalIntentUrl(url)
                if (safeUrl.isEmpty()) {
                    AppLogger.w("NativeBridge", "Blocked invalid or dangerous URL in openUrl: $url")
                    Toast.makeText(context, AppStringsProvider.current().cannotOpenLink, Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val scheme = getUrlScheme(safeUrl)
                if (!isAllowedUrlScheme(safeUrl, ALLOWED_SCHEMES)) {
                    AppLogger.w("NativeBridge", "Blocked openUrl with disallowed scheme: $scheme")
                    Toast.makeText(context, AppStringsProvider.current().cannotOpenLink, Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                AppLogger.e("NativeBridge", "LinkFailed", e)
                Toast.makeText(context, AppStringsProvider.current().cannotOpenLink, Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    @JavascriptInterface
    fun openApp(packageName: String): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            AppLogger.e("NativeBridge", "AppFailed", e)
            false
        }
    }
    
    // ==================== Save ====================
    
    @JavascriptInterface
    fun saveImageToGallery(imageUrl: String, filename: String = "") {
        val finalFilename = filename.ifBlank { "IMG_${System.currentTimeMillis()}.jpg" }
        
        scope.launch {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, AppStringsProvider.current().savingImage, Toast.LENGTH_SHORT).show()
            }
            
            val result = MediaSaver.saveFromUrl(context, imageUrl, finalFilename, "image/jpeg")
            
            withContext(Dispatchers.Main) {
                when (result) {
                    is MediaSaver.SaveResult.Success -> {
                        Toast.makeText(context, AppStringsProvider.current().imageSavedToGallery, Toast.LENGTH_SHORT).show()
                    }
                    is MediaSaver.SaveResult.Error -> {
                        Toast.makeText(context, AppStringsProvider.current().saveFailedWithReason.replace("%s", result.message), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
    
    @JavascriptInterface
    fun saveVideoToGallery(videoUrl: String, filename: String = "") {
        val finalFilename = filename.ifBlank { "VID_${System.currentTimeMillis()}.mp4" }
        
        scope.launch {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, AppStringsProvider.current().savingVideo, Toast.LENGTH_SHORT).show()
            }
            
            val result = MediaSaver.saveFromUrl(context, videoUrl, finalFilename, "video/mp4")
            
            withContext(Dispatchers.Main) {
                when (result) {
                    is MediaSaver.SaveResult.Success -> {
                        Toast.makeText(context, AppStringsProvider.current().videoSavedToGallery, Toast.LENGTH_SHORT).show()
                    }
                    is MediaSaver.SaveResult.Error -> {
                        Toast.makeText(context, AppStringsProvider.current().saveFailedWithReason.replace("%s", result.message), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
    
    // ====================  ====================
    
    @JavascriptInterface
    fun getDeviceInfo(): String {
        return try {
            val displayMetrics = context.resources.displayMetrics
            // Use JSONObject to avoid JSON injection from Build fields containing quotes
            val json = org.json.JSONObject()
            json.put("model", Build.MODEL)
            json.put("manufacturer", Build.MANUFACTURER)
            json.put("brand", Build.BRAND)
            json.put("sdkVersion", Build.VERSION.SDK_INT)
            json.put("androidVersion", Build.VERSION.RELEASE)
            json.put("screenWidth", displayMetrics.widthPixels)
            json.put("screenHeight", displayMetrics.heightPixels)
            json.put("density", displayMetrics.density.toDouble())
            json.put("language", java.util.Locale.getDefault().language)
            json.toString()
        } catch (e: Exception) {
            "{}"
        }
    }
    
    @JavascriptInterface
    fun getAppInfo(): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val json = org.json.JSONObject()
            json.put("packageName", context.packageName)
            json.put("versionName", packageInfo.versionName ?: "")
            json.put("versionCode", if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            })
            json.toString()
        } catch (e: Exception) {
            "{}"
        }
    }
    
    // ====================  ====================
    
    @JavascriptInterface
    fun isNetworkAvailable(): Boolean {
        return try {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val network = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
            capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: Exception) {
            false
        }
    }
    
    @JavascriptInterface
    fun getNetworkType(): String {
        return try {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val network = connectivityManager.activeNetwork ?: return "none"
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return "none"
            when {
                capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
                capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) -> "mobile"
                else -> "unknown"
            }
        } catch (e: Exception) {
            "unknown"
        }
    }
    
    // ====================  ====================
    
    //  DownloadBridge ， saveToFile New
    private val downloadBridge by lazy { DownloadBridge(context, scope) }
    
    @JavascriptInterface
    fun saveToFile(content: String, filename: String, mimeType: String = "text/plain") {
        scope.launch(Dispatchers.IO) {
            try {
                val base64Data = android.util.Base64.encodeToString(
                    content.toByteArray(Charsets.UTF_8),
                    android.util.Base64.DEFAULT
                )
                downloadBridge.saveBase64File(base64Data, filename, mimeType)
            } catch (e: Exception) {
                AppLogger.e("NativeBridge", "SaveFailed", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, AppStringsProvider.current().saveFailed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    // ====================  ====================
    
    @JavascriptInterface
    fun log(message: String) {
        AppLogger.d("NativeBridge", "[JS] $message")
    }
    
    // ====================  ====================
    
    /**
     * Settings
     * @param orientation "portrait"(), "landscape"(), "auto"()
     */
    @JavascriptInterface
    fun setOrientation(orientation: String) {
        scope.launch(Dispatchers.Main) {
            try {
                val activity = context as? Activity ?: return@launch
                activity.requestedOrientation = when (orientation.lowercase()) {
                    "landscape" -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                    "portrait" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    "auto" -> ActivityInfo.SCREEN_ORIENTATION_USER
                    "sensor" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
                    "reverse_landscape" -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
                    "reverse_portrait" -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
                    else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
                AppLogger.d("NativeBridge", "Settings: $orientation")
            } catch (e: Exception) {
                AppLogger.e("NativeBridge", "SettingsFailed", e)
            }
        }
    }
    
    /**
     * Current
     * @return "portrait", "landscape", "unknown"
     */
    @JavascriptInterface
    fun getOrientation(): String {
        return try {
            val displayMetrics = context.resources.displayMetrics
            if (displayMetrics.widthPixels > displayMetrics.heightPixels) {
                "landscape"
            } else {
                "portrait"
            }
        } catch (e: Exception) {
            "unknown"
        }
    }
    
    /**
     * Current
     */
    @JavascriptInterface
    fun lockOrientation() {
        scope.launch(Dispatchers.Main) {
            try {
                val activity = context as? Activity ?: return@launch
                val currentOrientation = context.resources.configuration.orientation
                activity.requestedOrientation = if (currentOrientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
                AppLogger.d("NativeBridge", "")
            } catch (e: Exception) {
                AppLogger.e("NativeBridge", "Failed", e)
            }
        }
    }
    
    /**
     * （）
     */
    @JavascriptInterface
    fun unlockOrientation() {
        scope.launch(Dispatchers.Main) {
            try {
                val activity = context as? Activity ?: return@launch
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER
                AppLogger.d("NativeBridge", "")
            } catch (e: Exception) {
                AppLogger.e("NativeBridge", "Failed", e)
            }
        }
    }
    
    // ====================  ====================
    
    /**
     * 
     * @param url  URL
     * @param filename 
     */
    @JavascriptInterface
    fun downloadVideo(url: String, filename: String) {
        scope.launch {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, AppStringsProvider.current().startDownload.replace("%s", filename), Toast.LENGTH_SHORT).show()
            }
            
            try {
                val result = MediaSaver.saveFromUrl(context, url, filename, "video/mp4")
                withContext(Dispatchers.Main) {
                    when (result) {
                        is MediaSaver.SaveResult.Success -> {
                            Toast.makeText(context, AppStringsProvider.current().downloadComplete.replace("%s", filename), Toast.LENGTH_SHORT).show()
                        }
                        is MediaSaver.SaveResult.Error -> {
                            Toast.makeText(context, AppStringsProvider.current().downloadFailedWithReason.replace("%s", result.message), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                AppLogger.e("NativeBridge", "Failed", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, AppStringsProvider.current().downloadFailed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    /**
     * Custom Headers 
     * @param url  URL
     * @param filename 
     * @param headersJson JSON  Headers， {"Referer": "https://example.com"}
     */
    @JavascriptInterface
    fun downloadWithHeaders(url: String, filename: String, headersJson: String) {
        scope.launch {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, AppStringsProvider.current().startDownload.replace("%s", filename), Toast.LENGTH_SHORT).show()
            }
            
            try {
                // Parse headers
                val headers = try {
                    val map = mutableMapOf<String, String>()
                    val json = org.json.JSONObject(headersJson)
                    json.keys().forEach { key ->
                        map[key] = json.getString(key)
                    }
                    map
                } catch (e: Exception) {
                    emptyMap()
                }
                
                val result = MediaSaver.saveFromUrlWithHeaders(context, url, filename, headers)
                withContext(Dispatchers.Main) {
                    when (result) {
                        is MediaSaver.SaveResult.Success -> {
                            Toast.makeText(context, AppStringsProvider.current().downloadComplete.replace("%s", filename), Toast.LENGTH_SHORT).show()
                        }
                        is MediaSaver.SaveResult.Error -> {
                            Toast.makeText(context, AppStringsProvider.current().downloadFailedWithReason.replace("%s", result.message), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                AppLogger.e("NativeBridge", "Download failed", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, AppStringsProvider.current().downloadFailed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    // ====================  ====================
    
    /**
     * Settings
     * @param brightness  0.0-1.0，-1 
     */
    @JavascriptInterface
    fun setScreenBrightness(brightness: Float) {
        scope.launch(Dispatchers.Main) {
            try {
                val activity = context as? Activity ?: return@launch
                val layoutParams = activity.window.attributes
                layoutParams.screenBrightness = if (brightness < 0) {
                    android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                } else {
                    brightness.coerceIn(0f, 1f)
                }
                activity.window.attributes = layoutParams
                AppLogger.d("NativeBridge", "Settings: $brightness")
            } catch (e: Exception) {
                AppLogger.e("NativeBridge", "SettingsFailed", e)
            }
        }
    }
    
    /**
     * 
     * @param keepOn true ，false 
     */
    @JavascriptInterface
    fun setKeepScreenOn(keepOn: Boolean) {
        scope.launch(Dispatchers.Main) {
            try {
                val activity = context as? Activity ?: return@launch
                if (keepOn) {
                    activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    activity.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                AppLogger.d("NativeBridge", ": $keepOn")
            } catch (e: Exception) {
                AppLogger.e("NativeBridge", "SettingsFailed", e)
            }
        }
    }
    
    // ==================== Fullscreen ====================
    
    /**
     * Fullscreen
     */
    @JavascriptInterface
    fun enterFullscreen() {
        scope.launch(Dispatchers.Main) {
            try {
                val activity = context as? Activity ?: return@launch
                val decorView = activity.window.decorView
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    activity.window.insetsController?.hide(
                        android.view.WindowInsets.Type.statusBars() or 
                        android.view.WindowInsets.Type.navigationBars()
                    )
                } else {
                    @Suppress("DEPRECATION")
                    decorView.systemUiVisibility = (
                        android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                        or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    )
                }
                AppLogger.d("NativeBridge", "Fullscreen")
            } catch (e: Exception) {
                AppLogger.e("NativeBridge", "FullscreenFailed", e)
            }
        }
    }
    
    /**
     * Exit Fullscreen
     */
    @JavascriptInterface
    fun exitFullscreen() {
        scope.launch(Dispatchers.Main) {
            try {
                val activity = context as? Activity ?: return@launch
                val decorView = activity.window.decorView
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    activity.window.insetsController?.show(
                        android.view.WindowInsets.Type.statusBars() or 
                        android.view.WindowInsets.Type.navigationBars()
                    )
                } else {
                    @Suppress("DEPRECATION")
                    decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_VISIBLE
                }
                AppLogger.d("NativeBridge", "Exit Fullscreen")
            } catch (e: Exception) {
                AppLogger.e("NativeBridge", "Exit FullscreenFailed", e)
            }
        }
    }
    
    /**
     * Fullscreen
     */
    @JavascriptInterface
    fun isFullscreen(): Boolean {
        return try {
            val activity = context as? Activity ?: return false
            val decorView = activity.window.decorView
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val insets = decorView.rootWindowInsets
                insets?.isVisible(android.view.WindowInsets.Type.statusBars()) == false
            } else {
                @Suppress("DEPRECATION")
                (decorView.systemUiVisibility and android.view.View.SYSTEM_UI_FLAG_FULLSCREEN) != 0
            }
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Check if a Google AdMob Rewarded Ad is loaded and ready to show.
     */
    @JavascriptInterface
    fun isRewardedAdReady(): Boolean {
        return adManager?.isAdReady(AdType.REWARDED) == true
    }

    /**
     * Show a Google AdMob Rewarded Ad and notify JS via `webtoapp:reward` CustomEvent and optional callback.
     */
    @JvmOverloads
    @JavascriptInterface
    fun showRewardedAd(callbackName: String? = null) {
        val manager = adManager ?: run {
            dispatchAdRewardToJs(callbackName, earned = false, amount = 0, type = "", error = "AdManager unavailable")
            return
        }
        val activity = context as? Activity ?: run {
            dispatchAdRewardToJs(callbackName, earned = false, amount = 0, type = "", error = "Activity unavailable")
            return
        }
        scope.launch(Dispatchers.Main) {
            var earnedAmount = 0
            var earnedType = ""
            manager.showRewardedAd(
                activity = activity,
                onRewarded = { amount, type ->
                    earnedAmount = amount
                    earnedType = type
                },
                onDismissed = { rewardEarned ->
                    dispatchAdRewardToJs(
                        callbackName = callbackName,
                        earned = rewardEarned,
                        amount = earnedAmount,
                        type = earnedType,
                        error = ""
                    )
                },
                onUnavailable = { reason ->
                    dispatchAdRewardToJs(callbackName, earned = false, amount = 0, type = "", error = reason)
                }
            )
        }
    }

    /**
     * Check if a Google AdMob Interstitial Ad is loaded and ready to show.
     */
    @JavascriptInterface
    fun isInterstitialAdReady(): Boolean {
        return adManager?.isAdReady(AdType.INTERSTITIAL) == true
    }

    /**
     * Show a Google AdMob Interstitial Ad immediately from JavaScript.
     */
    @JavascriptInterface
    fun showInterstitialAd() {
        val manager = adManager ?: return
        val activity = context as? Activity ?: return
        scope.launch(Dispatchers.Main) {
            manager.showInterstitialAd(activity = activity, force = true) {}
        }
    }

    private fun dispatchAdRewardToJs(
        callbackName: String?,
        earned: Boolean,
        amount: Int,
        type: String,
        error: String
    ) {
        val webView = webViewProvider() ?: return
        val safeType = org.json.JSONObject.quote(type)
        val safeError = org.json.JSONObject.quote(error)
        val safeCallback = callbackName?.trim()?.takeIf { Regex("^[A-Za-z_][A-Za-z0-9_]*$").matches(it) }
        val payloadJs = "{ earned: $earned, amount: $amount, type: $safeType, error: $safeError }"
        val script = buildString {
            append("(function(){")
            append("var d=$payloadJs;")
            append("window.dispatchEvent(new CustomEvent('webtoapp:reward',{detail:d}));")
            if (safeCallback != null) {
                append("if(typeof window['$safeCallback']==='function'){window['$safeCallback'](d);}")
            }
            append("})();")
        }
        scope.launch(Dispatchers.Main) {
            webView.evaluateJavascript(script, null)
        }
    }
}


