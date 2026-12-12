package com.dexadvanced.lab;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;

final class ModuleCatalog {
    private static final int MAX_JSON = 65536;

    static final class Entry {
        final String id;
        final String filename;
        final String version;
        final int minSdk;
        final int hostVersionCode;
        final int sdkApiVersion;
        final String packageName;
        final long size;
        final String sha256;
        final String signingSha256;
        final Set<String> resources;
        final Set<String> permissions;
        final Set<String> capabilities;
        final String supportStatus;
        final String releaseState;

        Entry(String id, String filename, String version, int minSdk, int hostVersionCode, int sdkApiVersion,
              String packageName, long size, String sha256, String signingSha256,
              Set<String> resources, Set<String> permissions, Set<String> capabilities,
              String supportStatus, String releaseState) {
            this.id = id;
            this.filename = filename;
            this.version = version;
            this.minSdk = minSdk;
            this.hostVersionCode = hostVersionCode;
            this.sdkApiVersion = sdkApiVersion;
            this.packageName = packageName;
            this.size = size;
            this.sha256 = sha256;
            this.signingSha256 = signingSha256;
            this.resources = resources;
            this.permissions = permissions;
            this.capabilities = capabilities;
            this.supportStatus = supportStatus;
            this.releaseState = releaseState;
        }
    }

    static final class CatalogSnapshot {
        final int schemaVersion;
        final String buildId;
        final int hostVersionCode;
        final String hostVersionName;
        final int sdkApiVersion;
        final String hostId;
        final String hostSigningSha256;
        final Map<String, Entry> modules;

        CatalogSnapshot(int schemaVersion, String buildId, int hostVersionCode, String hostVersionName,
                        int sdkApiVersion, String hostId, String hostSigningSha256, Map<String, Entry> modules) {
            this.schemaVersion = schemaVersion;
            this.buildId = buildId;
            this.hostVersionCode = hostVersionCode;
            this.hostVersionName = hostVersionName;
            this.sdkApiVersion = sdkApiVersion;
            this.hostId = hostId;
            this.hostSigningSha256 = hostSigningSha256;
            this.modules = Collections.unmodifiableMap(modules);
        }
    }

    interface ProgressListener {
        void onProgress(int percent);
    }

    private ModuleCatalog() {}

    static CatalogSnapshot fetchCurrentBuildCatalog(Context context) throws Exception {
        String buildId = BuildConfig.LAB_BUILD_ID;
        if (!CatalogPolicy.validBuildId(buildId)) {
            throw new IOException("Bản build cục bộ chưa có danh mục GitHub. Hãy chọn APK thủ công.");
        }
        return parseCatalog(new String(readMetadata(CatalogPolicy.location(buildId, "catalog.json")), StandardCharsets.UTF_8));
    }

    static CatalogSnapshot parseCatalog(String raw) throws Exception {
        JSONObject json = new JSONObject(raw);
        int schema = json.getInt("schemaVersion");
        if ((schema != 2 && schema != 3) || json.getInt("sdkApiVersion") != 1 ||
                !ModuleRegistry.HOST.equals(json.getString("hostId"))) {
            throw new IOException("Danh mục Lab không hợp lệ.");
        }
        String buildId = json.getString("buildId");
        int hostCode = json.getInt("hostVersionCode");
        String hostVersion = json.optString("hostVersionName", "");
        int sdkApi = json.getInt("sdkApiVersion");
        String hostId = json.getString("hostId");
        String hostSigner = json.getString("hostSigningSha256");

        JSONArray list = json.getJSONArray("modules");
        Map<String, Entry> modules = new LinkedHashMap<>();
        for (int i = 0; i < list.length(); i++) {
            JSONObject m = list.getJSONObject(i);
            String id = m.getString("id");
            if (modules.containsKey(id)) throw new IOException("Duplicate module ID: " + id);
            Set<String> resources = readStringSet(m.optJSONArray("resources"));
            Set<String> permissions = readStringSet(m.optJSONArray("permissions"));
            Set<String> capabilities = readStringSet(m.optJSONArray("capabilities"));
            modules.put(id, new Entry(
                    id,
                    m.getString("filename"),
                    m.getString("version"),
                    m.getInt("minSdk"),
                    m.optInt("hostVersionCode", hostCode),
                    m.optInt("sdkApiVersion", sdkApi),
                    m.optString("packageName", hostId),
                    m.getLong("size"),
                    m.getString("sha256"),
                    m.optString("signingSha256", hostSigner),
                    resources,
                    permissions,
                    capabilities,
                    m.optString("supportStatus", "supported"),
                    m.optString("releaseState", "beta")
            ));
        }
        return new CatalogSnapshot(schema, buildId, hostCode, hostVersion, sdkApi, hostId, hostSigner, modules);
    }

    private static Set<String> readStringSet(JSONArray arr) throws Exception {
        if (arr == null) return Set.of();
        Set<String> out = new LinkedHashSet<>();
        for (int i = 0; i < arr.length(); i++) {
            String v = arr.getString(i);
            if (!out.add(v)) throw new IOException("Duplicate entry: " + v);
        }
        return Collections.unmodifiableSet(out);
    }

    static void download(Context context, ModuleRegistry.Spec spec, File target, ProgressListener progress) throws Exception {
        String buildId = BuildConfig.LAB_BUILD_ID;
        CatalogSnapshot snapshot = fetchCurrentBuildCatalog(context);
        String signer = installedSigner(context);
        Entry module = snapshot.modules.get(spec.id);
        if (module == null) throw new IOException("Module missing from catalog: " + spec.id);
        if (!module.resources.equals(spec.resources)) throw new IOException("Resource mismatch for " + spec.id);
        if (!spec.id.equals(module.id) ||
                !spec.filename.equals(module.filename) ||
                !BuildConfig.VERSION_NAME.equals(module.version) ||
                !ModuleRegistry.HOST.equals(module.packageName) ||
                module.hostVersionCode != BuildConfig.VERSION_CODE ||
                module.sdkApiVersion != 1 ||
                module.minSdk < 31 || module.minSdk > Build.VERSION.SDK_INT) {
            throw new IOException("Module không tương thích với phiên bản host hiện tại.");
        }
        CatalogPolicy.validate(buildId, BuildConfig.VERSION_CODE, signer,
                snapshot.buildId, snapshot.hostVersionCode,
                module.signingSha256, module.sha256, module.size);

        InstallStatusReceiver.report(context, "Đang tải " + spec.title + " từ GitHub…");
        downloadAndVerify(
                CatalogPolicy.location(buildId, spec.filename),
                module.size,
                module.sha256,
                target,
                progress
        );
        ApkIdentity.requireSplit(target, spec.id);
    }

    static void downloadAndVerify(String url, long expectedBytes, String expectedSha256, File target, ProgressListener progress) throws Exception {
        if (expectedBytes <= 0 || expectedBytes > CatalogPolicy.MAX_APK || !CatalogPolicy.validDigest(expectedSha256)) {
            throw new IOException("Metadata tải xuống không hợp lệ.");
        }
        HttpsURLConnection connection = connect(url);
        try (InputStream in = connection.getInputStream();
             FileOutputStream out = new FileOutputStream(target)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[32768];
            long total = 0;
            int lastPercent = -1;
            int n;
            while ((n = in.read(buffer)) != -1) {
                total += n;
                if (total > expectedBytes || total > CatalogPolicy.MAX_APK) {
                    throw new IOException("Kích thước APK sai.");
                }
                digest.update(buffer, 0, n);
                out.write(buffer, 0, n);
                if (progress != null) {
                    int pct = (int) ((total * 100L) / expectedBytes);
                    if (pct != lastPercent) {
                        lastPercent = pct;
                        progress.onProgress(pct);
                    }
                }
            }
            if (total != expectedBytes || !expectedSha256.equals(hex(digest.digest()))) {
                throw new IOException("SHA-256 hoặc kích thước APK không khớp danh mục.");
            }
        } finally {
            connection.disconnect();
        }
    }

    static byte[] readMetadata(String location) throws IOException {
        HttpsURLConnection connection = connect(location);
        try (InputStream in = connection.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int n;
            while ((n = in.read(buffer)) != -1) {
                if (out.size() + n > MAX_JSON) throw new IOException("Danh mục quá lớn.");
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        } finally {
            connection.disconnect();
        }
    }

    private static HttpsURLConnection connect(String location) throws IOException {
        HttpsURLConnection c = (HttpsURLConnection) new URL(location).openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(12000);
        c.setReadTimeout(15000);
        c.setUseCaches(false);
        c.setRequestProperty("Accept-Encoding", "identity");
        c.setRequestProperty("User-Agent", "DexAdvancedLab/" + BuildConfig.VERSION_NAME);
        try {
            int status = c.getResponseCode();
            if (status != 200) throw new IOException("GitHub HTTP " + status + ". Thử lại hoặc chọn APK thủ công.");
            return c;
        } catch (IOException | RuntimeException e) {
            c.disconnect();
            throw e;
        }
    }

    @SuppressWarnings("deprecation")
    static String installedSigner(Context c) throws Exception {
        PackageInfo info = c.getPackageManager().getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
        if (info.signingInfo == null) throw new IOException("Không đọc được chữ ký Lab.");
        Signature[] signatures = info.signingInfo.getApkContentsSigners();
        if (signatures == null || signatures.length != 1) throw new IOException("Chữ ký Lab không được hỗ trợ.");
        return hex(MessageDigest.getInstance("SHA-256").digest(signatures[0].toByteArray()));
    }

    static String hex(byte[] bytes) {
        char[] chars = "0123456789abcdef".toCharArray();
        char[] result = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int n = bytes[i] & 255;
            result[i * 2] = chars[n >>> 4];
            result[i * 2 + 1] = chars[n & 15];
        }
        return new String(result);
    }
}
