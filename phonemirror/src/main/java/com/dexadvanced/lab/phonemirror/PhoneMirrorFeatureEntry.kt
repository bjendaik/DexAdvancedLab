package com.dexadvanced.lab.phonemirror

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dexadvanced.bridge.BridgeRegistry
import com.dexadvanced.bridge.DexScreenOffBridge
import com.dexadvanced.bridge.HostContext
import com.dexadvanced.bridge.ModularFeature
import com.dexadvanced.bridge.OverviewCardState
import com.dexadvanced.bridge.OverviewItem
import com.dexadvanced.lab.R as AppR
import com.dexadvanced.phonemirror.DexScreenOffService
import com.dexadvanced.phonemirror.PhoneMirrorClient
import com.dexadvanced.phonemirror.PhoneMirrorOverlayService
import com.dexadvanced.phonemirror.PhoneMirrorPanel
import com.dexadvanced.phonemirror.R
import com.dexadvanced.sdk.CoreServices
import com.dexadvanced.sdk.ModulePlugin
import com.dexadvanced.sdk.ResourceCatalog
import com.dexadvanced.shizuku.PhoneScreenRecovery
import com.dexadvanced.shizuku.ShizukuAccess
import com.dexadvanced.shizuku.ShizukuStatus

class PhoneMirrorFeatureEntry : ModularFeature, DexScreenOffBridge {
    override val id: String = "phonemirror"
    private var panel: PhoneMirrorPanel? = null

    override fun createPlugin(context: Context): ModulePlugin {
        PhoneScreenRecovery.register()
        return object : ModulePlugin {
            override fun id() = "phonemirror"
            override fun apiVersion() = ModulePlugin.API_VERSION
            override fun requiredResources() = setOf(
                ResourceCatalog.DISPLAY_VIRTUAL_MIRROR,
                ResourceCatalog.INPUT_INJECTION_PHONE,
                ResourceCatalog.OVERLAY_WINDOW,
                ResourceCatalog.DISPLAY_PHONE_POWER,
            )
            override fun start() {
                DexScreenOffService.sync(context.applicationContext)
            }
            override fun stop() {
                DexScreenOffService.setEnabled(context.applicationContext, false)
                PhoneMirrorOverlayService.stop(context.applicationContext)
                PhoneMirrorClient.shared(context.applicationContext).release(stopSession = true)
            }
        }
    }

    override fun handlesIntent(intent: Intent): Boolean =
        intent.getBooleanExtra(PhoneMirrorPanel.OPEN_PAGE, false)

    override fun onHostCreate(host: HostContext, savedInstanceState: Bundle?) {
        PhoneScreenRecovery.register()
        panel = PhoneMirrorPanel(host.activity)
        BridgeRegistry.dexScreenOff = this
        if (ShizukuAccess.status() == ShizukuStatus.READY) {
            DexScreenOffService.sync(host.activity)
        }
    }

    override fun onShizukuChanged(context: Context, status: ShizukuStatus) {
        if (status == ShizukuStatus.READY) {
            DexScreenOffService.sync(context.applicationContext)
        }
    }

    override fun onHostDestroy() {
        if (BridgeRegistry.dexScreenOff === this) {
            BridgeRegistry.dexScreenOff = null
        }
        panel?.destroy()
        panel = null
    }

    override fun isEnabled(context: Context): Boolean = DexScreenOffService.isEnabled(context)

    override fun setEnabled(context: Context, enabled: Boolean, host: HostContext) {
        if (enabled && ShizukuAccess.status() != ShizukuStatus.READY) {
            host.showMessage(context.getString(R.string.pm_dex_screen_off_need_shizuku))
            return
        }
        DexScreenOffService.setEnabled(context, enabled)
    }

    @Composable
    override fun buildOverviewCard(host: HostContext, shizuku: ShizukuStatus): OverviewCardState {
        val context = host.activity
        val pipActive by PhoneMirrorOverlayService.activeFlow.collectAsState()
        val dexScreenOffState by DexScreenOffService.statusFlow.collectAsState()
        val dexAlwaysOff = dexScreenOffState.enabled || DexScreenOffService.isEnabled(context)
        val statusValue = when {
            pipActive -> stringResource(AppR.string.overview_phone_mirror_pinned)
            dexScreenOffState.biometricWake -> stringResource(R.string.pm_dex_screen_off_biometric_wake)
            dexAlwaysOff && dexScreenOffState.physicalScreenOff -> stringResource(R.string.pm_dex_screen_off_active)
            dexAlwaysOff -> stringResource(R.string.pm_dex_screen_off_waiting_dex)
            else -> stringResource(R.string.pm_idle_title)
        }
        return OverviewCardState(
            title = stringResource(AppR.string.nav_phone_mirror),
            lines = listOf(
                OverviewItem(stringResource(R.string.pm_overview_status), statusValue),
            ),
            openPageLabel = stringResource(AppR.string.open_phone_mirror),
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
        val currentPanel = panel ?: PhoneMirrorPanel(host.activity).also { panel = it }
        val pacingState = androidx.compose.runtime.remember {
            androidx.compose.runtime.mutableStateOf(CoreServices.displayState().usesPhonePanelPacing())
        }
        DisposableEffect(Unit) {
            val sub = CoreServices.observeDisplayState { snapshot ->
                pacingState.value = snapshot.usesPhonePanelPacing()
            }
            onDispose { sub.close() }
        }
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            if (!Settings.canDrawOverlays(host.activity)) {
                Text(
                    text = stringResource(R.string.pm_pip_need_permission),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            currentPanel.Content(
                shizuku = shizuku,
                onManageShizuku = { host.manageShizuku() },
                heading = heading,
                phonePanelPacingNotice = pacingState.value,
            )
        }
    }
}
