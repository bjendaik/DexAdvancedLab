package com.dexadvanced.lab;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

public final class InstallStatusReceiver extends BroadcastReceiver {
    static final String ACTION = "com.dexadvanced.app.lab.INSTALL_STATUS";
    private static final String PENDING_OPEN = "pending_open_module";
    private static volatile Intent confirmation;
    static volatile Runnable listener;

    static void setPendingOpen(Context c, String moduleId) {
        c.getSharedPreferences("lab", Context.MODE_PRIVATE).edit()
                .putString(PENDING_OPEN, moduleId).apply();
    }

    /** Returns the module that was just installed, once, so the host can open it automatically. */
    static String consumePendingOpen(Context c) {
        android.content.SharedPreferences prefs =
                c.getSharedPreferences("lab", Context.MODE_PRIVATE);
        String id = prefs.getString(PENDING_OPEN, null);
        if (id != null) prefs.edit().remove(PENDING_OPEN).apply();
        return id;
    }

    /** Reads the pending module without clearing it; used while Android still awaits confirmation. */
    static String pendingOpen(Context c) {
        return c.getSharedPreferences("lab", Context.MODE_PRIVATE).getString(PENDING_OPEN, null);
    }

    static void clearPendingOpen(Context c) {
        c.getSharedPreferences("lab", Context.MODE_PRIVATE).edit()
                .remove(PENDING_OPEN).apply();
    }

    static void refresh() {
        new Handler(Looper.getMainLooper()).post(() -> {
            Runnable callback = listener;
            if (callback != null) callback.run();
        });
    }
    static String lastStatus(Context c) {
        return c.getSharedPreferences("lab", Context.MODE_PRIVATE)
                .getString("status", "Chưa có thao tác cài đặt.");
    }
    static void report(Context c, String message) {
        c.getSharedPreferences("lab", Context.MODE_PRIVATE).edit().putString("status", message).commit();
        refresh();
    }
    static Intent takeConfirmation() {
        Intent value = confirmation;
        confirmation = null;
        return value;
    }
    static boolean hasConfirmation() { return confirmation != null; }
    static void clearConfirmation() { confirmation = null; }

    @Override public void onReceive(Context context, Intent intent) {
        if (!ACTION.equals(intent.getAction())) return;
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            confirmation = Build.VERSION.SDK_INT >= 33
                    ? intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class)
                    : intent.getParcelableExtra(Intent.EXTRA_INTENT);
            report(context, confirmation == null ? "Android không trả về màn hình xác nhận."
                    : "Nhấn Xác nhận cài/gỡ để tiếp tục.");
        } else {
            confirmation = null;
            String details = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            if (status != PackageInstaller.STATUS_SUCCESS) clearPendingOpen(context);
            report(context, status == PackageInstaller.STATUS_SUCCESS
                    ? "Android báo thành công. Kiểm tra lại trạng thái module."
                    : "Android từ chối/hủy (" + status + "): " + (details == null ? "" : details));
        }
    }
}
