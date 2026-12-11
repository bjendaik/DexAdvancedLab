package com.dexadvanced.lab;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.security.MessageDigest;
import javax.net.ssl.HttpsURLConnection;
import java.nio.charset.StandardCharsets;

final class ModuleCatalog {
    private static final int MAX_JSON = 16384;
    private ModuleCatalog() {}

    static void download(Context context, ModuleRegistry.Spec spec, File target) throws Exception {
        String buildId = BuildConfig.LAB_BUILD_ID;
        if (!CatalogPolicy.validBuildId(buildId))
            throw new IOException("Bản build cục bộ chưa có danh mục GitHub. Hãy chọn APK thủ công.");
        String signer = installedSigner(context);
        JSONObject json = new JSONObject(new String(readMetadata(buildId), StandardCharsets.UTF_8));
        if (json.getInt("schemaVersion") != 2 || json.getInt("sdkApiVersion") != 1 ||
                !ModuleRegistry.HOST.equals(json.getString("hostId")))
            throw new IOException("Danh mục Lab không hợp lệ.");
        JSONObject module = null;
        org.json.JSONArray list=json.getJSONArray("modules");
        if(list.length()!=ModuleRegistry.ALL.size()) throw new IOException("Invalid module count");
        java.util.Set<String> seen=new java.util.HashSet<>();
        for(int i=0;i<list.length();i++){JSONObject m=list.getJSONObject(i);String id=m.getString("id");if(ModuleRegistry.find(id)==null||!seen.add(id))throw new IOException("Invalid module ID");if(spec.id.equals(id))module=m;}
        if(module==null)throw new IOException("Module missing");
        org.json.JSONArray rs=module.getJSONArray("resources");
        java.util.Set<String> declared=new java.util.HashSet<>();
        for(int i=0;i<rs.length();i++)if(!declared.add(rs.getString(i)))throw new IOException("Duplicate resource");
        if(!declared.equals(spec.resources))throw new IOException("Resource mismatch");
        if (!spec.id.equals(module.getString("id")) ||
                !spec.filename.equals(module.getString("filename")) ||
                !BuildConfig.VERSION_NAME.equals(module.getString("version")) ||
                module.getInt("minSdk") < 31 || module.getInt("minSdk") > Build.VERSION.SDK_INT)
            throw new IOException("Module không tương thích.");
        long bytes = module.getLong("size");
        String hash = module.getString("sha256");
        CatalogPolicy.validate(buildId, BuildConfig.VERSION_CODE, signer,
                json.getString("buildId"), json.getInt("hostVersionCode"),
                json.getString("hostSigningSha256"), hash, bytes);
        InstallStatusReceiver.report(context, "Đang tải " + spec.title + " từ GitHub…");
        HttpsURLConnection connection = connect(CatalogPolicy.location(buildId, spec.filename));
        try (InputStream in = connection.getInputStream();
             FileOutputStream out = new FileOutputStream(target)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[32768];
            long total = 0;
            int n;
            while ((n = in.read(buffer)) != -1) {
                total += n;
                if (total > bytes || total > CatalogPolicy.MAX_APK)
                    throw new IOException("Kích thước APK sai.");
                digest.update(buffer, 0, n);
                out.write(buffer, 0, n);
            }
            if (total != bytes || !hash.equals(hex(digest.digest())))
                throw new IOException("SHA-256 hoặc kích thước APK không khớp danh mục.");
        } finally { connection.disconnect(); }
        // Identity parser rejects base APKs. Android independently verifies APK signing and version.
        ApkIdentity.requireSplit(target,spec.id);
    }

    private static byte[] readMetadata(String buildId) throws IOException {
        HttpsURLConnection connection = connect(CatalogPolicy.location(buildId, "catalog.json"));
        try (InputStream in = connection.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int n;
            while ((n = in.read(buffer)) != -1) {
                if (out.size() + n > MAX_JSON) throw new IOException("Danh mục quá lớn.");
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        } finally { connection.disconnect(); }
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
