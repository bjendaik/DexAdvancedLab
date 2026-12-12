package com.dexadvanced.lab;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import com.chargingdisplay.test.BatteryTrial;
import com.dexadvanced.sdk.CoreServices;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class ModuleInstaller {
    private static final long MAX_APK = CatalogPolicy.MAX_APK;
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor();
    private static volatile boolean working;
    private static volatile int downloadProgress = -1;

    private ModuleInstaller() {}

    static boolean busy(Context c) {
        if (working) return true;
        try {
            for (PackageInstaller.SessionInfo session : c.getPackageManager().getPackageInstaller().getMySessions())
                if (c.getPackageName().equals(session.getAppPackageName())) return true;
        } catch (RuntimeException ignored) {}
        return false;
    }

    static int progressPercent() { return downloadProgress; }

    static boolean packageMutationBlocked(Context c) {
        return ModuleRuntime.hasActiveOrQuarantined()
                || CoreServices.recovery().hasPendingOrCorrupted(c.getApplicationContext());
    }

    static void request(Context context, ModuleRegistry.Spec spec, Uri source, boolean remove) {
        requestInternal(context, spec, source, remove, false);
    }

    static void requestDownload(Context context, ModuleRegistry.Spec spec) {
        requestInternal(context, spec, null, false, true);
    }

    static boolean canCancel(Context c) { return !working && busy(c); }

    static synchronized void cancelPending(Context context) {
        Context c = context.getApplicationContext();
        if (working) return;
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        try {
            for (PackageInstaller.SessionInfo session : pi.getMySessions()) {
                if (c.getPackageName().equals(session.getAppPackageName()))
                    pi.abandonSession(session.getSessionId());
            }
            InstallStatusReceiver.clearConfirmation();
            InstallStatusReceiver.report(c, "Đã yêu cầu hủy phiên Lab. Kiểm tra lại trạng thái.");
        } catch (RuntimeException e) {
            InstallStatusReceiver.report(c, "Không hủy được phiên: " + e.getMessage());
        }
    }

    private static synchronized void requestInternal(Context context, ModuleRegistry.Spec spec, Uri source, boolean remove, boolean download) {
        Context c = context.getApplicationContext();
        if (busy(c)) { InstallStatusReceiver.report(c, "Một phiên cài đặt đang chờ xử lý."); return; }
        if (packageMutationBlocked(c)) {
            InstallStatusReceiver.report(c, c.getString(R.string.module_blocked_active_or_recovery));
            return;
        }
        if (!BatteryTrial.reservePackageChange(c)) {
            InstallStatusReceiver.report(c, "Không thể khóa thao tác gói khi phiên bảo vệ pin đang hoạt động.");
            return;
        }
        working = true;
        downloadProgress = download ? 0 : -1;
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
                if (packageMutationBlocked(c))
                    throw new IllegalStateException(c.getString(R.string.module_blocked_active_or_recovery));
                if (remove && !ModuleRegistry.installed(c, spec)) throw new IOException("Module chưa cài.");
                if (remove) ModuleRuntime.stop(spec);
                if (!remove) {
                    staged = File.createTempFile("lab-split-", ".apk", c.getCacheDir());
                    if (download) {
                        InstallStatusReceiver.report(c, "Đang kiểm tra danh mục GitHub…");
                        ModuleCatalog.download(c, spec, staged, pct -> {
                            downloadProgress = pct;
                            InstallStatusReceiver.refresh();
                        });
                    } else {
                        if (source == null) throw new IOException("Chưa chọn APK.");
                        try (InputStream in = c.getContentResolver().openInputStream(source);
                             OutputStream out = new FileOutputStream(staged)) {
                            if (in == null) throw new IOException("Không mở được APK.");
                            copy(in, out);
                        }
                        ApkIdentity.requireSplit(staged, spec.id);
                    }
                }
                PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
                        PackageInstaller.SessionParams.MODE_INHERIT_EXISTING);
                params.setAppPackageName(c.getPackageName());
                params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
                sessionId = pi.createSession(params);
                try (PackageInstaller.Session session = pi.openSession(sessionId)) {
                    if (remove) {
                        session.removeSplit(spec.id);
                    } else {
                        try (InputStream in = new FileInputStream(staged);
                             OutputStream out = session.openWrite(spec.id + ".apk", 0, staged.length())) {
                            copy(in, out);
                            session.fsync(out);
                        }
                    }
                    Intent callback = new Intent(c, InstallStatusReceiver.class)
                            .setAction(InstallStatusReceiver.ACTION);
                    PendingIntent status = PendingIntent.getBroadcast(c, sessionId, callback,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
                    InstallStatusReceiver.report(c, "Đang yêu cầu Android xác nhận…");
                    if (!remove) InstallStatusReceiver.setPendingOpen(c, spec.id);
                    session.commit(status.getIntentSender());
                    committed = true;
                }
            } catch (Exception | LinkageError e) {
                InstallStatusReceiver.report(c, "Không thành công: " + e.getMessage());
            } finally {
                if (sessionId != -1 && !committed) {
                    try { pi.abandonSession(sessionId); } catch (RuntimeException ignored) {}
                }
                if (staged != null) staged.delete();
                BatteryTrial.releasePackageChange();
                downloadProgress = -1;
                working = false;
                InstallStatusReceiver.refresh();
            }
        });
    }

    static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[32768];
        long total = 0;
        int n;
        while ((n = in.read(buffer)) != -1) {
            total += n;
            if (total > MAX_APK) throw new IOException("APK vượt giới hạn kích thước cho phép.");
            out.write(buffer, 0, n);
        }
    }
}
