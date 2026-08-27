# WebToApp ProGuard Rules
# Optimize APK size while preserving full application functionality

# ===== Keep Data Model Classes (Required for Gson Serialization) =====
-keep class com.webtoapp.data.model.** { *; }
-keep class com.webtoapp.core.shell.** { *; }
-keep class com.webtoapp.ui.data.** { *; }

# Keep data model class constructors (Required for Gson deserialization)
# Note: Do NOT blanket-keep all constructors — it defeats R8 optimization.
-keepclassmembers class com.webtoapp.data.model.** {
    <init>(...);
}
-keepclassmembers class com.webtoapp.core.shell.** {
    <init>(...);
}
-keepclassmembers class com.webtoapp.core.isolation.** {
    <init>(...);
}
-keepclassmembers class com.webtoapp.core.forcedrun.ForcedRunConfig {
    <init>(...);
}
-keepclassmembers class com.webtoapp.core.blacktech.BlackTechConfig {
    <init>(...);
}
-keepclassmembers class com.webtoapp.core.disguise.DisguiseConfig {
    <init>(...);
}

# ===== Room Database =====
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao class *
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# ===== Kotlin =====
# Note: Do NOT blanket-keep kotlin.** — it defeats R8 optimization.
# Only keep what's actually needed for reflection/serialization.
-keep class kotlin.Metadata { *; }
-keepclassmembers class **$WhenMappings {
    <fields>;
}
-keepclassmembers class kotlin.Lazy {
    public <methods>;
}
-dontwarn kotlin.**

# Kotlin Coroutines — MUST keep Android Main dispatcher (loaded via ServiceLoader reflection)
# Without these rules, R8 strips AndroidDispatcherFactory -> Dispatchers.Main crashes at runtime
-keep class kotlinx.coroutines.android.AndroidDispatcherFactory { *; }
-keep class kotlinx.coroutines.android.AndroidExceptionPreHandler { *; }
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}
# Keep ServiceLoader service configuration files
-keep class kotlinx.coroutines.CoroutineExceptionHandler
-keep class kotlinx.coroutines.internal.MainDispatcherFactory

# ===== Gson Serialization =====
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
# Note: Gson ships its own consumer ProGuard rules.
# Only keep classes used via reflection that aren't covered by consumer rules.
-keep class sun.misc.Unsafe { *; }
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer
# Keep all fields annotated with @SerializedName (Gson deserialization)
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
# Keep Gson-deserialized classes outside main data model packages
-keep class com.webtoapp.core.isolation.** { *; }
-keep class com.webtoapp.core.stats.** { *; }
-keep class com.webtoapp.core.extension.agent.GeneratedModuleData { *; }
-keep enum com.webtoapp.core.extension.ModuleRunMode { *; }
-keep enum com.webtoapp.core.extension.ModuleUiType { *; }
-keep enum com.webtoapp.core.extension.ModuleCategory { *; }
-keep enum com.webtoapp.core.extension.ModuleSourceType { *; }

# ===== OkHttp =====
# Note: OkHttp and Okio ship their own consumer ProGuard rules.
# Only suppress warnings; blanket -keep is unnecessary and inflates APK.
-dontwarn okhttp3.**
-dontwarn okio.**

# ===== WebView =====
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# ===== Compose =====
# Note: Compose ships its own consumer ProGuard rules.
# Only suppress warnings; blanket -keep is unnecessary and inflates APK.
-dontwarn androidx.compose.**

# ===== Crash Prevention General Rules =====
-keepattributes SourceFile,LineNumberTable
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keepattributes InnerClasses

# Keep Enums
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Parcelable
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# Keep Serializable
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# ===== R8 Optimization Strategy =====
# Selective obfuscation: Shell mode runtime classes retain class names via -keep rules below.
# Editor-side code (UI Screens, APK Builder, etc.) allows obfuscation to improve security and reduce size.
# Note: If new classes are added for Shell runtime dependency, add corresponding -keep rules below.

# Keep component class names referenced in AndroidManifest (Activity/Service/Receiver/Provider)
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider

# ===== Shell Mode Runtime (Must be preserved in generated APK) =====
# Shell Activity and UI components
-keep class com.webtoapp.ui.shell.** { *; }

# WebView engine and managers
-keep class com.webtoapp.core.webview.** { *; }

# GeckoView engine
-keep class com.webtoapp.core.geckoview.** { *; }
-keep class org.mozilla.geckoview.** { *; }
-dontwarn org.mozilla.geckoview.**

# Backend runtimes (PHP, Node, Python, Go)
-keep class com.webtoapp.core.linux.** { *; }
-keep class com.webtoapp.core.wordpress.** { *; }

# Forced run mode
-keep class com.webtoapp.core.forcedrun.** { *; }

# Disguise / Privacy features
-keep class com.webtoapp.core.disguise.** { *; }
-keep class com.webtoapp.core.blacktech.** { *; }

# Extension system (Runs extensions in Shell mode)
-keep class com.webtoapp.core.extension.** { *; }

# Download management
-keep class com.webtoapp.util.DownloadNotificationManager { *; }
-keep class com.webtoapp.util.MediaSaver { *; }
-keep class com.webtoapp.util.MediaSaver$* { *; }

# Logging system
-keep class com.webtoapp.core.logging.** { *; }

# i18n Strings (Referenced at runtime)
-keep class com.webtoapp.core.i18n.** { *; }

# APK builder itself is not needed in Shell APK (only used by editor)
# But ApkConfig and data classes may be serialized/referenced
-keep class com.webtoapp.core.apkbuilder.ApkConfig { *; }

# Native APK optimizer - JNI reflection creates OptimizeResult objects from C layer
-keep class com.webtoapp.core.apkbuilder.NativeApkOptimizer { *; }
-keep class com.webtoapp.core.apkbuilder.NativeApkOptimizer$OptimizeResult { *; }
-keep class com.webtoapp.core.apkbuilder.NativeApkOptimizer$SizeBreakdown { *; }

# ===== Third-Party Library Extra Rules =====
# Apache Commons Compress (Used by editor, not needed in Shell mode, R8 can safely remove)
-dontwarn org.apache.commons.compress.**
-dontwarn org.tukaani.xz.**

# ZXing (Used by editor)
-dontwarn com.google.zxing.**
-dontwarn com.journeyapps.**

# apksig (Used by editor - V1/V2/V3 signing engine)
# Asn1DerEncoder in apksig uses reflection (getDeclaredAnnotation/getDeclaredFields)
# to read @Asn1Class/@Asn1Field annotations to serialize PKCS#7 SignedData structures.
# If R8 strips these annotations and fields, signing fails:
# "SignatureException: Failed to encode signature block"
-keep class com.android.apksig.** { *; }
-keepclassmembers class com.android.apksig.** { *; }
-dontwarn com.android.apksig.**

# SnakeYAML
-dontwarn org.yaml.snakeyaml.**

# Koin DI
-keep class org.koin.** { *; }
-dontwarn org.koin.**

# ===== Classes Instantiated via Reflection (Koin/ViewModel/Application) =====
# Application class
-keep class com.webtoapp.WebToAppApplication { *; }

# ViewModels (Created via Koin/AndroidX reflection)
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}

# Singletons and factories registered in Koin modules
-keep class com.webtoapp.data.database.AppDatabase { *; }
-keep class com.webtoapp.data.repository.** { *; }
-keep class com.webtoapp.core.usecase.** { *; }
-keep class com.webtoapp.core.activation.ActivationManager { *; }
-keep class com.webtoapp.core.announcement.AnnouncementManager { *; }
-keep class com.webtoapp.core.adblock.AdBlocker { *; }
-keep class com.webtoapp.core.shell.ShellModeManager { *; }
-keep class com.webtoapp.core.crypto.KeyManager { *; }
-keep class com.webtoapp.core.crypto.NativeCrypto { *; }
-keep class com.webtoapp.core.crypto.NativeCryptoOptimized { *; }
-keep class com.webtoapp.core.perf.NativePerfEngine { *; }
-keep class com.webtoapp.core.perf.NativeSysOptimizer { *; }
-keep class com.webtoapp.core.perf.SystemPerfOptimizer { *; }
-keep class com.webtoapp.core.perf.SystemPerfOptimizer$SystemProfile { *; }
-keep class com.webtoapp.core.kernel.BrowserKernel { *; }
-keep class com.webtoapp.core.extension.ExtensionManager { *; }
-keep class com.webtoapp.core.stats.** { *; }
-keep class com.webtoapp.core.batch.BatchImportService { *; }
-keep class com.webtoapp.di.** { *; }

# DAO Interfaces (Room generates implementation classes)
-keep class * extends androidx.room.RoomDatabase { *; }
-keep interface com.webtoapp.data.dao.** { *; }

# UI Preview Activities
-keep class com.webtoapp.ui.codepreview.** { *; }

# Billing and Ads Managers
-keep class com.webtoapp.core.billing.** { *; }
-keep class com.webtoapp.core.ads.** { *; }
-keep class com.webtoapp.core.auth.** { *; }
