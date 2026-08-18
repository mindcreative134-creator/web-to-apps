package com.webtoapp.util

import java.util.concurrent.TimeUnit

fun Process.isAliveCompat(): Boolean {
    return try {
        isAlive
    } catch (_: Throwable) {
        try {
            exitValue()
            false
        } catch (_: IllegalThreadStateException) {
            true
        }
    }
}

fun Process.destroyForciblyCompat() {
    try {
        destroyForcibly()
    } catch (_: Throwable) {
        destroy()
    }
}

fun Process.waitForCompat(timeoutMs: Long): Boolean {
    return try {
        waitFor(timeoutMs, TimeUnit.MILLISECONDS)
    } catch (_: Throwable) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            try {
                exitValue()
                return true
            } catch (_: IllegalThreadStateException) {
                try {
                    Thread.sleep(50)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    return false
                }
            }
        }
        false
    }
}
