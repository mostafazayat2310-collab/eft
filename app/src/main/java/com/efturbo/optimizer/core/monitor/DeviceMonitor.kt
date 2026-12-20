package com.efturbo.optimizer.core.monitor

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.efturbo.optimizer.core.profiles.EFootballProfiles
import com.efturbo.optimizer.core.shizuku.ShizukuShell
import com.efturbo.optimizer.core.shizuku.ShizukuStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs

data class TelemetrySnapshot(
    val batteryTempC: Float = 0f,
    val batteryLevel: Int = 0,
    val freeRamMb: Long = 0L,
    val totalRamMb: Long = 0L,
    val maxCpuMhz: Int = 0,
    val cpuCoresCount: Int = 0,
    val pingMs: Int = -1,
    val jitterMs: Int = -1,
    val jankPercent: String = "—"
)

class DeviceMonitor(private val context: Context) {

    fun readSnapshot(previousPing: Int = -1, previousJitter: Int = -1, previousJank: String = "—"): TelemetrySnapshot {
        val (tempC, level) = readBattery()
        val (freeMb, totalMb) = readRam()
        val (maxMhz, cores) = readCpuClocks()
        return TelemetrySnapshot(
            batteryTempC = tempC,
            batteryLevel = level,
            freeRamMb = freeMb,
            totalRamMb = totalMb,
            maxCpuMhz = maxMhz,
            cpuCoresCount = cores,
            pingMs = previousPing,
            jitterMs = previousJitter,
            jankPercent = previousJank
        )
    }

    private fun readBattery(): Pair<Float, Int> {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val tempRaw = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
            Pair(tempRaw / 10f, level)
        } catch (_: Throwable) {
            Pair(0f, 0)
        }
    }

    private fun readRam(): Pair<Long, Long> {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            Pair(info.availMem / (1024L * 1024L), info.totalMem / (1024L * 1024L))
        } catch (_: Throwable) {
            Pair(0L, 0L)
        }
    }

    private fun readCpuClocks(): Pair<Int, Int> {
        var maxKhz = 0
        var activeCores = 0
        for (i in 0 until Runtime.getRuntime().availableProcessors()) {
            val file = File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")
            if (file.canRead()) {
                val khz = runCatching { file.readText().trim().toInt() }.getOrDefault(0)
                if (khz > 0) {
                    activeCores++
                    if (khz > maxKhz) maxKhz = khz
                }
            }
        }
        return Pair(maxKhz / 1000, if (activeCores > 0) activeCores else Runtime.getRuntime().availableProcessors())
    }

    suspend fun measurePingAndJitter(samples: Int = 5): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val rtts = mutableListOf<Int>()
        val targets = listOf(
            InetSocketAddress("1.1.1.1", 53),
            InetSocketAddress("8.8.8.8", 53)
        )
        repeat(samples) { idx ->
            val target = targets[idx % targets.size]
            val start = System.nanoTime()
            val ok = try {
                Socket().use { s ->
                    s.connect(target, 1500)
                }
                true
            } catch (_: Throwable) {
                false
            }
            if (ok) {
                val ms = ((System.nanoTime() - start) / 1_000_000L).toInt()
                rtts.add(ms)
            }
        }
        if (rtts.isEmpty()) return@withContext Pair(-1, -1)
        val avg = rtts.average().toInt()
        val jitter = if (rtts.size > 1) {
            rtts.zipWithNext { a, b -> abs(a - b) }.average().toInt()
        } else 0
        Pair(avg, jitter)
    }

    suspend fun readGfxJank(): String {
        if (ShizukuShell.getStatus() != ShizukuStatus.CONNECTED) return "—"
        val res = ShizukuShell.run("dumpsys gfxinfo ${EFootballProfiles.EFOOTBALL_PACKAGE} | grep -m1 'Janky frames'")
        if (!res.isSuccess || res.stdout.isBlank()) return "—"
        val match = Regex("""\(([^)]+)\)""").find(res.stdout)
        return match?.groupValues?.getOrNull(1) ?: res.stdout.take(18)
    }
}
