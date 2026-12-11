package com.dexadvanced.lab;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.widget.*;
import com.dexadvanced.shizuku.ShizukuAccess;
import com.dexadvanced.shizuku.ShizukuStatus;
import com.dexadvanced.notifications.ActivityNotifications;

/** Owner-initiated connection diagnostics, no privileged operations or services. */
public final class CoreStatusActivity extends Activity {
 private LinearLayout body;
 private AutoCloseable observation;
 private boolean resumed;
 @Override public void onCreate(Bundle b) {
  super.onCreate(b);
  ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
  body.setBackgroundColor(0xfff2f5f9);scroll.addView(body);
  scroll.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets x=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());body.setPadding(24+x.left,24+x.top,24+x.right,24+x.bottom);return i;});
  setContentView(scroll);
 }
 @Override protected void onResume() {
  super.onResume();resumed=true;
  observation=ShizukuAccess.INSTANCE.observeStatus(s->{if(resumed)render();});
  render();
 }
 @Override protected void onPause() {
  resumed=false;
  if(observation!=null){try{observation.close();}catch(Exception ignored){}observation=null;}
  super.onPause();
 }
 private void text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xff17253a);t.setPadding(8,12,8,12);body.addView(t);}
 private void button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());body.addView(b);}
 private void render(){
  if(!resumed||isFinishing())return;body.removeAllViews();
  text("Core services · Beta foundation",24);
  ShizukuStatus status=ShizukuAccess.INSTANCE.status();
  text("Shizuku: "+status.getLabel(this),18);
  text("Chỉ kiểm tra kết nối và quyền. Không chạy lệnh shell, không đổi thiết lập.",14);
  button("Yêu cầu quyền Shizuku",()->{Toast.makeText(this,ShizukuAccess.INSTANCE.requestPermission(this).name(),Toast.LENGTH_SHORT).show();render();});
  button("Mở Shizuku Manager",()->Toast.makeText(this,ShizukuAccess.INSTANCE.openManager(this).name(),Toast.LENGTH_SHORT).show());
  text("Notifications: "+(ActivityNotifications.enabled(this)?"Enabled":"Disabled"),18);
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
    button("Cấp quyền thông báo",()->requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},910));
  button("Hiện thông báo thử",()->{
    if(!ActivityNotifications.enabled(this)){Toast.makeText(this,"Notifications disabled",Toast.LENGTH_SHORT).show();return;}
    ActivityNotifications.setNotice(this,ActivityNotifications.Slot.UPDATE,new ActivityNotifications.Entry("DexAdvanced Lab","Core notification test",null));
  });
  button("Xóa thông báo thử",()->ActivityNotifications.setNotice(this,ActivityNotifications.Slot.UPDATE,null));
  button("Làm mới",this::render);
  button("Quay lại",this::finish);
 }
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);render();}
 @Override protected void onStop(){ActivityNotifications.setNotice(this,ActivityNotifications.Slot.UPDATE,null);super.onStop();}
}
