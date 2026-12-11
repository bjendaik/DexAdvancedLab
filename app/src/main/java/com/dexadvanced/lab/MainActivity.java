package com.dexadvanced.lab;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private static final int PICK_APK = 10;
    private static final int BG = Color.rgb(242,245,249), INK = Color.rgb(23,37,58);
    private LinearLayout body;
    private String page = "Overview";
    private final Runnable refresh = this::render;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) page = state.getString("page", "Overview");
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body);
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            body.setPadding(dp(20) + bars.left, dp(20) + bars.top, dp(20) + bars.right, dp(20) + bars.bottom);
            return insets;
        });
        setContentView(scroll);
        render();
    }

    @Override protected void onResume() { super.onResume(); InstallStatusReceiver.listener = refresh; render(); }
    @Override protected void onPause() { if (InstallStatusReceiver.listener == refresh) InstallStatusReceiver.listener = null; super.onPause(); }
    @Override protected void onSaveInstanceState(Bundle state) { state.putString("page", page); super.onSaveInstanceState(state); }

    private void render() {
        if (body == null || isFinishing()) return;
        body.removeAllViews();
        boolean installed = ModuleRegistry.installed(this);
        boolean busy = ModuleInstaller.busy(this);
        text(body, "DexAdvanced Lab", 26, true);
        text(body, BuildConfig.VERSION_NAME + " • Bản thử nghiệm độc lập", 13, false);
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(nav);
        tab(nav, "Overview"); tab(nav, "Modules"); tab(nav, "Settings");
        if (installed) button(body, "Mở Test Module", true, this::openModule);
        LinearLayout card = card();
        if ("Modules".equals(page)) {
            text(card, "Module Center", 21, true);
            text(card, "Test Module", 19, true);
            text(card, installed ? "Đã cài đặt — chỉ có trong Lab" : "Chưa cài đặt", 15, false);
            text(card, "Phiên bản: " + BuildConfig.VERSION_NAME + " • Chỉ tương thích build này", 13, false);
            button(card, "Chi tiết", true, () -> new AlertDialog.Builder(this)
                    .setTitle("Test Module")
                    .setMessage("Module thử nghiệm split APK. Tải từ danh mục GitHub khớp build, kiểm tra SHA-256 và chữ ký Android. Không có biểu tượng riêng, không dùng Shizuku, không thay đổi hệ thống.")
                    .setPositiveButton("Đóng", null).show());
            button(card, installed ? "Gỡ cài đặt" : "Cài đặt từ GitHub", !busy, () -> {
                if (!hasInstallPermission()) return;
                if (ModuleRegistry.installed(this)) {
                    new AlertDialog.Builder(this).setTitle("Gỡ Test Module?")
                            .setMessage("Giữ nguyên ứng dụng chủ Lab.")
                            .setNegativeButton("Hủy", null).setPositiveButton("Gỡ", (d,w) -> ModuleInstaller.request(this, null, true)).show();
                } else {
                    ModuleInstaller.requestDownload(this);
                }
            });
            if (!installed) button(card, "Chọn APK thủ công", !busy, () -> {
                if (!hasInstallPermission()) return;
                Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                startActivityForResult(pick, PICK_APK);
            });
        } else if ("Settings".equals(page)) {
            text(card, "Settings", 21, true);
            text(card, "Package: " + getPackageName(), 14, false);
            text(card, "Build: " + BuildConfig.LAB_BUILD_ID, 12, false);
            text(card, "Cấp quyền cài đặt từ nguồn này nếu Android yêu cầu.", 15, false);
            button(card, "Quyền cài đặt APK", true, this::openPermission);
        } else {
            text(card, "Overview", 21, true);
            text(card, installed ? "1 module đã cài" : "0 module đã cài", 18, true);
            text(card, "Classic và Lab là hai ứng dụng riêng. Giai đoạn này không sử dụng tài nguyên hệ thống chung.", 15, false);
            button(card, "Quản lý Modules", true, () -> { page = "Modules"; render(); });
        }
        LinearLayout status = card();
        text(status, "Trạng thái", 17, true);
        text(status, InstallStatusReceiver.lastStatus(this), 14, false);
        if (busy) text(status, "Có phiên cài đặt đang xử lý.", 13, false);
        if (InstallStatusReceiver.hasConfirmation()) button(status, "Xác nhận cài/gỡ", true, () -> {
            Intent confirm = InstallStatusReceiver.takeConfirmation();
            if (confirm != null) {
                try { startActivity(confirm); }
                catch (RuntimeException e) { InstallStatusReceiver.report(this, "Không mở được xác nhận Android: " + e.getMessage()); }
            }
            render();
        });
        if (ModuleInstaller.canCancel(this)) button(status, "Hủy phiên cài/gỡ", true, () -> new AlertDialog.Builder(this)
                .setTitle("Hủy phiên đang chờ?")
                .setMessage("Chỉ hủy phiên của Lab. Android có thể đã hoàn tất thao tác; hãy kiểm tra trạng thái sau đó.")
                .setNegativeButton("Không", null)
                .setPositiveButton("Hủy phiên", (d,w) -> ModuleInstaller.cancelPending(this)).show());
        button(status, "Làm mới", true, this::render);
    }

    private boolean hasInstallPermission() {
        if (getPackageManager().canRequestPackageInstalls()) return true;
        new AlertDialog.Builder(this).setTitle("Cần quyền cài đặt APK")
                .setMessage("Cho phép DexAdvanced Lab cài ứng dụng từ nguồn này, rồi quay lại thử lại.")
                .setNegativeButton("Hủy", null).setPositiveButton("Mở cài đặt", (d,w) -> openPermission()).show();
        return false;
    }
    private void openPermission() {
        try { startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))); }
        catch (RuntimeException e) { Toast.makeText(this, "Mở quyền cài đặt trong Settings của Android.", Toast.LENGTH_LONG).show(); }
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_APK && resultCode == RESULT_OK && data != null && data.getData() != null) {
            ModuleInstaller.request(this, data.getData(), false);
        }
    }
    private void openModule() {
        if (!ModuleRegistry.installed(this)) { render(); return; }
        try { startActivity(new Intent().setClassName(getPackageName(), ModuleRegistry.TEST_ACTIVITY)); }
        catch (RuntimeException e) { Toast.makeText(this, "Mở lại Lab sau khi Android cài split.", Toast.LENGTH_LONG).show(); }
    }
    private void tab(LinearLayout parent, String name) {
        Button b = new Button(this);
        b.setText(name); b.setAllCaps(false); b.setTextSize(12);
        b.setEnabled(!name.equals(page));
        parent.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        b.setOnClickListener(v -> { page = name; render(); });
    }
    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable bg = new GradientDrawable(); bg.setColor(Color.WHITE); bg.setCornerRadius(dp(16)); c.setBackground(bg);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1,-2);
        params.setMargins(0, dp(12), 0, 0); body.addView(c, params); return c;
    }
    private void button(LinearLayout parent, String title, boolean enabled, Runnable action) {
        Button b = new Button(this); b.setText(title); b.setAllCaps(false); b.setEnabled(enabled);
        parent.addView(b, new LinearLayout.LayoutParams(-1,-2)); b.setOnClickListener(v -> action.run());
    }
    private void text(LinearLayout parent, String title, int sp, boolean bold) {
        TextView t = new TextView(this); t.setText(title); t.setTextColor(INK); t.setTextSize(sp);
        t.setPadding(0,dp(4),0,dp(5)); if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        parent.addView(t, new LinearLayout.LayoutParams(-1,-2));
    }
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
}
