package com.dexadvanced.lab;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

final class ModuleInstaller {
    private static final long MAX_APK = 16L * 1024 * 1024;
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor();
    private static volatile boolean working;
    private ModuleInstaller() {}

    static boolean busy(Context c) {
        if (working) return true;
        try {
            for (PackageInstaller.SessionInfo session : c.getPackageManager().getPackageInstaller().getMySessions())
                if (c.getPackageName().equals(session.getAppPackageName())) return true;
        } catch (RuntimeException ignored) {}
        return false;
    }

    static synchronized void request(Context context, Uri source, boolean remove) {
        Context c = context.getApplicationContext();
        if (busy(c)) { InstallStatusReceiver.report(c, "Một phiên cài đặt đang chờ xử lý."); return; }
        working = true;
        WORK.execute(() -> {
            File staged = null;
            PackageInstaller pi = c.getPackageManager().getPackageInstaller();
            int sessionId = -1;
            boolean committed = false;
            try {
                if (!ModuleRegistry.HOST.equals(c.getPackageName()))
                    throw new SecurityException("Không phải DexAdvanced Lab.");
                if (!c.getPackageManager().canRequestPackageInstalls())
                    throw new SecurityException("Chưa cấp quyền cài ứng dụng từ nguồn này.");
                if (remove && !ModuleRegistry.installed(c)) throw new IOException("Module chưa cài.");
                if (!remove) {
                    if (source == null) throw new IOException("Chưa chọn APK.");
                    staged = File.createTempFile("testmodule-", ".apk", c.getCacheDir());
                    try (InputStream in = c.getContentResolver().openInputStream(source);
                         OutputStream out = new FileOutputStream(staged)) {
                        if (in == null) throw new IOException("Không mở được APK.");
                        copy(in, out);
                    }
                    ApkIdentity.requireTestSplit(staged);
                }
                PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
                        PackageInstaller.SessionParams.MODE_INHERIT_EXISTING);
                params.setAppPackageName(c.getPackageName());
                params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
                sessionId = pi.createSession(params);
                try (PackageInstaller.Session session = pi.openSession(sessionId)) {
                    if (remove) {
                        session.removeSplit(ModuleRegistry.TEST_ID);
                    } else {
                        try (InputStream in = new FileInputStream(staged);
                             OutputStream out = session.openWrite("testmodule.apk", 0, staged.length())) {
                            copy(in, out);
                            session.fsync(out);
                        }
                    }
                    Intent callback = new Intent(c, InstallStatusReceiver.class)
                            .setAction(InstallStatusReceiver.ACTION);
                    PendingIntent status = PendingIntent.getBroadcast(c, sessionId, callback,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
                    InstallStatusReceiver.report(c, "Đang yêu cầu Android xác nhận…");
                    session.commit(status.getIntentSender());
                    committed = true;
                }
            } catch (Exception e) {
                InstallStatusReceiver.report(c, "Không thành công: " + e.getMessage());
            } finally {
                if (sessionId != -1 && !committed) {
                    try { pi.abandonSession(sessionId); } catch (RuntimeException ignored) {}
                }
                if (staged != null) staged.delete();
                working = false;
                InstallStatusReceiver.refresh();
            }
        });
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[32768];
        long total = 0;
        int n;
        while ((n = in.read(buffer)) != -1) {
            total += n;
            if (total > MAX_APK) throw new IOException("APK vượt giới hạn 16 MB của bản thử nghiệm.");
            out.write(buffer, 0, n);
        }
    }
}
