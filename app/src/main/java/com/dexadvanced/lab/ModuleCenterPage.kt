package com.dexadvanced.lab

import android.app.AlertDialog
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dexadvanced.bridge.ModularFeature
import com.dexadvanced.sdk.CoreServices
import com.dexadvanced.sdk.ModuleLifecycle
import com.dexadvanced.sdk.ResourceCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ModuleCenterPage(
    refreshNonce: Int,
    loadedFeatures: Map<String, ModularFeature>,
    pinnedIds: Set<String>,
    onTogglePin: (String) -> Unit,
    onOpenFeature: (String) -> Unit,
    onOpenForegroundModule: (ModuleRegistry.Spec) -> Unit,
    onPickLocalApk: (ModuleRegistry.Spec) -> Unit,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val busy = ModuleInstaller.busy(context)
    val mutationBlocked = remember(refreshNonce) { ModuleInstaller.packageMutationBlocked(context) }
    val recoveryItems = remember(refreshNonce) { CoreServices.recovery().inspectAll(context) }
    val leases = remember(refreshNonce) { ModuleRuntime.leases() }
    var catalogSnapshot by remember { mutableStateOf<ModuleCatalog.CatalogSnapshot?>(null) }
    var catalogError by remember { mutableStateOf("") }
    var recoveryStatus by remember { mutableStateOf("") }
    var recovering by remember { mutableStateOf(false) }

    LaunchedEffect(refreshNonce) {
        if (CatalogPolicy.validBuildId(BuildConfig.LAB_BUILD_ID)) {
            withContext(Dispatchers.IO) {
                runCatching { ModuleCatalog.fetchCurrentBuildCatalog(context) }
            }.onSuccess {
                catalogSnapshot = it
                catalogError = ""
            }.onFailure {
                catalogError = it.message ?: it.javaClass.simpleName
            }
        }
    }

    Page(stringResource(R.string.module_center_title), R.drawable.ic_menu) {
        Text(stringResource(R.string.module_center_subtitle), style = MaterialTheme.typography.bodyMedium)

        // Installer status & pending Android confirmation / cancellation
        Panel(stringResource(R.string.active_sessions_title)) {
            val status = InstallStatusReceiver.lastStatus(context)
            Text(status)
            val progress = ModuleInstaller.progressPercent()
            if (progress in 0..100) {
                LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
            }
            if (leases.isEmpty()) {
                Text(stringResource(R.string.active_sessions_none), style = MaterialTheme.typography.bodySmall)
            } else {
                leases.forEach { (resource, owner) ->
                    StatusLine(ResourceCatalog.describe(resource), "$resource -> $owner")
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (InstallStatusReceiver.hasConfirmation()) {
                    Button(onClick = {
                        val intent: Intent? = InstallStatusReceiver.takeConfirmation()
                        if (intent != null) {
                            runCatching { context.startActivity(intent) }
                                .onFailure { InstallStatusReceiver.report(context, it.message ?: "Error") }
                        }
                        onRefresh()
                    }) {
                        Text(stringResource(R.string.module_confirm_action))
                    }
                }
                if (ModuleInstaller.canCancel(context)) {
                    OutlinedButton(onClick = {
                        ModuleInstaller.cancelPending(context)
                        onRefresh()
                    }) {
                        Text(stringResource(R.string.module_cancel_session))
                    }
                }
                OutlinedButton(onClick = onRefresh) {
                    Text(stringResource(R.string.module_refresh_catalog))
                }
            }
            if (catalogError.isNotEmpty()) {
                Text("Catalog: $catalogError", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // System Recovery Center
        Panel(stringResource(R.string.recovery_center_title)) {
            if (recoveryItems.isEmpty()) {
                Text(stringResource(R.string.recovery_none), style = MaterialTheme.typography.bodySmall)
            } else {
                Text(stringResource(R.string.recovery_pending_warning), color = MaterialTheme.colorScheme.error)
                for (item in recoveryItems) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusLine("${item.title()} (${item.moduleId()})", item.detail())
                        Text(item.manualHint(), style = MaterialTheme.typography.bodySmall)
                        if (item.recoverableNow()) {
                            OutlinedButton(
                                enabled = !recovering,
                                onClick = {
                                    recovering = true
                                    scope.launch {
                                        val outcome = withContext(Dispatchers.IO) {
                                            CoreServices.recovery().recoverModule(context, item.moduleId())
                                        }
                                        recoveryStatus = "${outcome.moduleId()}: ${outcome.message()}"
                                        recovering = false
                                        onRefresh()
                                    }
                                },
                            ) {
                                Text(stringResource(R.string.recovery_run_one))
                            }
                        }
                    }
                }
                if (recoveryStatus.isNotEmpty()) Text(recoveryStatus, style = MaterialTheme.typography.bodySmall)
                Button(
                    enabled = !recovering,
                    onClick = {
                        recovering = true
                        scope.launch {
                            val outcomes = withContext(Dispatchers.IO) { CoreServices.recovery().recoverAll(context) }
                            recoveryStatus = outcomes.joinToString("\n") { "${it.moduleId()}: ${it.message()}" }
                            recovering = false
                            onRefresh()
                        }
                    },
                ) {
                    Text(stringResource(R.string.recovery_run_all))
                }
            }
        }

        if (mutationBlocked) {
            Text(stringResource(R.string.module_blocked_active_or_recovery), color = MaterialTheme.colorScheme.error)
        }

        // Module Catalog Cards, grouped by category with install filters.
        val visibleSpecs = ModuleRegistry.visibleSpecs()
        val availableCategories = remember(visibleSpecs) {
            ModuleCategory.entries.filter { category ->
                category == ModuleCategory.ALL ||
                    visibleSpecs.any { ModuleCategory.of(it.id) == category }
            }
        }
        var categoryName by rememberSaveable { mutableStateOf(ModuleCategory.ALL.name) }
        val activeCategory = availableCategories.firstOrNull { it.name == categoryName }
            ?: ModuleCategory.ALL

        Text(
            stringResource(R.string.module_pin_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            availableCategories.forEach { category ->
                FilterChip(
                    selected = category == activeCategory,
                    onClick = { categoryName = category.name },
                    label = { Text(stringResource(category.titleRes)) },
                )
            }
        }

        val grouped = if (activeCategory == ModuleCategory.ALL) {
            availableCategories.mapNotNull { category ->
                if (category == ModuleCategory.ALL) return@mapNotNull null
                val specs = visibleSpecs.filter { ModuleCategory.of(it.id) == category }
                if (specs.isEmpty()) null else category to specs
            }
        } else {
            listOf(activeCategory to visibleSpecs.filter { ModuleCategory.of(it.id) == activeCategory })
        }
        for ((category, specs) in grouped) {
            if (activeCategory == ModuleCategory.ALL) {
                Text(
                    stringResource(category.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            for (spec in specs) {
                val installed = ModuleRegistry.installed(context, spec)
                ModuleCard(
                    spec = spec,
                    installed = installed,
                    state = ModuleRuntime.state(spec),
                    catalogEntry = catalogSnapshot?.modules?.get(spec.id),
                    broken = installed && spec.entryClass != null && loadedFeatures[spec.id] == null,
                    pinned = spec.id in pinnedIds,
                    canStart = !spec.foregroundOnly &&
                        (spec.pluginClass != null || loadedFeatures[spec.id]?.createPlugin(context) != null),
                    busy = busy,
                    mutationBlocked = mutationBlocked,
                    onOpenFeature = onOpenFeature,
                    onOpenForegroundModule = onOpenForegroundModule,
                    onPickLocalApk = onPickLocalApk,
                    onTogglePin = onTogglePin,
                    onRefresh = onRefresh,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModuleCard(
    spec: ModuleRegistry.Spec,
    installed: Boolean,
    state: ModuleLifecycle.State,
    catalogEntry: ModuleCatalog.Entry?,
    broken: Boolean,
    pinned: Boolean,
    canStart: Boolean,
    busy: Boolean,
    mutationBlocked: Boolean,
    onOpenFeature: (String) -> Unit,
    onOpenForegroundModule: (ModuleRegistry.Spec) -> Unit,
    onPickLocalApk: (ModuleRegistry.Spec) -> Unit,
    onTogglePin: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    val badge = when {
        broken -> stringResource(R.string.module_broken_badge)
        !installed -> stringResource(R.string.module_not_installed_badge)
        state == ModuleLifecycle.State.RUNNING -> stringResource(R.string.module_running_badge)
        state == ModuleLifecycle.State.CLEANUP_REQUIRED -> stringResource(R.string.module_cleanup_badge)
        else -> stringResource(R.string.module_installed_badge)
    }
    val pinSuffix = if (installed && pinned && spec.entryClass != null) {
        " · " + stringResource(R.string.module_pinned_badge)
    } else {
        ""
    }
    val sizeText = catalogEntry?.let { formatBytes(it.size) } ?: "—"
    val versionText = catalogEntry?.version ?: BuildConfig.VERSION_NAME

    Panel("${stringResource(spec.titleRes)} · $badge$pinSuffix") {
        Text(stringResource(spec.descriptionRes), style = MaterialTheme.typography.bodySmall)
        Text(
            stringResource(R.string.module_version_size, versionText, sizeText),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val resText = if (spec.resources.isEmpty()) stringResource(R.string.module_no_resources)
        else spec.resources.joinToString(", ")
        Text(
            stringResource(R.string.module_resources_label, resText),
            style = MaterialTheme.typography.bodySmall,
        )
        val permText = if (spec.permissions.isEmpty()) stringResource(R.string.module_no_permissions)
        else spec.permissions.joinToString(", ")
        Text(
            stringResource(R.string.module_permissions_label, permText),
            style = MaterialTheme.typography.bodySmall,
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (installed) {
                if (!broken) {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            if (spec.entryClass != null) onOpenFeature(spec.id)
                            else onOpenForegroundModule(spec)
                        },
                    ) {
                        Text(stringResource(R.string.module_open))
                    }
                }
                if (canStart) {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            try {
                                if (state == ModuleLifecycle.State.STOPPED) ModuleRuntime.start(context, spec)
                                else ModuleRuntime.stop(spec)
                                InstallStatusReceiver.report(context, "${spec.title} -> ${ModuleRuntime.state(spec)}")
                            } catch (e: Throwable) {
                                InstallStatusReceiver.report(context, e.message ?: e.javaClass.simpleName)
                            }
                            onRefresh()
                        },
                    ) {
                        Text(
                            if (state == ModuleLifecycle.State.STOPPED) stringResource(R.string.module_start)
                            else stringResource(R.string.module_stop),
                        )
                    }
                }
                if (!broken && spec.entryClass != null) {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = { onTogglePin(spec.id) },
                    ) {
                        Text(
                            if (pinned) stringResource(R.string.module_unpin)
                            else stringResource(R.string.module_pin),
                        )
                    }
                }
                OutlinedButton(
                    enabled = !busy && !mutationBlocked,
                    onClick = {
                        if (!context.packageManager.canRequestPackageInstalls()) {
                            InstallStatusReceiver.report(context, context.getString(R.string.update_source_permission))
                            return@OutlinedButton
                        }
                        AlertDialog.Builder(context)
                            .setTitle(context.getString(R.string.module_confirm_remove_title, spec.title))
                            .setMessage(context.getString(R.string.module_confirm_remove_body))
                            .setNegativeButton(android.R.string.cancel, null)
                            .setPositiveButton(R.string.module_uninstall) { _, _ ->
                                ModuleInstaller.request(context, spec, null, true)
                                onRefresh()
                            }
                            .show()
                    },
                ) {
                    Text(stringResource(R.string.module_uninstall))
                }
            } else {
                OutlinedButton(
                    enabled = !busy && !mutationBlocked && CatalogPolicy.validBuildId(BuildConfig.LAB_BUILD_ID),
                    onClick = {
                        if (!context.packageManager.canRequestPackageInstalls()) {
                            InstallStatusReceiver.report(context, context.getString(R.string.update_source_permission))
                        } else {
                            ModuleInstaller.requestDownload(context, spec)
                        }
                        onRefresh()
                    },
                ) {
                    Text(stringResource(R.string.module_install_github))
                }
                OutlinedButton(
                    enabled = !busy && !mutationBlocked,
                    onClick = { onPickLocalApk(spec) },
                ) {
                    Text(stringResource(R.string.module_install_local))
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(java.util.Locale.ROOT, "%.1f KB", kb)
    return String.format(java.util.Locale.ROOT, "%.2f MB", kb / 1024.0)
}
