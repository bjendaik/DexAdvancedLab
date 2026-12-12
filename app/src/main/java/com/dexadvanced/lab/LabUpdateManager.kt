package com.dexadvanced.lab

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import com.chargingdisplay.test.BatteryTrial
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

internal data class LabUpdateInfo(
    val available: Boolean,
    val buildId: String,
    val versionName: String,
    val versionCode: Int,
    val baseSize: Long,
    val baseSha256: String,
    val matchedSplits: List<String>,
    val missingSplits: List<String>,
    val message: String,
    val catalog: ModuleCatalog.CatalogSnapshot? = null,
)

internal object LabUpdateManager {
    private val worker = Executors.newSingleThreadExecutor()

    fun checkLatest(context: Context, onResult: (Result<LabUpdateInfo>) -> Unit) {
        val c = context.applicationContext
        worker.execute {
            val res = runCatching {
                val signer = ModuleCatalog.installedSigner(c)
                val raw = String(ModuleCatalog.readMetadata(CatalogPolicy.LATEST_URL), StandardCharsets.UTF_8)
                val latest = JSONObject(raw)
                val buildId = latest.getString("buildId")
                require(CatalogPolicy.validBuildId(buildId)) { "Build ID không hợp lệ." }
                val catalogRaw = String(
                    ModuleCatalog.readMetadata(CatalogPolicy.location(buildId, "catalog.json")),
                    StandardCharsets.UTF_8,
                )
                val catalog = ModuleCatalog.parseCatalog(catalogRaw)
                val baseJson = latest.getJSONObject("base")
                val baseSha = baseJson.getString("sha256")
                val baseSize = baseJson.getLong("size")
                require(CatalogPolicy.validDigest(baseSha) && baseSize in 1..CatalogPolicy.MAX_APK) {
                    "Thông số base APK không hợp lệ."
                }
                require(signer == catalog.hostSigningSha256) {
                    "Chữ ký bản Lab mới không khớp với bản đang cài."
                }
                val installedIds = ModuleRegistry.visibleSpecs()
                    .filter { ModuleRegistry.installed(c, it) }
                    .map { it.id }
                val matched = installedIds.filter { id ->
                    val entry = catalog.modules[id]
                    entry != null && entry.hostVersionCode == catalog.hostVersionCode &&
                        entry.sdkApiVersion == 1 && entry.minSdk <= Build.VERSION.SDK_INT
                }
                val missing = installedIds.filterNot { it in matched }
                val newer = catalog.hostVersionCode > BuildConfig.VERSION_CODE
                LabUpdateInfo(
                    available = newer && missing.isEmpty(),
                    buildId = buildId,
                    versionName = catalog.hostVersionName.ifEmpty { latest.optString("hostVersionName", "") },
                    versionCode = catalog.hostVersionCode,
                    baseSize = baseSize,
                    baseSha256 = baseSha,
                    matchedSplits = matched,
                    missingSplits = missing,
                    message = when {
                        !newer -> "Đã ở bản Lab mới nhất (${BuildConfig.VERSION_NAME}, code ${BuildConfig.VERSION_CODE})."
                        missing.isNotEmpty() -> "Bản mới thiếu split tương thích cho: ${missing.joinToString()}."
                        else -> "Có bản Lab ${catalog.hostVersionName} (code ${catalog.hostVersionCode}) · đồng bộ ${matched.size} split đã cài."
                    },
                    catalog = catalog,
                )
            }
            onResult(res)
        }
    }

    fun installPairedFromCatalog(context: Context, info: LabUpdateInfo, onProgress: (String) -> Unit) {
        val c = context.applicationContext
        val catalog = info.catalog ?: run {
            onProgress("Chưa có dữ liệu danh mục cập nhật.")
            return
        }
        if (ModuleInstaller.busy(c)) {
            onProgress("Một phiên cài đặt đang chờ xử lý.")
            return
        }
        if (ModuleInstaller.packageMutationBlocked(c)) {
            onProgress(c.getString(R.string.module_blocked_active_or_recovery))
            return
        }
        if (!c.packageManager.canRequestPackageInstalls()) {
            onProgress(c.getString(R.string.update_source_permission))
            return
        }
        if (!BatteryTrial.reservePackageChange(c)) {
            onProgress("Không thể khóa thao tác gói khi phiên bảo vệ pin đang hoạt động.")
            return
        }
        worker.execute {
            val stagedFiles = mutableListOf<File>()
            val pi = c.getPackageManager().getPackageInstaller()
            var sessionId = -1
            var committed = false
            try {
                val baseFile = File.createTempFile("lab-base-", ".apk", c.cacheDir).also { stagedFiles += it }
                onProgress("Đang tải base APK (${info.versionCode})…")
                ModuleCatalog.downloadAndVerify(
                    CatalogPolicy.location(info.buildId, "DexAdvancedLab-base.apk"),
                    info.baseSize,
                    info.baseSha256,
                    baseFile,
                    null,
                )
                ApkIdentity.requireBaseApk(baseFile)

                val splitFiles = LinkedHashMap<String, File>()
                for (splitId in info.matchedSplits) {
                    val entry = catalog.modules[splitId]
                        ?: error("Thiếu metadata split $splitId")
                    val splitFile = File.createTempFile("lab-$splitId-", ".apk", c.cacheDir).also { stagedFiles += it }
                    onProgress("Đang tải split $splitId…")
                    ModuleCatalog.downloadAndVerify(
                        CatalogPolicy.location(info.buildId, entry.filename),
                        entry.size,
                        entry.sha256,
                        splitFile,
                        null,
                    )
                    ApkIdentity.requireSplit(splitFile, splitId)
                    splitFiles[splitId] = splitFile
                }

                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                params.setAppPackageName(c.packageName)
                params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                sessionId = pi.createSession(params)
                pi.openSession(sessionId).use { session ->
                    writeApkToSession(session, "base.apk", baseFile)
                    for ((splitId, file) in splitFiles) {
                        writeApkToSession(session, "$splitId.apk", file)
                    }
                    val callback = Intent(c, InstallStatusReceiver::class.java).setAction(InstallStatusReceiver.ACTION)
                    val status = PendingIntent.getBroadcast(
                        c,
                        sessionId,
                        callback,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                    )
                    InstallStatusReceiver.report(c, "Đang yêu cầu Android xác nhận cập nhật đồng bộ…")
                    session.commit(status.getIntentSender())
                    committed = true
                }
                onProgress("Đã gửi phiên cập nhật đồng bộ tới Android.")
            } catch (e: Exception) {
                onProgress("Cập nhật thất bại: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                if (sessionId != -1 && !committed) {
                    runCatching { pi.abandonSession(sessionId) }
                }
                stagedFiles.forEach { runCatching { it.delete() } }
                BatteryTrial.releasePackageChange()
                InstallStatusReceiver.refresh()
            }
        }
    }

    fun installLocalPairedApks(context: Context, uris: List<Uri>, onProgress: (String) -> Unit) {
        val c = context.applicationContext
        if (uris.isEmpty()) return
        if (ModuleInstaller.busy(c) || ModuleInstaller.packageMutationBlocked(c)) {
            onProgress(c.getString(R.string.module_blocked_active_or_recovery))
            return
        }
        if (!c.packageManager.canRequestPackageInstalls()) {
            onProgress(c.getString(R.string.update_source_permission))
            return
        }
        if (!BatteryTrial.reservePackageChange(c)) {
            onProgress("Không thể khóa thao tác gói khi phiên bảo vệ pin đang hoạt động.")
            return
        }
        worker.execute {
            val staged = mutableListOf<File>()
            val pi = c.packageManager.getPackageInstaller()
            var sessionId = -1
            var committed = false
            try {
                var baseFile: File? = null
                val splits = LinkedHashMap<String, File>()
                for ((idx, uri) in uris.withIndex()) {
                    val temp = File.createTempFile("lab-local-$idx-", ".apk", c.cacheDir).also { staged += it }
                    c.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(temp).use { out -> ModuleInstaller.copy(input, out) }
                    } ?: error("Không đọc được tệp APK đã chọn.")
                    val isBase = runCatching { ApkIdentity.requireBaseApk(temp); true }.getOrDefault(false)
                    if (isBase) {
                        require(baseFile == null) { "Chọn nhiều hơn một APK base." }
                        baseFile = temp
                    } else {
                        val matchedSpec = ModuleRegistry.ALL.firstOrNull { spec ->
                            runCatching { ApkIdentity.requireSplit(temp, spec.id); true }.getOrDefault(false)
                        } ?: error("APK không khớp base hoặc bất kỳ split nào của DexAdvanced Lab.")
                        splits[matchedSpec.id] = temp
                    }
                }
                val resolvedBase = checkNotNull(baseFile) { "Thiếu APK base trong bộ APK đã chọn." }
                val installedSplits = ModuleRegistry.visibleSpecs()
                    .filter { ModuleRegistry.installed(c, it) }
                    .map { it.id }
                val missing = installedSplits.filterNot { it in splits.keys }
                require(missing.isEmpty()) {
                    "Bộ APK cập nhật thiếu các split đang cài: ${missing.joinToString()}"
                }

                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                params.setAppPackageName(c.packageName)
                params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                sessionId = pi.createSession(params)
                pi.openSession(sessionId).use { session ->
                    writeApkToSession(session, "base.apk", resolvedBase)
                    for ((splitId, file) in splits) {
                        writeApkToSession(session, "$splitId.apk", file)
                    }
                    val callback = Intent(c, InstallStatusReceiver::class.java).setAction(InstallStatusReceiver.ACTION)
                    val status = PendingIntent.getBroadcast(
                        c,
                        sessionId,
                        callback,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                    )
                    InstallStatusReceiver.report(c, "Đang yêu cầu Android xác nhận cập nhật đồng bộ…")
                    session.commit(status.getIntentSender())
                    committed = true
                }
                onProgress("Đã gửi bộ APK cập nhật cục bộ tới Android.")
            } catch (e: Exception) {
                onProgress("Cập nhật cục bộ thất bại: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                if (sessionId != -1 && !committed) {
                    runCatching { pi.abandonSession(sessionId) }
                }
                staged.forEach { runCatching { it.delete() } }
                BatteryTrial.releasePackageChange()
                InstallStatusReceiver.refresh()
            }
        }
    }

    private fun writeApkToSession(session: PackageInstaller.Session, name: String, file: File) {
        FileInputStream(file).use { input ->
            session.openWrite(name, 0, file.length()).use { output ->
                ModuleInstaller.copy(input, output)
                session.fsync(output)
            }
        }
    }
}
