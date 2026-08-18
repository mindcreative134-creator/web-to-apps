package com.webtoapp.core.port

import com.webtoapp.core.logging.AppLogger
import com.webtoapp.util.destroyForciblyCompat
import com.webtoapp.util.isAliveCompat
import java.net.ServerSocket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

/**
 * 
 * 
 * （Node.js、PHP、Python、Go、LocalHttpServer），
 * 。
 * 
 * ：
 * - （）
 * - （）
 * - /
 * -  + 
 * - 
 * - App
 */
object PortManager {
    
    private const val TAG = "PortManager"
    
    /** ：(ms) */
    private const val STALE_THRESHOLD_MS = 30_000L
    
    // ====================  ====================
    
    /**  */
    enum class PortRange(val start: Int, val end: Int) {
        LOCAL_HTTP(18000, 18499),    // LocalHttpServer（）
        PHP(18500, 18999),           // PHP App（WordPress、Laravel ）
        NODEJS(19000, 19499),        // Node.js App
        PYTHON(19500, 19999),        // Python App
        GO(20000, 20499),            // Go App
        GENERAL(20500, 21000);       // /
        
        val size: Int get() = end - start + 1
    }
    
    // ====================  ====================
    
    /** ：（/），（/） */
    private val lock = ReentrantReadWriteLock()
    
    /**  ->  */
    private val allocatedPorts = ConcurrentHashMap<Int, PortAllocation>()
    
    /**  -> （） */
    private val portProcesses = ConcurrentHashMap<Int, Process>()
    
    /**  */
    data class PortAllocation(
        val port: Int,
        val owner: String,           // （ "nodejs:project123"）
        val range: PortRange,
        val allocatedAt: Long = System.currentTimeMillis(),
        val pid: Long = -1           //  PID（）
    ) {
        /** （） */
        val uptimeMs: Long get() = System.currentTimeMillis() - allocatedAt
    }
    
    /**  */
    data class RangeStats(
        val range: PortRange,
        val allocated: Int,
        val total: Int,
        val usagePercent: Float
    )
    
    // ====================  API ====================
    
    /**
     * 
     * 
     * @param range 
     * @param owner （）
     * @param preferredPort （0=）
     * @return ，FailedBack -1
     */
    fun allocate(range: PortRange, owner: String, preferredPort: Int = 0): Int = lock.write {
        // 0. ，
        purgeStaleAllocationsLocked()
        
        // 1. ，
        if (preferredPort > 0) {
            if (!allocatedPorts.containsKey(preferredPort) && isPortAvailable(preferredPort)) {
                val allocation = PortAllocation(preferredPort, owner, range)
                allocatedPorts[preferredPort] = allocation
                AppLogger.i(TAG, " $preferredPort  $owner ()")
                return@write preferredPort
            }
            AppLogger.w(TAG, " $preferredPort ，")
        }
        
        // 2. 
        for (port in range.start..range.end) {
            if (!allocatedPorts.containsKey(port) && isPortAvailable(port)) {
                val allocation = PortAllocation(port, owner, range)
                allocatedPorts[port] = allocation
                AppLogger.i(TAG, " $port  $owner (: ${range.name})")
                return@write port
            }
        }
        
        // 3. None，（，）
        if (range != PortRange.GENERAL) {
            AppLogger.w(TAG, "${range.name} ，")
            for (port in PortRange.GENERAL.start..PortRange.GENERAL.end) {
                if (!allocatedPorts.containsKey(port) && isPortAvailable(port)) {
                    val allocation = PortAllocation(port, owner, PortRange.GENERAL)
                    allocatedPorts[port] = allocation
                    AppLogger.i(TAG, " $port  $owner (: GENERAL/)")
                    return@write port
                }
            }
        }
        
        AppLogger.e(TAG, "None $owner ，")
        -1
    }
    
    /**
     * 
     */
    fun release(port: Int) {
        // （ sleep）
        val process = portProcesses.remove(port)
        if (process != null) {
            terminateProcess(port, process)
        }
        
        lock.write {
            allocatedPorts.remove(port)?.let { allocation ->
                AppLogger.i(TAG, " $port (: ${allocation.owner})")
            }
        }
    }
    
    /**
     * （）
     */
    fun releaseByOwner(owner: String) {
        val toRelease: List<Int>
        lock.read {
            toRelease = allocatedPorts.filter { it.value.owner == owner }.keys.toList()
        }
        toRelease.forEach { port -> release(port) }
    }
    
    /**
     * （App）
     */
    fun releaseAll() {
        // Note
        val processes = portProcesses.toMap()
        portProcesses.clear()
        
        processes.forEach { (port, process) ->
            terminateProcess(port, process)
        }
        
        lock.write {
            val count = allocatedPorts.size
            allocatedPorts.clear()
            AppLogger.i(TAG, " ( $count )")
        }
    }
    
    /**
     * 
     */
    fun isAllocated(port: Int): Boolean = allocatedPorts.containsKey(port)
    
    /**
     * 
     */
    fun getAllocation(port: Int): PortAllocation? = allocatedPorts[port]
    
    /**
     * Register（）
     */
    fun registerProcess(port: Int, process: Process, pid: Long = -1) = lock.write {
        portProcesses[port] = process
        //  PID
        allocatedPorts[port]?.let { allocation ->
            allocatedPorts[port] = allocation.copy(pid = pid)
        }
        AppLogger.d(TAG, "Register $port  (PID: $pid)")
    }
    
    /**
     * 
     */
    fun getProcess(port: Int): Process? = portProcesses[port]
    
    /**
     * 
     */
    fun isProcessAlive(port: Int): Boolean {
        return portProcesses[port]?.isAliveCompat() == true
    }
    
    /**
     * （Back）
     */
    fun getAllAllocations(): Map<Int, PortAllocation> {
        purgeStaleAllocations()
        return lock.read { allocatedPorts.toMap() }
    }
    
    /**
     * 
     */
    fun getAllocatedCount(range: PortRange): Int = lock.read {
        allocatedPorts.values.count { it.range == range }
    }
    
    /**
     * （）
     */
    fun isPortAvailable(port: Int): Boolean {
        return try {
            ServerSocket(port).use { true }
        } catch (_: Exception) {
            false
        }
    }
    
    /**
     * （，）
     */
    fun findAvailablePort(range: PortRange): Int = lock.read {
        for (port in range.start..range.end) {
            if (!allocatedPorts.containsKey(port) && isPortAvailable(port)) {
                return@read port
            }
        }
        -1
    }
    
    // ====================  ====================
    
    /**
     * （）
     * 
     * ： release() ，。
     * ：、，。
     */
    fun purgeStaleAllocations(): Int {
        val stale = mutableListOf<Int>()
        lock.read {
            val now = System.currentTimeMillis()
            for ((port, alloc) in allocatedPorts) {
                val process = portProcesses[port]
                // Register，
                if (process != null && !process.isAliveCompat() && (now - alloc.allocatedAt) > STALE_THRESHOLD_MS) {
                    stale.add(port)
                }
            }
        }
        if (stale.isNotEmpty()) {
            lock.write {
                stale.forEach { port ->
                    // （）
                    val process = portProcesses[port]
                    if (process != null && !process.isAliveCompat()) {
                        portProcesses.remove(port)
                        allocatedPorts.remove(port)?.let { alloc ->
                            AppLogger.w(TAG, " $port (: ${alloc.owner}, : ${alloc.uptimeMs}ms)")
                        }
                    }
                }
            }
        }
        return stale.size
    }
    
    /** Version */
    private fun purgeStaleAllocationsLocked() {
        val now = System.currentTimeMillis()
        val stale = mutableListOf<Int>()
        for ((port, alloc) in allocatedPorts) {
            val process = portProcesses[port]
            if (process != null && !process.isAliveCompat() && (now - alloc.allocatedAt) > STALE_THRESHOLD_MS) {
                stale.add(port)
            }
        }
        stale.forEach { port ->
            portProcesses.remove(port)
            allocatedPorts.remove(port)?.let { alloc ->
                AppLogger.w(TAG, " $port (: ${alloc.owner}, : ${alloc.uptimeMs}ms)")
            }
        }
    }
    
    /**
     * 
     */
    fun getRangeStats(): List<RangeStats> = lock.read {
        PortRange.entries.map { range ->
            val count = allocatedPorts.values.count { it.range == range }
            RangeStats(
                range = range,
                allocated = count,
                total = range.size,
                usagePercent = if (range.size > 0) count.toFloat() / range.size else 0f
            )
        }
    }
    
    // ==================== （） ====================
    
    /**
     * （， sleep ）
     */
    private fun terminateProcess(port: Int, process: Process) {
        try {
            if (process.isAliveCompat()) {
                process.destroy()
                // Note
                var waited = 0
                while (process.isAliveCompat() && waited < 150) {
                    Thread.sleep(30)
                    waited += 30
                }
                if (process.isAliveCompat()) {
                    process.destroyForciblyCompat()
                    AppLogger.i(TAG, " $port ")
                } else {
                    AppLogger.i(TAG, " $port  ()")
                }
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, " $port Failed: ${e.message}")
        }
    }
    
    // ====================  ====================
    
    /**  LocalHttpServer  */
    fun allocateForLocalHttp(owner: String, preferred: Int = 0) = 
        allocate(PortRange.LOCAL_HTTP, "localhttp:$owner", preferred)
    
    /**  PHP App */
    fun allocateForPhp(projectId: String, preferred: Int = 0) = 
        allocate(PortRange.PHP, "php:$projectId", preferred)
    
    /**  Node.js App */
    fun allocateForNodeJs(projectId: String, preferred: Int = 0) = 
        allocate(PortRange.NODEJS, "nodejs:$projectId", preferred)
    
    /**  Python App */
    fun allocateForPython(projectId: String, preferred: Int = 0) = 
        allocate(PortRange.PYTHON, "python:$projectId", preferred)
    
    /**  Go App */
    fun allocateForGo(projectId: String, preferred: Int = 0) = 
        allocate(PortRange.GO, "go:$projectId", preferred)
    
    /**  PHP App */
    fun releasePhp(projectId: String) = releaseByOwner("php:$projectId")
    
    /**  Node.js App */
    fun releaseNodeJs(projectId: String) = releaseByOwner("nodejs:$projectId")
    
    /**  Python App */
    fun releasePython(projectId: String) = releaseByOwner("python:$projectId")
    
    /**  Go App */
    fun releaseGo(projectId: String) = releaseByOwner("go:$projectId")
    
    // ====================  ====================
    
    /**
     * 
     */
    fun getStats(): String {
        val sb = StringBuilder(":\n")
        getRangeStats().forEach { stat ->
            val pct = "%.1f%%".format(stat.usagePercent * 100)
            sb.append("  ${stat.range.name}: ${stat.allocated}/${stat.total} ($pct) [${stat.range.start}-${stat.range.end}]\n")
        }
        sb.append("  : ${allocatedPorts.size}\n")
        return sb.toString()
    }
    
    /**
     * Current（）
     */
    fun dumpAllocations() {
        AppLogger.d(TAG, "===  ===")
        allocatedPorts.forEach { (port, alloc) ->
            val uptime = formatDuration(alloc.uptimeMs)
            val alive = if (isProcessAlive(port)) "alive" else "dead/unknown"
            AppLogger.d(TAG, "  $port -> ${alloc.owner} (${alloc.range.name}) [$uptime] [$alive]")
        }
        AppLogger.d(TAG, getStats())
    }
    
    /**
     * 
     */
    fun formatDuration(ms: Long): String {
        val seconds = ms / 1000
        return when {
            seconds < 60 -> "${seconds}s"
            seconds < 3600 -> "${seconds / 60}m ${seconds % 60}s"
            else -> "${seconds / 3600}h ${(seconds % 3600) / 60}m"
        }
    }
}

