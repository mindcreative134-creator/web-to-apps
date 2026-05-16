package com.webtoapp.core.shell

import com.webtoapp.core.activation.ActivationManager
import com.webtoapp.core.adblock.AdBlocker
import com.webtoapp.core.announcement.AnnouncementManager
import com.webtoapp.core.ads.AdManager

/**
 * runtime entry service.
 *
 * path startup usage.
 * dependency.
 */
object ShellRuntimeServices {

    private var shellModeManager: ShellModeManager? = null
    private var activationManager: ActivationManager? = null
    private var announcementManager: AnnouncementManager? = null
    private var adBlocker: AdBlocker? = null
    private var adManager: AdManager? = null

    fun initialize(
        shellModeManager: ShellModeManager,
        activationManager: ActivationManager,
        announcementManager: AnnouncementManager,
        adBlocker: AdBlocker,
        adManager: AdManager,
    ) {
        this.shellModeManager = shellModeManager
        this.activationManager = activationManager
        this.announcementManager = announcementManager
        this.adBlocker = adBlocker
        this.adManager = adManager
    }

    fun reset() {
        shellModeManager = null
        activationManager = null
        announcementManager = null
        adBlocker = null
        adManager = null
    }

    fun isInitialized(): Boolean {
        return shellModeManager != null
    }

    val shellMode: ShellModeManager
        get() = requireNotNull(shellModeManager) { "ShellRuntimeServices: shellMode not initialized" }

    val activation: ActivationManager
        get() = requireNotNull(activationManager) { "ShellRuntimeServices: activation not initialized" }

    val announcement: AnnouncementManager
        get() = requireNotNull(announcementManager) { "ShellRuntimeServices: announcement not initialized" }

    val adBlock: AdBlocker
        get() = requireNotNull(adBlocker) { "ShellRuntimeServices: adBlock not initialized" }

    val ads: AdManager
        get() = requireNotNull(adManager) { "ShellRuntimeServices: ads not initialized" }
}



