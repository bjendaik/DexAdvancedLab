package com.dexadvanced.lab.multimonitor

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.dexadvanced.bridge.HostContext
import com.dexadvanced.bridge.ModularFeature
import com.dexadvanced.bridge.OverviewCardState
import com.dexadvanced.bridge.OverviewItem
import com.dexadvanced.lab.R as AppR
import com.dexadvanced.multimonitor.MultiMonitorClient
import com.dexadvanced.multimonitor.MultiMonitorPage
import com.dexadvanced.multimonitor.R
import com.dexadvanced.multimonitor.multiMonitorOverviewStatus
import com.dexadvanced.multimonitor.readMultiMonitorProblems
import com.dexadvanced.multimonitor.syncMultiMonitor
import com.dexadvanced.sdk.CoreServices
import com.dexadvanced.sdk.ModulePlugin
import com.dexadvanced.sdk.RecoveryRegistry
import com.dexadvanced.sdk.ResourceCatalog
import com.dexadvanced.shizuku.ShizukuAccess
import com.dexadvanced.shizuku.ShizukuStatus

class MultiMonitorFeatureEntry : ModularFeature, RecoveryRegistry.Provider {
    override val id: String = "multimonitor"

    override fun moduleId(): String = id

    override fun createPlugin(context: Context): ModulePlugin {
        CoreServices.recovery().register(this)
        return object : ModulePlugin {
            override fun id() = "multimonitor"
            override fun apiVersion() = ModulePlugin.API_VERSION
            override fun requiredResources() = setOf(
                ResourceCatalog.DISPLAY_WIRELESS_MIRACAST,
                ResourceCatalog.DISPLAY_POINTER_LAYOUT,
            )
            override fun start() {
                syncMultiMonitor(context.applicationContext, ShizukuAccess.status())
            }
            override fun stop() {
                runCatching {
                    MultiMonitorClient.service.value?.restoreWirelessDisplay()
                }
                CoreServices.resources().release(id)
                MultiMonitorClient.unavailable()
            }
        }
    }

    override fun onHostCreate(host: HostContext, savedInstanceState: Bundle?) {
        CoreServices.recovery().register(this)
        syncMultiMonitor(host.activity, ShizukuAccess.status())
    }

    override fun onShizukuChanged(context: Context, status: ShizukuStatus) {
        syncMultiMonitor(context, status)
    }

    override fun inspect(context: Any?): List<RecoveryRegistry.Item> {
        val service = MultiMonitorClient.service.value ?: return emptyList()
        val snap = runCatching { service.snapshot() }.getOrNull() ?: return emptyList()
        val canRetry = snap.getBoolean("canRetryRestore", false)
        val recError = snap.getString("recoveryError").orEmpty()
        if (!canRetry && recError.isEmpty()) return emptyList()
        return listOf(
            RecoveryRegistry.Item(
                "multimonitor.wireless_display",
                id,
                "Wireless Display (wifi_display_on)",
                recError.ifEmpty { "Wireless Display setting was left modified after disconnection." },
                true,
                ShizukuAccess.status() == ShizukuStatus.READY,
                false,
                "Toggle Wireless Display off in Android Settings if Shizuku recovery is unavailable.",
            ),
        )
    }

    override fun recover(context: Any?): String {
        val service = MultiMonitorClient.service.value
            ?: throw IllegalStateException("MultiMonitor Shizuku service is not bound.")
        service.restoreWirelessDisplay()
        CoreServices.resources().release(id)
        return "Requested Wireless Display restoration."
    }

    @Composable
    override fun buildOverviewCard(host: HostContext, shizuku: ShizukuStatus): OverviewCardState {
        val context = LocalContext.current
        LaunchedEffect(shizuku) { syncMultiMonitor(context, shizuku) }
        val dm = context.getSystemService(DisplayManager::class.java)
        val externalIds = dm?.displays
            ?.filter { it.displayId != Display.DEFAULT_DISPLAY }
            ?.map { it.displayId }
            ?.toSet()
            ?: emptySet()
        val status = multiMonitorOverviewStatus(shizuku, externalIds)
        return OverviewCardState(
            title = stringResource(AppR.string.nav_multi_monitor),
            lines = listOf(
                OverviewItem(stringResource(R.string.mm_wireless), status),
            ),
            openPageLabel = stringResource(AppR.string.open_multi_monitor),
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
        MultiMonitorPage(shizuku = shizuku, tooltip = tooltip, heading = heading)
    }

    override fun collectDiagnostics(context: Context): List<String> {
        val problems = readMultiMonitorProblems()
        if (problems.isEmpty()) return emptyList()
        return problems.map { problem ->
            val msg = context.getString(problem.message)
            val suffix = problem.samsungReason?.let {
                " (" + context.getString(AppR.string.bug_samsung_reason, it) + ")"
            }.orEmpty()
            "${context.getString(AppR.string.nav_multi_monitor)} — $msg$suffix"
        }
    }
}
