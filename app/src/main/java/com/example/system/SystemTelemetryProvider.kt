package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File

data class SystemTelemetry(
    val totalRamMb: Long = 0,
    val usedRamMb: Long = 0,
    val availableRamMb: Long = 0,
    val ramUsagePercent: Float = 0f,
    val ramHistory: List<Float> = emptyList(),
    val cpuCores: Int = 1,
    val cpuFreqMhz: Int = 0,
    val cpuLoadEstimate: Float = 0f,
    val cpuHistory: List<Float> = emptyList(),
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val batteryTempC: Float = 0f,
    val totalStorageGb: Float = 0f,
    val usedStorageGb: Float = 0f,
    val freeStorageGb: Float = 0f,
    val storageUsagePercent: Float = 0f,
    val networkLabel: String = "Offline",
    val isOnline: Boolean = false,
    val deviceName: String = "${Build.MANUFACTURER} ${Build.MODEL}",
    val androidVersion: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
)

class SystemTelemetryProvider(private val context: Context) {

    fun observeTelemetry(intervalMs: Long = 2000L): Flow<SystemTelemetry> = flow {
        val ramHistory = ArrayDeque<Float>()
        val cpuHistory = ArrayDeque<Float>()
        var lastCpuTotal = 0L
        var lastCpuIdle = 0L

        while (true) {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)

            val totalRamMb = memInfo.totalMem / (1024L * 1024L)
            val availRamMb = memInfo.availMem / (1024L * 1024L)
            val usedRamMb = (totalRamMb - availRamMb).coerceAtLeast(0L)
            val ramPct = if (totalRamMb > 0) (usedRamMb.toFloat() / totalRamMb.toFloat()).coerceIn(0f, 1f) else 0f

            if (ramHistory.size >= 24) ramHistory.removeFirst()
            ramHistory.addLast(ramPct)

            val cpuCores = Runtime.getRuntime().availableProcessors()
            val freqMhz = readCpuFreqMhz()
            val (cpuLoad, newTotal, newIdle) = readCpuUsage(lastCpuTotal, lastCpuIdle, freqMhz)
            lastCpuTotal = newTotal
            lastCpuIdle = newIdle

            if (cpuHistory.size >= 24) cpuHistory.removeFirst()
            cpuHistory.addLast(cpuLoad)

            val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            val batteryTempC = tempTenths / 10f

            val stat = StatFs(Environment.getDataDirectory().path)
            val totalBytes = stat.totalBytes
            val availBytes = stat.availableBytes
            val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
            val gbDiv = 1024f * 1024f * 1024f
            val totalGb = totalBytes / gbDiv
            val usedGb = usedBytes / gbDiv
            val freeGb = availBytes / gbDiv
            val storagePct = if (totalBytes > 0) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

            val (isOnline, netLabel) = readNetworkState()

            emit(
                SystemTelemetry(
                    totalRamMb = totalRamMb,
                    usedRamMb = usedRamMb,
                    availableRamMb = availRamMb,
                    ramUsagePercent = ramPct,
                    ramHistory = ramHistory.toList(),
                    cpuCores = cpuCores,
                    cpuFreqMhz = freqMhz,
                    cpuLoadEstimate = cpuLoad,
                    cpuHistory = cpuHistory.toList(),
                    batteryPercent = batteryPct,
                    isCharging = isCharging,
                    batteryTempC = batteryTempC,
                    totalStorageGb = totalGb,
                    usedStorageGb = usedGb,
                    freeStorageGb = freeGb,
                    storageUsagePercent = storagePct,
                    networkLabel = netLabel,
                    isOnline = isOnline
                )
            )
            delay(intervalMs)
        }
    }.flowOn(Dispatchers.IO)

    private fun readCpuFreqMhz(): Int {
        val paths = listOf(
            "/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq",
            "/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq"
        )
        for (p in paths) {
            val khz = runCatching { File(p).readText().trim().toLong() }.getOrNull()
            if (khz != null && khz > 0) return (khz / 1000L).toInt()
        }
        return 0
    }

    private fun readCpuUsage(prevTotal: Long, prevIdle: Long, freqMhz: Int): Triple<Float, Long, Long> {
        val statLine = runCatching { File("/proc/stat").bufferedReader().use { it.readLine() } }.getOrNull()
        if (statLine != null && statLine.startsWith("cpu ")) {
            val parts = statLine.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
            if (parts.size >= 4) {
                val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
                val total = parts.sum()
                val diffTotal = total - prevTotal
                val diffIdle = idle - prevIdle
                if (prevTotal > 0 && diffTotal > 0) {
                    val usage = ((diffTotal - diffIdle).toFloat() / diffTotal.toFloat()).coerceIn(0.02f, 1f)
                    return Triple(usage, total, idle)
                }
                return Triple(0.18f, total, idle)
            }
        }
        // Fallback when SELinux restricts /proc/stat on Android 8+: use app JVM heap + clock heuristic
        val rt = Runtime.getRuntime()
        val heapRatio = ((rt.totalMemory() - rt.freeMemory()).toFloat() / rt.maxMemory().toFloat()).coerceIn(0.08f, 0.85f)
        val freqBoost = if (freqMhz > 1800) 0.14f else 0.06f
        return Triple((heapRatio + freqBoost).coerceIn(0.06f, 0.92f), prevTotal, prevIdle)
    }

    private fun readNetworkState(): Pair<Boolean, String> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false to "Offline"
        val network = cm.activeNetwork ?: return false to "Offline"
        val caps = cm.getNetworkCapabilities(network) ?: return false to "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true to "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true to "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true to "Mobile"
            else -> true to "Connected"
        }
    }
}
