package com.efturbo.optimizer.core.optimizer

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import com.efturbo.optimizer.core.profiles.EFootballProfiles
import com.efturbo.optimizer.core.profiles.GameProfile
import com.efturbo.optimizer.core.shizuku.ShizukuShell
import com.efturbo.optimizer.core.shizuku.ShizukuStatus
import java.util.Locale

data class OptimizationReport(
    val success: Boolean,
    val logs: List<String>
)

class EFootballOptimizer(private val context: Context) {

    fun isEFootballInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo(EFootballProfiles.EFOOTBALL_PACKAGE, 0)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun launchEFootball(): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(EFootballProfiles.EFOOTBALL_PACKAGE)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        context.startActivity(intent)
        return true
    }

    suspend fun applyProfile(
        profile: GameProfile,
        enableDnd: Boolean,
        enableAnimScale: Boolean,
        enableRootGovernor: Boolean
    ): OptimizationReport {
        val logs = mutableListOf<String>()
        val pkg = EFootballProfiles.EFOOTBALL_PACKAGE
        val downscaleStr = String.format(Locale.US, "%.2f", profile.downscaleFactor)

        if (ShizukuShell.getStatus() != ShizukuStatus.CONNECTED) {
            logs += "⚠️ Shizuku غير متصل — تم تخطي أوامر النظام."
            if (enableDnd) {
                logs += toggleDnd(true)
            }
            return OptimizationReport(success = false, logs = logs)
        }

        // 1. Android Game Mode API
        val modeRes = ShizukuShell.run("cmd game mode ${profile.gameMode} $pkg")
        logs += formatResult("GameMode(${profile.gameMode})", modeRes.isSuccess, modeRes.stdout, modeRes.stderr)

        // 2. Game Intervention (FPS + Downscale)
        val setRes = ShizukuShell.run("cmd game set --fps ${profile.targetFps} --downscale $downscaleStr $pkg")
        logs += formatResult("GameSet(${profile.targetFps}fps, scale=$downscaleStr)", setRes.isSuccess, setRes.stdout, setRes.stderr)

        // 3. Fallback device_config game_overlay for Android 14 compatibility
        val overlayValue = "mode=2,downscaleFactor=$downscaleStr,fps=${profile.targetFps}"
        val devCfgRes = ShizukuShell.run("cmd device_config put game_overlay $pkg \"$overlayValue\"")
        logs += formatResult("DeviceConfig(game_overlay)", devCfgRes.isSuccess, devCfgRes.stdout, devCfgRes.stderr)

        // 4. Refresh rate lock
        val hz = profile.refreshRateHz.toFloat()
        val rrPeak = ShizukuShell.run("settings put system peak_refresh_rate $hz")
        val rrMin = ShizukuShell.run("settings put system min_refresh_rate $hz")
        logs += formatResult("RefreshRate(${profile.refreshRateHz}Hz)", rrPeak.isSuccess && rrMin.isSuccess, "", rrPeak.stderr)

        // 5. Optional animation scale reduction for snappier UI transitions
        if (enableAnimScale) {
            val scale = profile.animationScale
            ShizukuShell.run("settings put global window_animation_scale $scale")
            ShizukuShell.run("settings put global transition_animation_scale $scale")
            val animRes = ShizukuShell.run("settings put global animator_duration_scale $scale")
            logs += formatResult("AnimationScale(${scale}x)", animRes.isSuccess, "", animRes.stderr)
        }

        // 6. Optional background cleanup
        if (profile.killBackground) {
            val killRes = ShizukuShell.run("am kill-all")
            logs += formatResult("KillBackground(am kill-all)", killRes.isSuccess, "", killRes.stderr)
        }

        // 7. Optional Do Not Disturb
        if (enableDnd) {
            logs += toggleDnd(true)
        }

        // 8. Optional Root CPU Governor tuning
        if (enableRootGovernor) {
            if (ShizukuShell.isRootAvailable()) {
                val govCmd = "for c in /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor; do echo ${profile.cpuGovernor} > \$c; done"
                val rootRes = ShizukuShell.runRoot(govCmd)
                logs += formatResult("RootGovernor(${profile.cpuGovernor})", rootRes.isSuccess, rootRes.stdout, rootRes.stderr)
            } else {
                logs += "ℹ️ تم تفعيل خيار Root لكن الجهاز غير مروت."
            }
        }

        return OptimizationReport(success = true, logs = logs)
    }

    suspend fun restoreDefaults(): OptimizationReport {
        val logs = mutableListOf<String>()
        val pkg = EFootballProfiles.EFOOTBALL_PACKAGE

        if (ShizukuShell.getStatus() != ShizukuStatus.CONNECTED) {
            logs += "⚠️ Shizuku غير متصل — تعذرت استعادة أوامر النظام."
            return OptimizationReport(success = false, logs = logs)
        }

        val modeRes = ShizukuShell.run("cmd game mode standard $pkg")
        logs += formatResult("RestoreGameMode(standard)", modeRes.isSuccess, modeRes.stdout, modeRes.stderr)

        ShizukuShell.run("cmd game reset $pkg")
        ShizukuShell.run("cmd device_config delete game_overlay $pkg")
        logs += "✓ تم مسح قيود الرندر والـ game_overlay."

        ShizukuShell.run("settings put system peak_refresh_rate 120.0")
        ShizukuShell.run("settings put system min_refresh_rate 60.0")
        logs += "✓ تم إرجاع تردد الشاشة للوضع المتغير (60–120Hz)."

        ShizukuShell.run("settings put global window_animation_scale 1.0")
        ShizukuShell.run("settings put global transition_animation_scale 1.0")
        ShizukuShell.run("settings put global animator_duration_scale 1.0")
        logs += "✓ تم إرجاع سرعة الأنيميشن إلى 1.0x."

        logs += toggleDnd(false)

        return OptimizationReport(success = true, logs = logs)
    }

    private fun toggleDnd(enable: Boolean): String {
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (!nm.isNotificationPolicyAccessGranted) {
                "ℹ️ يحتاج وضع عدم الإزعاج لمنح صلاحية Notification Policy."
            } else {
                nm.setInterruptionFilter(
                    if (enable) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                    else NotificationManager.INTERRUPTION_FILTER_ALL
                )
                if (enable) "✓ تم تفعيل وضع عدم الإزعاج." else "✓ تم إيقاف وضع عدم الإزعاج."
            }
        } catch (t: Throwable) {
            "⚠️ تعذر تعديل عدم الإزعاج: ${t.message}"
        }
    }

    private fun formatResult(label: String, ok: Boolean, stdout: String, stderr: String): String {
        val status = if (ok) "✓" else "✗"
        val detail = listOf(stdout, stderr).filter { it.isNotBlank() }.joinToString(" | ")
        return if (detail.isBlank()) "$status $label" else "$status $label → $detail"
    }
}
