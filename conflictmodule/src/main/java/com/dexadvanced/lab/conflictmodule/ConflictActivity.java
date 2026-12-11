package com.dexadvanced.lab.conflictmodule;
import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
public final class ConflictActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);layout.setBackgroundColor(Color.rgb(242,245,249));
        int pad=Math.round(24*getResources().getDisplayMetrics().density);layout.setPadding(pad,pad,pad,pad);
        layout.setOnApplyWindowInsetsListener((v,insets)->{ android.graphics.Insets b=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());layout.setPadding(pad+b.left,pad+b.top,pad+b.right,pad+b.bottom);return insets; });
        TextView t=new TextView(this);t.setText("Module B");t.setTextSize(28);t.setTextColor(Color.rgb(23,37,58));layout.addView(t);
        TextView detail=new TextView(this);detail.setText("Optional split loaded successfully.\n\nDeclared resource: mock.display (mock only).\nUse Start / Stop in Module Center to test lifecycle and conflicts.");detail.setTextSize(16);detail.setTextColor(Color.rgb(23,37,58));layout.addView(detail);
        Button back=new Button(this);back.setAllCaps(false);back.setText("Back to DexAdvanced Lab");back.setOnClickListener(v->finish());layout.addView(back);setContentView(layout);
    }
}
