package com.dexadvanced.lab.bypass

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.chargingdisplay.test.BatteryProtectionStatus
import com.chargingdisplay.test.ChargingFeature
import com.chargingdisplay.test.ChargingPanel
import com.chargingdisplay.test.LogEntry
import com.chargingdisplay.test.R
import com.dexadvanced.bridge.HostContext
import com.dexadvanced.bridge.ModularFeature
import com.dexadvanced.bridge.OverviewCardState
import com.dexadvanced.bridge.OverviewItem
import com.dexadvanced.lab.R as AppR
import com.dexadvanced.sdk.ModulePlugin
import com.dexadvanced.sdk.ResourceCatalog
import com.dexadvanced.shizuku.ShizukuStatus
import org.json.JSONObject

class BypassFeatureEntry : ModularFeature {
    override val id: String = "bypass"
    private var panel: ChargingPanel? = null

    override fun createPlugin(context: Context): ModulePlugin {
        val feature = ChargingFeature.from(context)
        return object : ModulePlugin {
            override fun id() = "bypass"
            override fun apiVersion() = ModulePlugin.API_VERSION
            override fun requiredResources() = setOf(ResourceCatalog.POWER_BATTERY_PROTECTION)
            override fun start() {
                // Protection is started explicitly from UI / wired display trigger, never silently.
            }
            override fun stop() {
                check(!feature.status.value.running && !feature.status.value.restorePending) {
                    "Battery protection session is active or awaiting restore"
                }
            }
        }
    }

    override fun handlesIntent(intent: Intent): Boolean =
        intent.getBooleanExtra(ChargingFeature.OPEN_CHARGING, false)

    override fun onHostCreate(host: HostContext, savedInstanceState: Bundle?) {
        ChargingFeature.from(host.activity).observeCoreDisplayState()
        panel = ChargingPanel(host.activity)
    }

    override fun onHostStart(host: HostContext) {
        ChargingFeature.from(host.activity).observeCoreDisplayState()
    }

    override fun onHostResume(host: HostContext) {
        val feature = ChargingFeature.from(host.activity)
        feature.refreshFromDisplays()
        feature.onWiredDisplayStatus(host.activity)
    }

    override fun onShizukuChanged(context: Context, status: ShizukuStatus) {
        // Triggered on host resume / display updates when host activity is started.
    }

    override fun onDisplaysChanged(context: Context) {
        ChargingFeature.from(context).refreshFromDisplays()
    }

    @Composable
    override fun buildOverviewCard(host: HostContext, shizuku: ShizukuStatus): OverviewCardState {
        val feature = ChargingFeature.from(host.activity)
        val protection by feature.status.collectAsState()
        val lines = buildList {
            add(OverviewItem(stringResource(AppR.string.nav_charging), protection.sessionLabel(), stringResource(AppR.string.tip_overview_protection)))
            protection.appliedLimit?.let {
                add(OverviewItem(stringResource(AppR.string.verified_limit), "$it%", stringResource(AppR.string.tip_overview_protection)))
            }
        }
        return OverviewCardState(
            title = stringResource(AppR.string.nav_charging),
            lines = lines,
            primaryActionLabel = if (protection.running || protection.restorePending) {
                stringResource(AppR.string.restore_charging)
            } else {
                stringResource(AppR.string.enable_protection)
            },
            primaryActionEnabled = !protection.stopping,
            primaryActionTooltip = stringResource(AppR.string.tip_overview_protection),
            onPrimaryAction = { feature.toggleProtection(host.activity) },
            openPageLabel = stringResource(AppR.string.nav_charging),
        )
    }

    @Composable
    override fun ComposeContent(
        host: HostContext,
        shizuku: ShizukuStatus,
        dark: Boolean,
        primaryColor: Int,
        onPrimaryColor: Int,
        surfaceColor: Int,
        iconRes: Int,
        tooltip: @Composable (String, @Composable () -> Unit) -> Unit,
        heading: @Composable () -> Unit,
    ) {
        val currentPanel = panel ?: ChargingPanel(host.activity).also { panel = it }
        currentPanel.Content(tooltip = tooltip, heading = heading) { enabled ->
            val feature = ChargingFeature.from(host.activity)
            feature.applySettings(feature.settings.value.copy(autoWithWiredDisplay = enabled))
            feature.onWiredDisplayStatus(host.activity)
        }
    }

    override fun exportBackup(context: Context): JSONObject =
        ChargingFeature.from(context).exportConfig()

    override fun prepareRestore(context: Context, data: JSONObject): Runnable {
        val feature = ChargingFeature.from(context)
        val restored = feature.prepareRestore(data)
        return Runnable { feature.applySettings(restored) }
    }

    override fun collectDiagnostics(context: Context): List<String> {
        val feature = ChargingFeature.from(context)
        val protection = feature.status.value
        val logs = feature.logs.value
        return buildList {
            if (protection.restorePending && !protection.running && !protection.stopping) {
                add("${context.getString(AppR.string.nav_charging)} — ${context.getString(AppR.string.bug_charging_restore)}")
            }
            val latest = logs.associateBy(LogEntry::scope).values
            if (latest.any(LogEntry::isFailure)) {
                add("${context.getString(AppR.string.nav_charging)} — ${context.getString(AppR.string.bug_charging_failed)}")
            }
        }
    }

    override fun recentActivityLogs(context: Context): List<String> =
        ChargingFeature.from(context).logs.value.map(LogEntry::toString)

    override fun onHostDestroy() {
        panel = null
    }
}

@Composable
private fun BatteryProtectionStatus.sessionLabel(): String = when {
    stopping -> stringResource(AppR.string.charging_restoring)
    running -> requestedLimit?.let { stringResource(AppR.string.charging_monitoring_limit, it) }
        ?: stringResource(AppR.string.charging_monitoring)
    restorePending -> stringResource(AppR.string.charging_restore_pending)
    else -> stringResource(AppR.string.charging_monitoring_off)
}
