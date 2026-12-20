package com.efturbo.optimizer.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.efturbo.optimizer.core.profiles.EFootballProfiles
import com.efturbo.optimizer.core.profiles.GameProfile
import com.efturbo.optimizer.core.shizuku.ShizukuStatus
import com.efturbo.optimizer.ui.MainUiState
import com.efturbo.optimizer.ui.MainViewModel
import com.efturbo.optimizer.ui.theme.BgObsidian
import com.efturbo.optimizer.ui.theme.CardDark
import com.efturbo.optimizer.ui.theme.CardStroke
import com.efturbo.optimizer.ui.theme.ElectricCyan
import com.efturbo.optimizer.ui.theme.PitchGreen
import com.efturbo.optimizer.ui.theme.TextPrimary
import com.efturbo.optimizer.ui.theme.TextSecondary
import com.efturbo.optimizer.ui.theme.ThermalAmber
import com.efturbo.optimizer.ui.theme.ThermalRed

@Composable
fun MainScreen(
    state: MainUiState,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    var showSettings by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(PitchGreen.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = PitchGreen
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "eF-Turbo",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "محسّن أداء eFootball",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            IconButton(onClick = { showSettings = !showSettings }) {
                Icon(
                    imageVector = if (showSettings) Icons.Rounded.Speed else Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = if (showSettings) PitchGreen else TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (showSettings) {
            SettingsPanel(state = state, viewModel = viewModel)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // Status Card
                item {
                    StatusCard(
                        shizukuStatus = state.shizukuStatus,
                        eFootballInstalled = state.eFootballInstalled,
                        statusMessage = state.statusMessage,
                        onGrantShizuku = { viewModel.requestShizukuPermission() },
                        onRefresh = { viewModel.refreshSystemStatus() }
                    )
                }

                // Telemetry Grid
                item {
                    val tempColor = when {
                        state.telemetry.batteryTempC >= 43f -> ThermalRed
                        state.telemetry.batteryTempC >= 39f -> ThermalAmber
                        else -> PitchGreen
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Thermostat,
                            label = "حرارة البطارية",
                            value = "${state.telemetry.batteryTempC}°C",
                            accent = tempColor
                        )
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Memory,
                            label = "الرام المتاحة",
                            value = "${state.telemetry.freeRamMb} MB",
                            accent = ElectricCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val cpuText = if (state.telemetry.maxCpuMhz > 0)
                            "${state.telemetry.maxCpuMhz} MHz"
                        else "${state.telemetry.cpuCoresCount} Cores"
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Speed,
                            label = "أعلى تردد معالج",
                            value = cpuText,
                            accent = PitchGreen
                        )
                        val pingText = if (state.telemetry.pingMs >= 0)
                            "${state.telemetry.pingMs} ms"
                        else "غير مقاس"
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.NetworkCheck,
                            label = "البينج (Ping)",
                            value = pingText,
                            accent = if (state.telemetry.pingMs in 1..60) PitchGreen else ThermalAmber
                        )
                    }
                }

                // Profile Selector
                item {
                    Text(
                        text = "اختر بروفايل اللعب",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(EFootballProfiles.all) { profile ->
                            ProfileCard(
                                profile = profile,
                                selected = profile.id == state.settings.selectedProfile,
                                onClick = { viewModel.selectProfile(profile.id) }
                            )
                        }
                    }
                }

                // Primary CTA
                item {
                    Button(
                        onClick = { viewModel.applyAndLaunch() },
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchGreen,
                            contentColor = Color(0xFF03170B)
                        )
                    ) {
                        if (state.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color(0xFF03170B),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "تفعيل البروفايل وتشغيل eFootball",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }

                // Quick actions
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.applyOnly() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardStroke)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تطبيق فقط", color = TextPrimary, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { viewModel.runPingTest() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardStroke)
                        ) {
                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp), tint = PitchGreen)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("فحص الشبكة", color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (!Settings.canDrawOverlays(context)) {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                } else {
                                    viewModel.toggleHud()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardStroke)
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = ThermalAmber)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (state.isHudActive) "إيقاف HUD" else "تشغيل HUD", color = TextPrimary, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { viewModel.restoreDefaults() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardStroke)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("الافتراضي", color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                }

                // Live Command Log
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0F1A)),
                        border = BorderStroke(1.dp, CardStroke)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "سجل الأوامر الحية",
                                color = ElectricCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            state.logs.take(10).forEach { line ->
                                Text(
                                    text = line,
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    shizukuStatus: ShizukuStatus,
    eFootballInstalled: Boolean,
    statusMessage: String,
    onGrantShizuku: () -> Unit,
    onRefresh: () -> Unit
) {
    val badgeColor = when (shizukuStatus) {
        ShizukuStatus.CONNECTED -> PitchGreen
        ShizukuStatus.PERMISSION_NEEDED -> ThermalAmber
        ShizukuStatus.NOT_RUNNING -> ThermalRed
    }
    val badgeText = when (shizukuStatus) {
        ShizukuStatus.CONNECTED -> "Shizuku متصل"
        ShizukuStatus.PERMISSION_NEEDED -> "يحتاج إذن Shizuku"
        ShizukuStatus.NOT_RUNNING -> "Shizuku غير مشغّل"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(badgeColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(badgeText, color = badgeColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Text(
                    text = if (eFootballInstalled) "eFootball جاهزة ✓" else "eFootball غير مثبتة",
                    color = if (eFootballInstalled) ElectricCyan else ThermalAmber,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(statusMessage, color = TextPrimary, fontSize = 13.sp)

            if (shizukuStatus != ShizukuStatus.CONNECTED) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (shizukuStatus == ShizukuStatus.PERMISSION_NEEDED) {
                        Button(
                            onClick = onGrantShizuku,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ThermalAmber, contentColor = Color.Black)
                        ) {
                            Text("منح الصلاحية", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = onRefresh,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CardStroke)
                    ) {
                        Text("إعادة الفحص", color = TextPrimary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, CardStroke)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(label, color = TextSecondary, fontSize = 11.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun ProfileCard(
    profile: GameProfile,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (selected) PitchGreen else CardStroke
    val bgBrush = if (selected) {
        Brush.verticalGradient(listOf(PitchGreen.copy(alpha = 0.16f), CardDark))
    } else {
        Brush.verticalGradient(listOf(CardDark, CardDark))
    }
    Card(
        modifier = Modifier
            .width(190.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .background(bgBrush)
                .padding(14.dp)
        ) {
            Text(
                text = profile.titleAr,
                color = if (selected) PitchGreen else TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = profile.subtitleAr,
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "${profile.targetFps} FPS • ${profile.refreshRateHz}Hz • Scale ${(profile.downscaleFactor * 100).toInt()}%",
                color = ElectricCyan,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun SettingsPanel(
    state: MainUiState,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ToggleCard(
                title = "تشغيل نافذة المراقبة العائمة (HUD)",
                subtitle = "تُعرض تلقائياً فوق لعبة eFootball لمتابعة الفريمات والحرارة",
                checked = state.settings.autoOverlay,
                onCheckedChange = { viewModel.setAutoOverlay(it) }
            )
        }
        item {
            ToggleCard(
                title = "وضع عدم الإزعاج تلقائياً (DND)",
                subtitle = "يمنع الإشعارات المنبثقة أثناء الماتش",
                checked = state.settings.enableDnd,
                onCheckedChange = { viewModel.setEnableDnd(it) }
            )
        }
        item {
            ToggleCard(
                title = "تسريع أنيميشن النظام",
                subtitle = "تقليل window/transition scale لإحساس أسرع",
                checked = state.settings.enableAnimScale,
                onCheckedChange = { viewModel.setEnableAnimScale(it) }
            )
        }
        item {
            ToggleCard(
                title = "وضع Root الاختياري (CPU Governor)",
                subtitle = "يضبط الـ governor يدوياً لو كان الجهاز مروتاً فقط",
                checked = state.settings.enableRootGovernor,
                onCheckedChange = { viewModel.setEnableRootGovernor(it) }
            )
        }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, CardStroke)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("خطوات تشغيل Shizuku بدون روت", color = PitchGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                   Text(
                        text = "1. ثبّت تطبيق Shizuku على الموبايل.\n" +
                               "2. فعّل خيارات المطور ثم Wireless Debugging.\n" +
                               "3. اربط Shizuku وشغّله من داخله.\n" +
                               "4. ارجع لـ eF-Turbo واضغط منح الصلاحية.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 19.sp
                    )
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                            )
                        },
                        border = BorderStroke(1.dp, CardStroke),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("إعدادات الظهور فوق التطبيقات", color = ElectricCyan, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, CardStroke)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = TextSecondary, fontSize = 11.sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedTrackColor = PitchGreen)
            )
        }
    }
}
