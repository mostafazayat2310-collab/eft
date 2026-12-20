package com.efturbo.optimizer.ui

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.efturbo.optimizer.core.monitor.DeviceMonitor
import com.efturbo.optimizer.core.monitor.TelemetrySnapshot
import com.efturbo.optimizer.core.optimizer.EFootballOptimizer
import com.efturbo.optimizer.core.overlay.FloatingHudService
import com.efturbo.optimizer.core.profiles.EFootballProfiles
import com.efturbo.optimizer.core.profiles.ProfileId
import com.efturbo.optimizer.core.shizuku.ShizukuShell
import com.efturbo.optimizer.core.shizuku.ShizukuStatus
import com.efturbo.optimizer.core.storage.PreferencesRepository
import com.efturbo.optimizer.core.storage.UserSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_RUNNING,
    val eFootballInstalled: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val telemetry: TelemetrySnapshot = TelemetrySnapshot(),
    val isBusy: Boolean = false,
    val isHudActive: Boolean = false,
    val statusMessage: String = "جاهز لتحسين أداء eFootball",
    val logs: List<String> = listOf("• مرحباً بك في eF-Turbo — اختر البروفايل وابدأ.")
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val monitor = DeviceMonitor(app)
    private val optimizer = EFootballOptimizer(app)
    private val prefs = PreferencesRepository(app)

    private val _state = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.settingsFlow.collect { saved ->
                _state.update { it.copy(settings = saved) }
            }
        }
        startTelemetryLoop()
        refreshSystemStatus()
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            while (true) {
                val cur = _state.value.telemetry
                val snap = monitor.readSnapshot(cur.pingMs, cur.jitterMs, cur.jankPercent)
                _state.update {
                    it.copy(
                        telemetry = snap,
                        shizukuStatus = ShizukuShell.getStatus(),
                        eFootballInstalled = optimizer.isEFootballInstalled()
                    )
                }
                delay(2000L)
            }
        }
    }

    fun refreshSystemStatus() {
        _state.update {
            it.copy(
                shizukuStatus = ShizukuShell.getStatus(),
                eFootballInstalled = optimizer.isEFootballInstalled()
            )
        }
    }

    fun requestShizukuPermission() {
        ShizukuShell.requestPermission()
        appendLog("• جاري طلب صلاحية Shizuku...")
    }

    fun selectProfile(id: ProfileId) {
        viewModelScope.launch {
            prefs.setProfile(id)
            val p = EFootballProfiles.byId(id)
            appendLog("• تم اختيار بروفايل: ${p.titleAr} (${p.refreshRateHz}Hz • Scale ${p.downscaleFactor})")
        }
    }

    fun setAutoOverlay(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoOverlay(enabled) }
    }

    fun setEnableDnd(enabled: Boolean) {
        viewModelScope.launch { prefs.setEnableDnd(enabled) }
    }

    fun setEnableAnimScale(enabled: Boolean) {
        viewModelScope.launch { prefs.setEnableAnimScale(enabled) }
    }

    fun setEnableRootGovernor(enabled: Boolean) {
        viewModelScope.launch { prefs.setEnableRootGovernor(enabled) }
    }

    fun runPingTest() {
        if (_state.value.isBusy) return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, statusMessage = "جاري قياس الشبكة...") }
            val (ping, jitter) = monitor.measurePingAndJitter(samples = 5)
            val jank = monitor.readGfxJank()
            _state.update {
                it.copy(
                    isBusy = false,
                    telemetry = it.telemetry.copy(pingMs = ping, jitterMs = jitter, jankPercent = jank),
                    statusMessage = if (ping >= 0) "متوسط البينج: ${ping}ms (Jitter: ${jitter}ms)" else "تعذر قياس البينج"
                )
            }
            appendLog(
                if (ping >= 0) "✓ اختبار الشبكة → Ping: ${ping}ms | Jitter: ${jitter}ms | Jank: $jank"
                else "✗ اختبار الشبكة فشل — تحقق من الإنترنت."
            )
        }
    }

    fun applyOnly() {
        executeProfile(launchAfter = false)
    }

    fun applyAndLaunch() {
        executeProfile(launchAfter = true)
    }

    private fun executeProfile(launchAfter: Boolean) {
        if (_state.value.isBusy) return
        val s = _state.value.settings
        val profile = EFootballProfiles.byId(s.selectedProfile)
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, statusMessage = "جاري تطبيق ${profile.titleAr}...") }
            val report = optimizer.applyProfile(
                profile = profile,
                enableDnd = s.enableDnd,
                enableAnimScale = s.enableAnimScale,
                enableRootGovernor = s.enableRootGovernor
            )
            report.logs.forEach { appendLog(it) }

            if (launchAfter) {
                if (s.autoOverlay && Settings.canDrawOverlays(app)) {
                    FloatingHudService.start(app)
                    _state.update { it.copy(isHudActive = true) }
                    appendLog("✓ تم تشغيل نافذة المراقبة العائمة (HUD).")
                }
                val launched = optimizer.launchEFootball()
                appendLog(if (launched) "✓ تم تشغيل لعبة eFootball." else "✗ لعبة eFootball غير مثبتة على الجهاز.")
            }

            _state.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (report.success) "تم تطبيق ${profile.titleAr} بنجاح" else "تم التنفيذ الجزئي — تحقق من Shizuku"
                )
            }
        }
    }

    fun restoreDefaults() {
        if (_state.value.isBusy) return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, statusMessage = "جاري استعادة الإعدادات الافتراضية...") }
            val report = optimizer.restoreDefaults()
            report.logs.forEach { appendLog(it) }
            FloatingHudService.stop(app)
            _state.update {
                it.copy(
                    isBusy = false,
                    isHudActive = false,
                    statusMessage = if (report.success) "تمت استعادة الإعدادات الافتراضية" else "تعذرت الاستعادة الكاملة"
                )
            }
        }
    }

    fun toggleHud() {
        if (!Settings.canDrawOverlays(app)) {
            appendLog("⚠️ امنح صلاحية الظهور فوق التطبيقات أولاً من الإعدادات.")
            return
        }
        if (_state.value.isHudActive) {
            FloatingHudService.stop(app)
            _state.update { it.copy(isHudActive = false) }
            appendLog("• تم إيقاف نافذة الـ HUD العائمة.")
        } else {
            FloatingHudService.start(app)
            _state.update { it.copy(isHudActive = true) }
            appendLog("✓ تم تشغيل نافذة الـ HUD العائمة.")
        }
    }

    private fun appendLog(line: String) {
        _state.update {
            it.copy(logs = (listOf(line) + it.logs).take(30))
        }
    }
}
