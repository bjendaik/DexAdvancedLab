package com.dexadvanced.lab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dexadvanced.bridge.HostContext
import com.dexadvanced.bridge.ModularFeature
import com.dexadvanced.sdk.CoreServices
import com.dexadvanced.sdk.ModuleLifecycle
import com.dexadvanced.shizuku.ShizukuStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun OverviewPage(
    host: HostContext,
    displayStatus: DisplayStatus,
    battery: BatteryStatus,
    shizuku: ShizukuStatus,
    installedSpecs: List<ModuleRegistry.Spec>,
    loadedFeatures: Map<String, ModularFeature>,
    onShizuku: () -> Unit,
    onOpenFeature: (String) -> Unit,
    onOpenForegroundModule: (ModuleRegistry.Spec) -> Unit,
    onOpenModuleCenter: () -> Unit,
    onRefresh: () -> Unit,
    refreshNonce: Int,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val unknown = stringResource(R.string.unknown_status)
    val recoveryItems = remember(refreshNonce, shizuku) { CoreServices.recovery().inspectAll(context) }
    var recoveryMessage by remember { mutableStateOf("") }
    var recovering by remember { mutableStateOf(false) }

    Page(stringResource(R.string.nav_overview), R.drawable.ic_dashboard) {
        if (recoveryItems.isNotEmpty()) {
            Panel(stringResource(R.string.recovery_center_title)) {
                Text(stringResource(R.string.recovery_pending_warning), color = MaterialTheme.colorScheme.error)
                for (item in recoveryItems) {
                    StatusLine("${item.title()} (${item.moduleId()})", item.detail())
                    Text(item.manualHint(), style = MaterialTheme.typography.bodySmall)
                }
                if (recoveryMessage.isNotEmpty()) {
                    Text(recoveryMessage, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    enabled = !recovering,
                    onClick = {
                        recovering = true
                        scope.launch {
                            val outcomes = withContext(Dispatchers.IO) { CoreServices.recovery().recoverAll(context) }
                            recoveryMessage = outcomes.joinToString("\n") { "${it.moduleId()}: ${it.message()}" }
                            recovering = false
                            onRefresh()
                        }
                    },
                ) {
                    Text(stringResource(R.string.recovery_run_all))
                }
            }
        }

        PairedPanels(
            first = {
                Panel(stringResource(R.string.nav_display)) {
                    StatusLine(
                        stringResource(R.string.phone_display),
                        displayStatus.phone?.refreshLabel ?: unknown,
                        stringResource(R.string.tip_overview_phone),
                    )
                    if (displayStatus.external.isEmpty()) {
                        StatusLine(
                            stringResource(R.string.external_display),
                            unknown,
                            stringResource(R.string.tip_overview_external),
                        )
                    } else {
                        displayStatus.external.forEach { external ->
                            StatusLine(
                                "${external.name} · #${external.id}",
                                "${external.resolution} · ${external.refreshLabel ?: unknown}",
                                stringResource(R.string.tip_overview_external),
                            )
                        }
                    }
                }
            },
            second = {
                Panel(stringResource(R.string.battery_charging)) {
                    StatusLine(
                        stringResource(R.string.battery_level),
                        battery.percentLabel ?: unknown,
                        stringResource(R.string.tip_overview_battery),
                    )
                    StatusLine(
                        stringResource(R.string.charging_status),
                        stringResource(battery.state),
                        stringResource(R.string.tip_overview_battery),
                    )
                }
            },
        )

        HoverTooltip(stringResource(R.string.tip_overview_shizuku)) {
            Panel("Shizuku") {
                Text(shizuku.getLabel(context))
                val actionLabel = when (shizuku) {
                    ShizukuStatus.READY -> null
                    ShizukuStatus.PERMISSION_NEEDED -> R.string.grant_shizuku
                    else -> R.string.setup_shizuku
                }
                if (actionLabel != null) {
                    OutlinedButton(onShizuku) { Text(stringResource(actionLabel)) }
                }
            }
        }

        val visibleSpecs = ModuleRegistry.visibleSpecs()
        val runningCount = visibleSpecs.count { ModuleRuntime.state(it) == ModuleLifecycle.State.RUNNING }
        Panel(stringResource(R.string.nav_modules)) {
            Text(stringResource(R.string.overview_installed_summary, installedSpecs.size, visibleSpecs.size, runningCount))
            if (installedSpecs.isEmpty()) {
                Text(stringResource(R.string.overview_no_modules), style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onOpenModuleCenter) { Text(stringResource(R.string.overview_open_modules)) }
            }
        }

        // Only installed & supported modules appear in Overview.
        for (spec in installedSpecs) {
            val feature = loadedFeatures[spec.id]
            if (feature != null && feature.isSupported(context)) {
                val card = feature.buildOverviewCard(host, shizuku)
                if (card != null) {
                    Panel(card.title) {
                        for (line in card.lines) {
                            StatusLine(line.label, line.value, line.tooltip)
                        }
                        card.statusText?.let { Text(it) }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val primaryAction = card.onPrimaryAction
                            val primaryLabel = card.primaryActionLabel
                            if (primaryAction != null && primaryLabel != null) {
                                val btn: @Composable () -> Unit = {
                                    OutlinedButton(onClick = primaryAction, enabled = card.primaryActionEnabled) {
                                        Text(primaryLabel)
                                    }
                                }
                                val tip = card.primaryActionTooltip
                                if (tip != null) HoverTooltip(tip) { btn() } else btn()
                            }
                            card.openPageLabel?.let { openLabel ->
                                OutlinedButton(onClick = { onOpenFeature(spec.id) }) {
                                    Text(openLabel)
                                }
                            }
                        }
                    }
                }
            } else if (spec.activityClass != null) {
                Panel(stringResource(spec.titleRes)) {
                    Text(stringResource(spec.descriptionRes), style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { onOpenForegroundModule(spec) }) {
                        Text(stringResource(R.string.module_open))
                    }
                }
            }
        }
    }
}
