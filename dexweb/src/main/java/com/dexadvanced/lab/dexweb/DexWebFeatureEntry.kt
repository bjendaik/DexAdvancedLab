package com.dexadvanced.lab.dexweb

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.dexadvanced.bridge.BridgeRegistry
import com.dexadvanced.bridge.HostContext
import com.dexadvanced.bridge.ModularFeature
import com.dexadvanced.bridge.OverviewCardState
import com.dexadvanced.bridge.OverviewItem
import com.dexadvanced.bridge.VirtualDisplayBridge
import com.dexadvanced.bridge.VirtualDisplayControls
import com.dexadvanced.lab.R as AppR
import com.dexadvanced.sdk.ModulePlugin
import com.dexadvanced.sdk.ResourceCatalog
import com.dexadvanced.shizuku.ShizukuStatus
import dev.dexweb.DexWeb
import dev.dexweb.DexWebPanel
import dev.dexweb.R
import dev.dexweb.VirtualDisplaySettings

class DexWebFeatureEntry : ModularFeature, VirtualDisplayBridge {
    override val id: String = "dexweb"

    private var panel: DexWebPanel? = null

    override fun isSupported(context: Context): Boolean = DexWeb.isSupported()

    override fun createPlugin(context: Context): ModulePlugin = object : ModulePlugin {
        override fun id() = "dexweb"
        override fun apiVersion() = ModulePlugin.API_VERSION
        override fun requiredResources() = setOf(ResourceCatalog.DISPLAY_VIRTUAL_DEXWEB)
        override fun start() {
            // Sessions are user-started from the DeX Web page; nothing runs on module activation.
        }
        override fun stop() {
            // Foreground service owns its own shutdown; drop any stale virtual display lease.
        }
    }

    override fun handlesIntent(intent: Intent): Boolean =
        DexWeb.isSupported() && intent.getBooleanExtra(DexWeb.OPEN_PAGE, false)

    override fun onHostCreate(host: HostContext, savedInstanceState: Bundle?) {
        BridgeRegistry.virtualDisplay = this
        panel = DexWebPanel(
            host.activity,
            savedInstanceState?.getBundle(STATE_KEY),
            { host.launchDocumentPicker(arrayOf("*/*")) { uri -> panel?.documentSelected(uri) } },
            { BridgeRegistry.displayNavigator?.selectVirtualDisplayAndOpen(host) },
        )
    }

    override fun onHostStart(host: HostContext) {
        panel?.setHostStarted(true)
    }

    override fun onHostResume(host: HostContext) {
        panel?.setHostResumed(true)
    }

    override fun onHostPause(host: HostContext) {
        panel?.setHostResumed(false)
    }

    override fun onHostStop(host: HostContext) {
        panel?.setHostStarted(false)
    }

    override fun onHostSaveInstanceState(outState: Bundle) {
        panel?.let { outState.putBundle(STATE_KEY, it.saveState()) }
    }

    override fun onHostDestroy() {
        if (BridgeRegistry.virtualDisplay === this) {
            BridgeRegistry.virtualDisplay = null
        }
        panel?.destroy()
        panel = null
    }

    override fun createAndroidView(
        context: Context,
        dark: Boolean,
        primaryColor: Int,
        onPrimaryColor: Int,
        surfaceColor: Int,
        iconRes: Int,
    ): View? = panel?.createView(context, dark, iconRes)

    override fun releaseAndroidView(view: View) {
        panel?.releaseView(view)
    }

    @Composable
    override fun buildOverviewCard(host: HostContext, shizuku: ShizukuStatus): OverviewCardState {
        val context = LocalContext.current
        var status by remember { mutableStateOf(DexWeb.sessionStatus(context)) }
        DisposableEffect(Unit) {
            val observation = DexWeb.observeSession { status = DexWeb.sessionStatus(context) }
            onDispose { observation.close() }
        }
        return OverviewCardState(
            title = stringResource(AppR.string.nav_dex_web),
            lines = listOf(
                OverviewItem(stringResource(R.string.web_session), status),
            ),
            openPageLabel = stringResource(AppR.string.open_dex_web),
        )
    }

    override fun isSupported(): Boolean = DexWeb.isSupported()

    override fun hasVirtualDisplay(): Boolean = DexWeb.hasVirtualDisplay()

    override fun isInternalDisplay(displayId: Int, name: String): Boolean =
        DexWeb.isInternalDisplay(displayId, name)

    override fun virtualSettingsTitle(context: Context): String =
        context.getString(R.string.web_virtual_settings_title)

    override fun attachControls(controls: VirtualDisplayControls) {
        VirtualDisplaySettings.addTo(controls)
    }

    private companion object {
        const val STATE_KEY = "dexWeb"
    }
}
