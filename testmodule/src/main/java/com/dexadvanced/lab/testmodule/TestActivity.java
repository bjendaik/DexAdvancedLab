package com.dexadvanced.lab.testmodule;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class TestActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(Color.rgb(242,245,249));
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad,pad,pad,pad);
        layout.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            layout.setPadding(pad + bars.left, pad + bars.top, pad + bars.right, pad + bars.bottom);
            return insets;
        });
        TextView title = new TextView(this);
        title.setText("Test Module");
        title.setTextSize(28);
        title.setTextColor(Color.rgb(23,37,58));
        layout.addView(title);
        TextView detail = new TextView(this);
        detail.setText("Đã mở thành công mã của Dynamic Feature.\n\nModule này thuộc DexAdvanced Lab, không có launcher riêng, không dùng Shizuku và không thay đổi cài đặt hệ thống.\n\nPackage: " + getPackageName());
        detail.setTextSize(16);
        detail.setTextColor(Color.rgb(23,37,58));
        layout.addView(detail);
        Button back = new Button(this);
        back.setAllCaps(false);
        back.setText("Quay về DexAdvanced Lab");
        back.setOnClickListener(v -> finish());
        layout.addView(back);
        setContentView(layout);
    }
}
