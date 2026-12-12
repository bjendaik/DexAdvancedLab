package com.dexadvanced.lab

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.dexadvanced.bridge.HostContext
import com.dexadvanced.bridge.ModularFeature
import com.dexadvanced.shizuku.ShizukuAccess
import com.dexadvanced.shizuku.ShizukuRequest
import com.dexadvanced.shizuku.ShizukuStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class MainActivity : ComponentActivity(), DisplayManager.DisplayListener, HostContext {
    override val activity: ComponentActivity get() = this

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.localized(newBase))
    }

    private val appearanceSettings by lazy { AppearanceSettings(applicationContext) }
    private val displays by lazy { getSystemService(DisplayManager::class.java) }

    private var appearance by mutableStateOf(Appearance())
    private var batteryStatus by mutableStateOf(BatteryStatus())
    private var displayStatus by mutableStateOf(DisplayStatus(null, emptyList()))
    private var shizukuStatus by mutableStateOf(ShizukuAccess.status())
    private var permissions by mutableStateOf(PermissionSnapshot(false, false, false, false))
    private var installedSpecs by mutableStateOf<List<ModuleRegistry.Spec>>(emptyList())
    private var loadedFeatures by mutableStateOf<Map<String, ModularFeature>>(emptyMap())
    private var pinnedModuleIds by mutableStateOf<Set<String>>(emptySet())
    private var requestedPageId by mutableStateOf<String?>(null)
    private var moduleRefreshNonce by mutableIntStateOf(0)

    private var pendingLocalSplit: ModuleRegistry.Spec? = null
    private var pendingDocCallback: ((Uri) -> Unit)? = null

    private lateinit var appearanceObservation: AutoCloseable
    private lateinit var shizukuObservation: AutoCloseable

    private val batteryListener = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            batteryStatus = BatteryStatus.read(intent)
        }
    }

    private val exportConfig = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) writeConfig(uri)
    }

    private val importConfig = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) readConfig(uri)
    }

    private val pickLocalSplitApk = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val spec = pendingLocalSplit
        pendingLocalSplit = null
        if (uri != null && spec != null) {
            ModuleInstaller.request(this, spec, uri, false)
            refreshModules()
        }
    }

    private val pickLocalUpdateApks = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (!uris.isNullOrEmpty()) {
            LabUpdateManager.installLocalPairedApks(this, uris) { msg ->
                runOnUiThread {
                    showMessage(msg)
                    refreshModules()
                }
            }
        }
    }

    private val featureDocPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val cb = pendingDocCallback
        pendingDocCallback = null
        if (uri != null && cb != null) cb(uri)
    }

    private val installRefresh = Runnable { refreshModules() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appearance = appearanceSettings.load()
        refreshModules(savedInstanceState)
        if (savedInstanceState == null) {
            resolveRequestedPage(intent)?.let { requestedPageId = it }
        }
        appearanceObservation = appearanceSettings.observe { appearance = it }
        shizukuObservation = ShizukuAccess.observe { status ->
            shizukuStatus = status
            loadedFeatures.values.forEach { runCatching { it.onShizukuChanged(this, status) } }
        }

        setContent {
            val dark = when (appearance.theme) {
                AppTheme.SYSTEM -> isSystemInDarkTheme()
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            val colors = dexColors(dark)
            DexApp(
                host = this,
                appearance = appearance,
                dark = dark,
                colors = colors,
                displayStatus = displayStatus,
                battery = batteryStatus,
                shizuku = shizukuStatus,
                permissions = permissions,
                installedSpecs = installedSpecs,
                loadedFeatures = loadedFeatures,
                pinnedModuleIds = pinnedModuleIds,
                requestedPageId = requestedPageId,
                onPageOpened = { requestedPageId = null },
                onShizuku = ::manageShizuku,
                onRevokeShizuku = { showShizukuLaunchResult(ShizukuAccess.openManager(this)) },
                onAppearance = appearanceSettings::save,
                onLanguage = { it.apply(this) },
                onExport = { exportConfig.launch("DexAdvancedLab-settings.json") },
                onImport = { importConfig.launch(arrayOf("application/json", "text/plain")) },
                onOpenForegroundModule = ::openForegroundActivity,
                onToggleModulePin = { id ->
                    ModulePins.toggle(this, id)
                    pinnedModuleIds = ModulePins.pinned(this)
                },
                onOpenCoreDiagnostics = { startActivity(Intent(this, CoreStatusActivity::class.java)) },
                onPickLocalSplit = { spec ->
                    if (!packageManager.canRequestPackageInstalls()) {
                        PermissionManager.openInstallPackagesSettings(this)
                    } else {
                        pendingLocalSplit = spec
                        pickLocalSplitApk.launch(arrayOf("*/*"))
                    }
                },
                onPickLocalUpdate = {
                    if (!packageManager.canRequestPackageInstalls()) {
                        PermissionManager.openInstallPackagesSettings(this)
                    } else {
                        pickLocalUpdateApks.launch(arrayOf("*/*"))
                    }
                },
                onRefreshModules = { refreshModules() },
                moduleRefreshNonce = moduleRefreshNonce,
            )
        }
    }

    private fun refreshModules(savedInstanceState: Bundle? = null) {
        val installed = ModuleRegistry.visibleSpecs().filter { ModuleRegistry.installed(this, it) }
        val updated = LinkedHashMap<String, ModularFeature>()
        for (spec in installed) {
            val existing = loadedFeatures[spec.id]
            val feature = existing ?: ModuleRegistry.loadFeature(this, spec)
            if (feature != null) {
                updated[spec.id] = feature
                if (existing == null) {
                    runCatching { feature.onHostCreate(this, savedInstanceState) }
                }
            }
        }
        for ((id, old) in loadedFeatures) {
            if (id !in updated) {
                runCatching { old.onHostDestroy() }
            }
        }
        installedSpecs = installed
        loadedFeatures = updated

        ModulePins.ensureInitialized(this, installed.map { it.id })
        val pendingOpenId = InstallStatusReceiver.pendingOpen(this)
        val pendingSpec = installed.firstOrNull { it.id == pendingOpenId }
        if (pendingSpec != null) {
            InstallStatusReceiver.consumePendingOpen(this)
            if (pendingSpec.entryClass != null) ModulePins.pin(this, pendingSpec.id)
            val feature = updated[pendingSpec.id]
            when {
                feature != null && feature.isSupported(this) -> requestedPageId = pendingSpec.id
                pendingSpec.activityClass != null -> openForegroundActivity(pendingSpec)
                else -> InstallStatusReceiver.report(
                    this,
                    getString(R.string.module_open_after_restart, pendingSpec.title),
                )
            }
        }
        pinnedModuleIds = ModulePins.pinned(this)
        moduleRefreshNonce++
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        resolveRequestedPage(intent)?.let { requestedPageId = it }
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this,
            batteryListener,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )?.let { batteryStatus = BatteryStatus.read(it) }
        displays.registerDisplayListener(this, Handler(Looper.getMainLooper()))
        updateDisplays()
        shizukuStatus = ShizukuAccess.status()
        loadedFeatures.values.forEach { runCatching { it.onHostStart(this) } }
    }

    override fun onResume() {
        super.onResume()
        InstallStatusReceiver.listener = installRefresh
        shizukuStatus = ShizukuAccess.status()
        permissions = PermissionManager.inspect(this)
        refreshModules()
        loadedFeatures.values.forEach { runCatching { it.onHostResume(this) } }
    }

    override fun onPause() {
        if (InstallStatusReceiver.listener === installRefresh) {
            InstallStatusReceiver.listener = null
        }
        loadedFeatures.values.forEach { runCatching { it.onHostPause(this) } }
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        loadedFeatures.values.forEach { runCatching { it.onHostSaveInstanceState(outState) } }
    }

    override fun onStop() {
        loadedFeatures.values.forEach { runCatching { it.onHostStop(this) } }
        displays.unregisterDisplayListener(this)
        runCatching { unregisterReceiver(batteryListener) }
        super.onStop()
    }

    override fun onDestroy() {
        loadedFeatures.values.forEach { runCatching { it.onHostDestroy() } }
        shizukuObservation.close()
        appearanceObservation.close()
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateDisplays()
        loadedFeatures.values.forEach { runCatching { it.onHostConfigurationChanged() } }
    }

    override fun onDisplayAdded(displayId: Int) = updateDisplays()
    override fun onDisplayRemoved(displayId: Int) = updateDisplays()
    override fun onDisplayChanged(displayId: Int) = updateDisplays()

    private fun updateDisplays() {
        displayStatus = DisplayStatus.read(this)
        loadedFeatures.values.forEach { runCatching { it.onDisplaysChanged(this) } }
    }

    private fun resolveRequestedPage(intent: Intent): String? {
        for ((id, feature) in loadedFeatures) {
            if (runCatching { feature.handlesIntent(intent) }.getOrDefault(false)) return id
        }
        return null
    }

    override fun openFeaturePage(featureId: String) {
        requestedPageId = featureId
    }

    override fun openModuleCenter() {
        requestedPageId = NavIds.MODULES
    }

    override fun manageShizuku() {
        showShizukuLaunchResult(ShizukuAccess.requestPermission(this))
    }

    override fun showMessage(message: String) {
        if (!isDestroyed && message.isNotEmpty()) {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }

    override fun launchDocumentPicker(mimeTypes: Array<String>, onPicked: (Uri) -> Unit) {
        pendingDocCallback = onPicked
        featureDocPicker.launch(mimeTypes)
    }

    private fun openForegroundActivity(spec: ModuleRegistry.Spec) {
        val activityClass = spec.activityClass ?: return
        runCatching {
            startActivity(Intent().setClassName(packageName, activityClass))
        }.onFailure {
            InstallStatusReceiver.report(this, it.message ?: it.javaClass.simpleName)
        }
    }

    private fun showShizukuLaunchResult(result: ShizukuRequest) {
        val message = when (result) {
            ShizukuRequest.MANAGER_MISSING -> try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download")))
                null
            } catch (_: ActivityNotFoundException) {
                getString(R.string.shizuku_install)
            }
            ShizukuRequest.FAILED -> getString(R.string.shizuku_open_failed)
            else -> null
        }
        if (message != null) Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun writeConfig(uri: Uri) = lifecycleScope.launch {
        val result = runCatching {
            val backup = JSONObject()
                .put("version", 1)
                .put("appearance", appearanceSettings.load().export())
            for ((id, feature) in loadedFeatures) {
                feature.exportBackup(this@MainActivity)?.let { backup.put(id, it) }
            }
            withContext(Dispatchers.IO) {
                requireNotNull(contentResolver.openOutputStream(uri, "wt")).bufferedWriter().use { writer ->
                    writer.write(backup.toString(2))
                }
            }
        }
        val msg = result.exceptionOrNull()?.let { getString(R.string.backup_failed, it.localizedMessage.orEmpty()) }
            ?: getString(R.string.backup_saved)
        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
    }

    private fun readConfig(uri: Uri) = lifecycleScope.launch {
        val result = runCatching {
            val backup = withContext(Dispatchers.IO) {
                val json = requireNotNull(contentResolver.openInputStream(uri)).bufferedReader().use { reader ->
                    val data = CharArray(MAX_BACKUP_SIZE + 1)
                    val count = reader.readUpTo(data)
                    require(count in 1..MAX_BACKUP_SIZE) { getString(R.string.backup_invalid_size) }
                    String(data, 0, count)
                }
                JSONObject(json)
            }
            require(backup.getInt("version") == 1) { getString(R.string.backup_unsupported) }
            val restoredAppearance = Appearance.read(backup.getJSONObject("appearance"))
            val pending = mutableListOf<Runnable>()
            for ((id, feature) in loadedFeatures) {
                if (backup.has(id)) {
                    feature.prepareRestore(this@MainActivity, backup.getJSONObject(id))?.let(pending::add)
                }
            }
            pending.forEach(Runnable::run)
            appearanceSettings.save(restoredAppearance)
        }
        val msg = result.exceptionOrNull()?.let { getString(R.string.backup_failed, it.localizedMessage.orEmpty()) }
            ?: getString(R.string.backup_restored)
        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
    }

    private fun java.io.Reader.readUpTo(data: CharArray): Int {
        var position = 0
        while (position < data.size) {
            val count = read(data, position, data.size - position)
            if (count < 0) break
            position += count
        }
        return position
    }

    private companion object {
        const val MAX_BACKUP_SIZE = 65_536
    }
}
