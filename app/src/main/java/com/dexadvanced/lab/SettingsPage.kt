package com.dexadvanced.lab

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.unit.dp
import com.dexadvanced.bridge.ModularFeature
import com.dexadvanced.sdk.CoreServices
import com.dexadvanced.shizuku.ShizukuStatus
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsPage(
    appearance: Appearance,
    shizuku: ShizukuStatus,
    permissions: PermissionSnapshot,
    displayStatus: DisplayStatus,
    loadedFeatures: Map<String, ModularFeature>,
    onAppearance: (Appearance) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onShizuku: () -> Unit,
    onRevokeShizuku: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onOpenCoreDiagnostics: () -> Unit,
    onPickLocalUpdate: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var showLog by rememberSaveable { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<LabUpdateInfo?>(null) }
    var updateStatus by remember { mutableStateOf("") }
    var checkingUpdate by remember { mutableStateOf(false) }
    val upgradePrefs = remember { context.getSharedPreferences("lab_upgrade", Context.MODE_PRIVATE) }
    var upgradeMarker by remember { mutableStateOf(upgradePrefs.getString("marker", null)) }
    val signerDigest = remember {
        runCatching { ModuleCatalog.installedSigner(context) }.getOrElse { "Unavailable" }
    }

    Page(stringResource(R.string.nav_settings), R.drawable.ic_settings) {
        HoverTooltip(stringResource(R.string.tip_settings_language)) {
            Panel(stringResource(R.string.app_language)) {
                val selected = AppLanguage.current(context)
                Choices(AppLanguage.entries, selected, { it.nativeName }) {
                    if (it != selected) onLanguage(it)
                }
            }
        }

        // Synchronized Host + Splits Update Manager
        Panel(stringResource(R.string.lab_update_title)) {
            StatusLine(
                stringResource(R.string.current_version),
                stringResource(R.string.lab_version_info, 1, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
            )
            Text(stringResource(R.string.lab_signing_sha, signerDigest), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.lab_update_hint), style = MaterialTheme.typography.bodySmall)
            if (updateStatus.isNotEmpty()) Text(updateStatus)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = !checkingUpdate,
                    onClick = {
                        checkingUpdate = true
                        updateStatus = context.getString(R.string.update_checking)
                        LabUpdateManager.checkLatest(context) { result ->
                            checkingUpdate = false
                            result.onSuccess {
                                updateInfo = it
                                updateStatus = it.message
                            }.onFailure {
                                updateStatus = it.message ?: it.javaClass.simpleName
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.lab_update_check_catalog))
                }
                val info = updateInfo
                if (info != null && info.available) {
                    Button(
                        enabled = !ModuleInstaller.packageMutationBlocked(context),
                        onClick = {
                            LabUpdateManager.installPairedFromCatalog(context, info) { msg ->
                                updateStatus = msg
                            }
                        },
                    ) {
                        Text(stringResource(R.string.lab_update_install_paired))
                    }
                }
                OutlinedButton(
                    enabled = !ModuleInstaller.packageMutationBlocked(context),
                    onClick = onPickLocalUpdate,
                ) {
                    Text(stringResource(R.string.lab_update_local_bundle))
                }
            }
            StatusLine(stringResource(R.string.lab_upgrade_marker), upgradeMarker ?: "Not created")
            OutlinedButton(
                enabled = upgradeMarker == null,
                onClick = {
                    val created = UUID.randomUUID().toString()
                    upgradePrefs.edit().putString("marker", created).apply()
                    upgradeMarker = created
                },
            ) {
                Text(stringResource(R.string.lab_create_marker))
            }
        }

        // Shizuku
        HoverTooltip(stringResource(R.string.tip_settings_shizuku)) {
            Panel("Shizuku") {
                Text(shizuku.getLabel(context))
                if (shizuku == ShizukuStatus.READY) {
                    Text(stringResource(R.string.revoke_shizuku_hint), style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onRevokeShizuku) { Text(stringResource(R.string.revoke_shizuku)) }
                } else {
                    OutlinedButton(onShizuku) { Text(stringResource(R.string.manage_shizuku)) }
                }
                OutlinedButton(onOpenCoreDiagnostics) { Text(stringResource(R.string.lab_diagnostics_core)) }
            }
        }

        // Permission Manager
        Panel(stringResource(R.string.permissions_title)) {
            val granted = stringResource(R.string.permissions_granted)
            val missing = stringResource(R.string.permissions_missing)
            StatusLine(stringResource(R.string.permissions_notifications), if (permissions.notifications) granted else missing)
            StatusLine(stringResource(R.string.permissions_install_packages), if (permissions.installPackages) granted else missing)
            StatusLine(stringResource(R.string.permissions_overlay), if (permissions.overlay) granted else missing)
            StatusLine(stringResource(R.string.permissions_bluetooth), if (permissions.bluetoothConnect) granted else missing)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { activity?.let(PermissionManager::openNotificationSettings) }) {
                    Text(stringResource(R.string.notifications_settings))
                }
                OutlinedButton(onClick = { activity?.let(PermissionManager::openInstallPackagesSettings) }) {
                    Text(stringResource(R.string.permissions_install_packages))
                }
                OutlinedButton(onClick = { activity?.let(PermissionManager::openOverlaySettings) }) {
                    Text(stringResource(R.string.permissions_overlay))
                }
                if (Build.VERSION.SDK_INT >= 33 &&
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    OutlinedButton(onClick = {
                        activity?.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 910)
                    }) {
                        Text(stringResource(R.string.permissions_open_settings))
                    }
                }
            }
        }

        PairedPanels(
            first = {
                HoverTooltip(stringResource(R.string.tip_settings_theme)) {
                    Panel(stringResource(R.string.appearance)) {
                        Choices(AppTheme.entries, appearance.theme, { stringResource(it.labelRes) }) {
                            onAppearance(appearance.copy(theme = it))
                        }
                    }
                }
            },
            second = {
                HoverTooltip(stringResource(R.string.tip_settings_menu)) {
                    Panel(stringResource(R.string.menu_position)) {
                        Choices(MenuPosition.entries, appearance.menu, { stringResource(it.labelRes) }) {
                            onAppearance(appearance.copy(menu = it))
                        }
                    }
                }
            },
        )

        Panel(stringResource(R.string.hover_tooltips_title)) {
            Row(
                Modifier.fillMaxWidth()
                    .toggleable(
                        value = appearance.hoverTooltips,
                        role = Role.Switch,
                        onValueChange = { enabled -> onAppearance(appearance.copy(hoverTooltips = enabled)) },
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.hover_tooltips_toggle), Modifier.weight(1f))
                Switch(checked = appearance.hoverTooltips, onCheckedChange = null)
            }
            Text(stringResource(R.string.hover_tooltips_hint), style = MaterialTheme.typography.bodySmall)
        }

        HoverTooltip(stringResource(R.string.tip_settings_backup)) {
            Panel(stringResource(R.string.backup_restore)) {
                Text(stringResource(R.string.backup_hint))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onExport) { Text(stringResource(R.string.backup_export)) }
                    OutlinedButton(onImport) { Text(stringResource(R.string.backup_import)) }
                }
            }
        }

        Panel(stringResource(R.string.bug_report_title)) {
            BugReportContent {
                analyzeLabBugReport(context, shizuku, displayStatus.external.size, loadedFeatures.values.toList())
            }
        }

        Panel(stringResource(R.string.activity_log)) {
            HoverTooltip(stringResource(R.string.tip_settings_log)) {
                TextButton({ showLog = !showLog }) {
                    Text(stringResource(if (showLog) R.string.hide_log else R.string.show_log))
                }
            }
            if (showLog) {
                val recovery = CoreServices.recovery().inspectAll(context)
                val featureLogs = loadedFeatures.values.associate { feature ->
                    feature.id to runCatching { feature.recentActivityLogs(context) }.getOrDefault(emptyList())
                }.filterValues { it.isNotEmpty() }
                if (recovery.isEmpty() && featureLogs.isEmpty()) {
                    Text(stringResource(R.string.empty_log))
                }
                if (recovery.isNotEmpty()) {
                    Text(stringResource(R.string.recovery_center_title), style = MaterialTheme.typography.labelLarge)
                    recovery.forEach { Text("${it.moduleId()}: ${it.detail()}", style = MaterialTheme.typography.bodySmall) }
                }
                featureLogs.forEach { (id, entries) ->
                    Text(id, style = MaterialTheme.typography.labelLarge)
                    entries.takeLast(30).asReversed().forEach {
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
