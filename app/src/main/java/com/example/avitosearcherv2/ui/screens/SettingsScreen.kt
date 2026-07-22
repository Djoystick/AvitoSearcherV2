package com.example.avitosearcherv2.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.avitosearcherv2.BuildConfig
import com.example.avitosearcherv2.data.local.dao.SearchDao
import com.example.avitosearcherv2.ui.theme.*
import com.example.avitosearcherv2.utils.AvitoHealthChecker
import com.example.avitosearcherv2.utils.BackupManager
import com.example.avitosearcherv2.utils.OtaUpdateManager
import com.example.avitosearcherv2.worker.AvitoForegroundService
import com.example.avitosearcherv2.worker.HealthCheckWorker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(searchDao: SearchDao, onBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val sharedPrefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    var isTurboMode by remember { mutableStateOf(sharedPrefs.getBoolean("turbo_mode", false)) }
    var isWifiOnly by remember { mutableStateOf(sharedPrefs.getBoolean("wifi_only", false)) }

    // Health status
    var healthStatus by remember { mutableStateOf(AvitoHealthChecker.getLastStatus(context)) }
    var healthDesc by remember { mutableStateOf(AvitoHealthChecker.getLastIssueDescription(context)) }
    var healthChecking by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                try {
                    BackupManager.exportQueries(context, uri, searchDao.getAllQueriesFlow().first())
                    Toast.makeText(context, "✅ Поиски экспортированы", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Ошибка экспорта", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                try {
                    BackupManager.importQueries(context, uri, searchDao)
                    Toast.makeText(context, "✅ Поиски импортированы", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Ошибка импорта", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки", fontWeight = FontWeight.Bold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
            )
        },
        containerColor = BackgroundDark
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // ── HEALTH DIAGNOSTIC CARD ────────────────────────────────────────────
            SettingsSectionHeader("🩺 Диагностика парсера")
            HealthStatusCard(
                status = healthStatus,
                description = healthDesc,
                isChecking = healthChecking,
                onCheckNow = {
                    healthChecking = true
                    HealthCheckWorker.runNow(context)
                    coroutineScope.launch {
                        kotlinx.coroutines.delay(3000)
                        healthStatus = AvitoHealthChecker.getLastStatus(context)
                        healthDesc = AvitoHealthChecker.getLastIssueDescription(context)
                        healthChecking = false
                        Toast.makeText(context, "Диагностика запущена в фоне", Toast.LENGTH_SHORT).show()
                    }
                }
            )

            // ── SEARCH MODES ──────────────────────────────────────────────────────
            SettingsSectionHeader("⚡ Режим поиска")

            SettingsCard {
                SettingsToggleRow(
                    icon = Icons.Default.FlashOn,
                    title = "Турбо-режим",
                    subtitle = "Постоянный поиск раз в минуту. Быстро, но сажает батарею.",
                    checked = isTurboMode,
                    onCheckedChange = { checked ->
                        isTurboMode = checked
                        sharedPrefs.edit().putBoolean("turbo_mode", checked).apply()
                        val intent = Intent(context, AvitoForegroundService::class.java)
                        if (checked) {
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O)
                                context.startForegroundService(intent)
                            else context.startService(intent)
                        } else {
                            intent.action = "STOP"
                            context.startService(intent)
                        }
                    }
                )
                HorizontalDivider(color = SurfaceVariantDark)
                SettingsToggleRow(
                    icon = Icons.Default.Wifi,
                    title = "Только по Wi-Fi",
                    subtitle = "Стандартный режим работает только при Wi-Fi соединении.",
                    checked = isWifiOnly,
                    onCheckedChange = { checked ->
                        isWifiOnly = checked
                        sharedPrefs.edit().putBoolean("wifi_only", checked).apply()
                        com.example.avitosearcherv2.utils.WorkManagerHelper.schedulePeriodicSearch(context, checked)
                    }
                )
            }

            // ── BACKUP ────────────────────────────────────────────────────────────
            SettingsSectionHeader("💾 Резервное копирование")
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { exportLauncher.launch("avito_searches_backup.json") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark)
                    ) {
                        Icon(Icons.Default.Upload, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Экспорт", color = TextPrimary)
                    }
                    Button(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark)
                    ) {
                        Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Импорт", color = TextPrimary)
                    }
                }
            }

            // ── OTA UPDATE ────────────────────────────────────────────────────────
            SettingsSectionHeader("🔄 Обновление")
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Текущая версия", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Text(
                            "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Button(
                        onClick = { OtaUpdateManager.checkForUpdates(context, isManualCheck = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = AvitoOrange)
                    ) {
                        Text("Проверить", color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ── Reusable components ───────────────────────────────────────────────────────

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextSecondary,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = AvitoOrange, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = AvitoOrange,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = SurfaceVariantDark
            )
        )
    }
}

@Composable
private fun HealthStatusCard(
    status: AvitoHealthChecker.HealthStatus,
    description: String,
    isChecking: Boolean,
    onCheckNow: () -> Unit
) {
    val (bgColor, iconColor, icon, label) = when (status) {
        AvitoHealthChecker.HealthStatus.OK -> Quadruple(
            Color(0xFF0D2E1A), StatusActive, Icons.Default.CheckCircle, "Работает нормально"
        )
        AvitoHealthChecker.HealthStatus.WARNING -> Quadruple(
            Color(0xFF2E2200), StatusWarning, Icons.Default.Warning, "Есть предупреждения"
        )
        AvitoHealthChecker.HealthStatus.CRITICAL -> Quadruple(
            Color(0xFF2E0D0D), StatusError, Icons.Default.Error, "Критическая ошибка"
        )
        else -> Quadruple(
            SurfaceVariantDark, TextSecondary, Icons.Default.Help, "Не проверялось"
        )
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isChecking) {
                    Icon(Icons.Default.Refresh, null, tint = AvitoOrange, modifier = Modifier.size(22.dp))
                } else {
                    Icon(icon, null, tint = iconColor, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isChecking) "Проверяю..." else label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (isChecking) AvitoOrange else iconColor
                    )
                    Text(
                        text = description.take(120),
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onCheckNow,
                enabled = !isChecking,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark)
            ) {
                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp), tint = AvitoOrange)
                Spacer(Modifier.width(6.dp))
                Text("Проверить сейчас", color = TextPrimary)
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
