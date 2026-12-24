package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Help
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalNabdhStrings
import com.example.core.UiState
import com.example.ui.components.NabdhAvatar
import com.example.ui.components.QrCodeMatrix
import com.example.ui.components.formatShortDate
import com.example.ui.viewmodel.NabdhViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: NabdhViewModel,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalNabdhStrings.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val blockedState by viewModel.blockedState.collectAsStateWithLifecycle()
    val devicesState by viewModel.devicesState.collectAsStateWithLifecycle()
    val scheduledState by viewModel.scheduledState.collectAsStateWithLifecycle()
    val backupsState by viewModel.backupsState.collectAsStateWithLifecycle()
    val account = (accountState as? UiState.Success)?.data

    var showProfileQr by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showLinkDeviceDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.settingsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profile Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NabdhAvatar(name = account?.displayName ?: "N", size = 58.dp, isOnline = true)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account?.displayName ?: strings.appName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "@${account?.username.orEmpty().ifBlank { "nabdh" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            account?.about?.takeIf { it.isNotBlank() }?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        IconButton(
                            onClick = { showProfileQr = true },
                            modifier = Modifier.testTag("profile_qr_button")
                        ) {
                            Icon(
                                Icons.Rounded.QrCode2,
                                contentDescription = "QR",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Appearance & Language
            item {
                SettingsSectionCard(icon = Icons.Rounded.Palette, title = "${strings.themeLabel} & ${strings.languageLabel}") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.language == "ar",
                            onClick = { viewModel.setLanguage("ar") },
                            label = { Text("العربية (RTL)") },
                            modifier = Modifier.testTag("lang_ar_chip")
                        )
                        FilterChip(
                            selected = prefs.language == "en",
                            onClick = { viewModel.setLanguage("en") },
                            label = { Text("English (LTR)") },
                            modifier = Modifier.testTag("lang_en_chip")
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "system" to if (strings.isRtl) "النظام" else "System",
                            "light" to if (strings.isRtl) "فاتح" else "Light",
                            "dark" to if (strings.isRtl) "داكن" else "Dark"
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("theme_${mode}_chip")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (strings.isRtl) "حجم الخط: ${(prefs.fontScaleMultiplier * 100).toInt()}%" else "Font scale: ${(prefs.fontScaleMultiplier * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = prefs.fontScaleMultiplier,
                        onValueChange = { viewModel.setFontScale(it) },
                        valueRange = 0.85f..1.3f
                    )
                }
            }

            // Privacy
            item {
                SettingsSectionCard(icon = Icons.Rounded.Lock, title = strings.privacyTitle) {
                    PrivacyOptionRow(
                        label = if (strings.isRtl) "آخر ظهور" else "Last seen",
                        selected = account?.privacyLastSeen ?: "contacts",
                        isRtl = strings.isRtl,
                        onSelect = { viewModel.updatePrivacyOption("privacyLastSeen", it) }
                    )
                    PrivacyOptionRow(
                        label = if (strings.isRtl) "الصورة الشخصية" else "Profile photo",
                        selected = account?.privacyPhoto ?: "everyone",
                        isRtl = strings.isRtl,
                        onSelect = { viewModel.updatePrivacyOption("privacyPhoto", it) }
                    )
                    SettingsToggleRow(
                        label = if (strings.isRtl) "مؤشرات قراءة الرسائل" else "Read receipts",
                        checked = account?.readReceipts ?: true,
                        onCheckedChange = { viewModel.updatePreferenceToggle("readReceipts", it) }
                    )
                    val blocked = (blockedState as? UiState.Success)?.data.orEmpty()
                    if (blocked.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (strings.isRtl) "المستخدمون المحظورون (${blocked.size})" else "Blocked (${blocked.size})",
                            style = MaterialTheme.typography.labelMedium
                        )
                        blocked.forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(entry.blockedUid.take(12), style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { viewModel.unblockUser(entry.blockedUid) }) {
                                    Text(if (strings.isRtl) "إلغاء الحظر" else "Unblock")
                                }
                            }
                        }
                    }
                }
            }

            // Security
            item {
                SettingsSectionCard(icon = Icons.Rounded.Security, title = strings.securityTitle) {
                    Text(
                        text = strings.e2eeBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SettingsToggleRow(
                        label = if (strings.isRtl) "قفل الدردشات" else "Chat lock",
                        checked = prefs.chatLockEnabled,
                        onCheckedChange = { viewModel.updatePreferenceToggle("chatLockEnabled", it) }
                    )
                    SettingsToggleRow(
                        label = if (strings.isRtl) "التحقق بخطوتين (تفضيل)" else "Two-step preference",
                        checked = account?.twoStepEnabled ?: false,
                        onCheckedChange = { viewModel.updatePreferenceToggle("twoStepEnabled", it) }
                    )
                }
            }

            // AI, Chats & Notifications
            item {
                SettingsSectionCard(icon = Icons.Rounded.AutoAwesome, title = "${strings.chatsSettingsTitle} & ${strings.aiAssistantName}") {
                    SettingsToggleRow(
                        label = if (strings.isRtl) "ذاكرة مساعد نبض الذكي" else "Nabdh AI memory",
                        checked = prefs.aiMemoryEnabled,
                        onCheckedChange = { viewModel.updatePreferenceToggle("aiMemoryEnabled", it) }
                    )
                    SettingsToggleRow(
                        label = if (strings.isRtl) "زر الإدخال للإرسال" else "Enter key to send",
                        checked = prefs.enterToSend,
                        onCheckedChange = { viewModel.updatePreferenceToggle("enterToSend", it) }
                    )
                    SettingsToggleRow(
                        label = if (strings.isRtl) "التنزيل التلقائي عبر Wi-Fi فقط" else "Auto-download on Wi-Fi only",
                        checked = prefs.autoDownloadWifiOnly,
                        onCheckedChange = { viewModel.updatePreferenceToggle("autoDownloadWifiOnly", it) }
                    )
                }
            }

            item {
                SettingsSectionCard(icon = Icons.Rounded.Notifications, title = strings.notificationsTitle) {
                    SettingsToggleRow(
                        label = if (strings.isRtl) "تفعيل الإشعارات" else "Enable notifications",
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = { viewModel.updatePreferenceToggle("notificationsEnabled", it) }
                    )
                    SettingsToggleRow(
                        label = if (strings.isRtl) "كتم منشن @all" else "Mute @all mentions",
                        checked = prefs.muteAllMentions,
                        onCheckedChange = { viewModel.updatePreferenceToggle("muteAllMentions", it) }
                    )
                }
            }

            // Linked Devices
            item {
                val devices = (devicesState as? UiState.Success)?.data.orEmpty()
                SettingsSectionCard(icon = Icons.Rounded.Devices, title = strings.linkedDevicesTitle) {
                    devices.forEach { d ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(d.deviceName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("${d.platform} • ${d.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (d.status == "ACTIVE") {
                                TextButton(onClick = { viewModel.revokeDevice(d.id) }) {
                                    Text(if (strings.isRtl) "فصل" else "Revoke")
                                }
                            }
                        }
                    }
                    OutlinedButton(onClick = { showLinkDeviceDialog = true }) {
                        Text(if (strings.isRtl) "ربط جهاز جديد" else "Link new device")
                    }
                }
            }

            // Scheduled Messages
            item {
                val scheduled = (scheduledState as? UiState.Success)?.data.orEmpty()
                SettingsSectionCard(icon = Icons.Rounded.Schedule, title = "${strings.scheduledTitle} (${scheduled.size})") {
                    if (scheduled.isEmpty()) {
                        Text(
                            text = if (strings.isRtl) "لا توجد رسائل مجدولة حالياً." else "No scheduled messages.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        scheduled.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.conversationTitle, style = MaterialTheme.typography.labelMedium)
                                    Text(item.text, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    Text(formatShortDate(item.sendAtEpochMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { viewModel.deleteScheduled(item.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete)
                                }
                            }
                        }
                    }
                }
            }

            // Storage & Encrypted Backup
            item {
                val backups = (backupsState as? UiState.Success)?.data.orEmpty()
                SettingsSectionCard(icon = Icons.Rounded.Backup, title = strings.storageBackupTitle) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.createBackup() },
                            modifier = Modifier.testTag("create_backup_button")
                        ) {
                            Text(if (strings.isRtl) "نسخ احتياطي الآن" else "Back up now")
                        }
                        OutlinedButton(onClick = { viewModel.clearCache() }) {
                            Text(if (strings.isRtl) "مسح الكاش" else "Clear cache")
                        }
                    }
                    backups.take(3).forEach { b ->
                        Text(
                            text = "• ${b.label} (${b.itemCount} chats • ${b.sizeBytes / 1024} KB)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Help & Sign out
            item {
                SettingsSectionCard(icon = Icons.Rounded.Help, title = strings.helpTitle) {
                    OutlinedButton(onClick = { showReportDialog = true }) {
                        Text(if (strings.isRtl) "الإبلاغ عن مشكلة أو محتوى" else "Report a problem")
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.signOut)
                    }
                }
            }
        }
    }

    if (showProfileQr) {
        AlertDialog(
            onDismissRequest = { showProfileQr = false },
            title = { Text(account?.displayName ?: strings.appName) },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    QrCodeMatrix(seedText = "nabdh://user/${account?.username ?: viewModel.currentUserId}")
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("@${account?.username ?: "nabdh"}", style = MaterialTheme.typography.titleMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { showProfileQr = false }) { Text(strings.save) }
            }
        )
    }

    if (showLinkDeviceDialog) {
        var name by remember { mutableStateOf("") }
        var platform by remember { mutableStateOf("Web") }
        AlertDialog(
            onDismissRequest = { showLinkDeviceDialog = false },
            title = { Text(if (strings.isRtl) "ربط جهاز" else "Link device") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (strings.isRtl) "اسم الجهاز" else "Device name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Web", "Desktop", "Tablet").forEach { p ->
                            FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.linkDevice(name.trim(), platform)
                        showLinkDeviceDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showLinkDeviceDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showReportDialog) {
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(strings.report) },
            text = {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (strings.isRtl) "وصف المشكلة" else "Describe the issue") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (notes.isNotBlank()) {
                        viewModel.submitReport("APP", viewModel.currentUserId, "USER_FEEDBACK", notes.trim())
                        showReportDialog = false
                    }
                }) { Text(strings.send) }
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PrivacyOptionRow(
    label: String,
    selected: String,
    isRtl: Boolean,
    onSelect: (String) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "everyone" to if (isRtl) "الجميع" else "Everyone",
                "contacts" to if (isRtl) "جهات الاتصال" else "Contacts",
                "nobody" to if (isRtl) "لا أحد" else "Nobody"
            ).forEach { (key, text) ->
                FilterChip(
                    selected = selected == key,
                    onClick = { onSelect(key) },
                    label = { Text(text, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}
