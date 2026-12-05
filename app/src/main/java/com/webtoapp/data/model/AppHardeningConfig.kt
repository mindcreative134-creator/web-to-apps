package com.webtoapp.data.model

import com.webtoapp.core.i18n.AppStringsProvider

data class AppHardeningConfig(
    val enabled: Boolean = false,
    val hardeningLevel: HardeningLevel = HardeningLevel.STANDARD,
    val dexEncryption: Boolean = true,
    val dexSplitting: Boolean = false,
    val dexVmp: Boolean = false,
    val dexControlFlowFlattening: Boolean = false,
    val soEncryption: Boolean = true,
    val soElfObfuscation: Boolean = false,
    val soSymbolStrip: Boolean = true,
    val soAntiDump: Boolean = false,
    val antiDebugMultiLayer: Boolean = true,
    val antiFridaAdvanced: Boolean = true,
    val antiXposedDeep: Boolean = true,
    val antiMagiskDetect: Boolean = false,
    val antiMemoryDump: Boolean = false,
    val antiScreenCapture: Boolean = false,
    val detectEmulatorAdvanced: Boolean = false,
    val detectVirtualApp: Boolean = true,
    val detectUSBDebugging: Boolean = false,
    val detectVPN: Boolean = false,
    val detectDeveloperOptions: Boolean = false,
    val stringEncryption: Boolean = true,
    val classNameObfuscation: Boolean = false,
    val callIndirection: Boolean = false,
    val opaquePredicates: Boolean = false,
    val dexCrcVerify: Boolean = true,
    val memoryIntegrity: Boolean = false,
    val jniCallValidation: Boolean = false,
    val timingCheck: Boolean = false,
    val stackTraceFilter: Boolean = true,
    val multiPointSignatureVerify: Boolean = true,
    val apkChecksumValidation: Boolean = true,
    val resourceIntegrity: Boolean = false,
    val certificatePinning: Boolean = false,
    val responseStrategy: ThreatResponse = ThreatResponse.SILENT_EXIT,
    val responseDelay: Int = 0,
    val enableHoneypot: Boolean = false,
    val enableSelfDestruct: Boolean = false
) {
    enum class HardeningLevel {
        BASIC,
        STANDARD,
        ADVANCED,
        FORTRESS;

        val displayName: String
            get() = when (this) {
                BASIC -> AppStringsProvider.current().hardeningLevelBasic
                STANDARD -> AppStringsProvider.current().hardeningLevelStandard
                ADVANCED -> AppStringsProvider.current().hardeningLevelAdvanced
                FORTRESS -> AppStringsProvider.current().hardeningLevelFortress
            }

        val description: String
            get() = when (this) {
                BASIC -> AppStringsProvider.current().hardeningLevelBasicDesc
                STANDARD -> AppStringsProvider.current().hardeningLevelStandardDesc
                ADVANCED -> AppStringsProvider.current().hardeningLevelAdvancedDesc
                FORTRESS -> AppStringsProvider.current().hardeningLevelFortressDesc
            }
    }

    enum class ThreatResponse {
        LOG_ONLY,
        SILENT_EXIT,
        CRASH_RANDOM,
        DATA_WIPE,
        FAKE_DATA;

        val displayName: String
            get() = when (this) {
                LOG_ONLY -> AppStringsProvider.current().threatResponseLogOnly
                SILENT_EXIT -> AppStringsProvider.current().threatResponseSilentExit
                CRASH_RANDOM -> AppStringsProvider.current().threatResponseCrashRandom
                DATA_WIPE -> AppStringsProvider.current().threatResponseDataWipe
                FAKE_DATA -> AppStringsProvider.current().threatResponseFakeData
            }
    }

    companion object {
        val DISABLED = AppHardeningConfig(enabled = false)
        val BASIC = AppHardeningConfig(enabled = true, hardeningLevel = HardeningLevel.BASIC)
        val STANDARD = AppHardeningConfig(enabled = true, hardeningLevel = HardeningLevel.STANDARD)
        val ADVANCED = AppHardeningConfig(enabled = true, hardeningLevel = HardeningLevel.ADVANCED)
        val FORTRESS = AppHardeningConfig(enabled = true, hardeningLevel = HardeningLevel.FORTRESS)
    }
}
