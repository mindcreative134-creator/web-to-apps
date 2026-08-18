package com.webtoapp.core.nodejs

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.core.shell.ShellLogger

/**
 * Node.js JNI 
 *
 *  JNI  nodejs-mobile  libnode.so 。
 * libnode.so ， dlopen + node::Start() 。
 *
 * ：
 * - node::Start() （nodejs-mobile ）
 * - ，
 * - Node.js None
 */
object NodeBridge {

    private const val TAG = "NodeBridge"

    /**  JNI  */
    private var jniLoaded = false

    /** Node.js  */
    interface OutputCallback {
        /**
         * Node.js stdout/stderr 
         * @param line 
         * @param isError  stderr
         */
        fun onOutput(line: String, isError: Boolean)
    }

    /**
     *  JNI bridge （libnode_bridge.so）
     */
    @Synchronized
    fun loadJniBridge(): Boolean {
        if (jniLoaded) return true
        return try {
            System.loadLibrary("node_bridge")
            jniLoaded = true
            AppLogger.i(TAG, "node_bridge JNI Success")
            true
        } catch (e: UnsatisfiedLinkError) {
            AppLogger.e(TAG, "node_bridge JNI Failed", e)
            ShellLogger.e(TAG, "node_bridge JNI Failed: ${e.message}")
            false
        }
    }

    /**
     *  libnode.so 
     *
     * @param context Android Context
     * @return true Success
     */
    fun loadNode(context: Context): Boolean {
        if (!loadJniBridge()) return false

        if (nativeIsLoaded()) {
            AppLogger.d(TAG, "libnode.so ")
            return true
        }

        //  1:  System.loadLibrary（ nativeLibraryDir  libnode.so）
        try {
            System.loadLibrary("node")
            AppLogger.i(TAG, "libnode.so  System.loadLibrary Success")
            ShellLogger.i(TAG, "libnode.so  System.loadLibrary Success")
            // System.loadLibrary ，dlsym  node::Start
            //  nativeLoadNode  dlopen，
        } catch (e: UnsatisfiedLinkError) {
            AppLogger.d(TAG, "System.loadLibrary(\"node\") Failed: ${e.message}")
        }

        //  2:  dlopen 
        val nodePath = NodeDependencyManager.getNodeLibraryPath(context)
        if (nodePath == null) {
            AppLogger.e(TAG, "libnode.so ")
            ShellLogger.e(TAG, "libnode.so ")
            return false
        }

        AppLogger.i(TAG, " libnode.so (dlopen): $nodePath")
        ShellLogger.i(TAG, " libnode.so (dlopen): $nodePath")

        val result = nativeLoadNode(nodePath)
        if (result) {
            AppLogger.i(TAG, "libnode.so Success")
            ShellLogger.i(TAG, "libnode.so Success")
        } else {
            AppLogger.e(TAG, "libnode.so Failed")
            ShellLogger.e(TAG, "libnode.so Failed")
        }
        return result
    }

    /**
     *  Node.js（，）
     *
     * @param args Node.js ， ["node", "/path/to/script.js"]
     * @param callback 
     * @return Node.js 
     */
    fun startNode(args: Array<String>, callback: OutputCallback? = null): Int {
        if (!nativeIsLoaded()) {
            AppLogger.e(TAG, "libnode.so ，None")
            return -1
        }
        if (nativeIsStarted()) {
            AppLogger.w(TAG, "Node.js （）")
            return -2
        }

        AppLogger.i(TAG, " Node.js: ${args.joinToString(" ")}")
        ShellLogger.i(TAG, " Node.js: ${args.joinToString(" ")}")

        // Create JNI
        val jniCallback = callback?.let { cb ->
            object : Any() {
                @Suppress("unused") // Called from JNI
                fun onOutput(line: String, isError: Boolean) {
                    cb.onOutput(line, isError)
                }
            }
        }

        return nativeStartNode(args, jniCallback)
    }

    /**
     * Node.js 
     */
    fun isStarted(): Boolean {
        return jniLoaded && nativeIsStarted()
    }

    /**
     * libnode.so 
     */
    fun isLoaded(): Boolean {
        return jniLoaded && nativeIsLoaded()
    }

    // ==================== Native  ====================

    private external fun nativeLoadNode(nodePath: String): Boolean
    private external fun nativeStartNode(arguments: Array<String>, callback: Any?): Int
    private external fun nativeIsStarted(): Boolean
    private external fun nativeIsLoaded(): Boolean
}


