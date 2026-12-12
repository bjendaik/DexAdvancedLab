package com.dexadvanced.lab.displayinventory;
import android.app.Activity;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
public final class DisplayActivity extends Activity {
 private DisplayManager manager; private LinearLayout body; private boolean resumed,registered;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final Runnable refresh=this::render;
 private final DisplayManager.DisplayListener listener=new DisplayManager.DisplayListener(){
 public void onDisplayAdded(int id){schedule();} public void onDisplayRemoved(int id){schedule();} public void onDisplayChanged(int id){schedule();}
 };
 public void onCreate(Bundle b){super.onCreate(b);manager=getSystemService(DisplayManager.class);ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setBackgroundColor(0xfff2f5f9);scroll.addView(body);scroll.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets x=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());body.setPadding(20+x.left,20+x.top,20+x.right,20+x.bottom);return i;});setContentView(scroll);}
 protected void onResume(){super.onResume();resumed=true;if(manager!=null)try{manager.registerDisplayListener(listener,handler);registered=true;}catch(RuntimeException e){registered=false;}render();}
 protected void onPause(){resumed=false;handler.removeCallbacks(refresh);if(registered){try{manager.unregisterDisplayListener(listener);}finally{registered=false;}}super.onPause();}
 private void schedule(){if(resumed){handler.removeCallbacks(refresh);handler.postDelayed(refresh,200);}}
 private void text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xff17253a);t.setPadding(8,10,8,10);body.addView(t);}
 private void button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());body.addView(b);}
 private static String rate(float hz){return Float.isFinite(hz)&&hz>0?String.format(Locale.ROOT,"%.2f Hz",hz):"—";}
 private static String mode(Display.Mode m){return m==null?"—":m.getPhysicalWidth()+" × "+m.getPhysicalHeight()+" · "+rate(m.getRefreshRate())+" · Mode "+m.getModeId();}
 private void render(){if(!resumed||isFinishing())return;body.removeAllViews();text("Display Inventory",26);text("Chỉ đọc dữ liệu Android · Không cần Shizuku",14);button("Làm mới",this::render);if(!registered)text("Theo dõi tự động không khả dụng",14);
 try{Display[] screens=manager.getDisplays();Arrays.sort(screens,Comparator.comparingInt(Display::getDisplayId));text(screens.length+" màn hình Android công bố",18);for(Display d:screens){try{if(!d.isValid())continue;Display.Mode active=d.getMode();text("Display "+d.getDisplayId()+" · "+d.getName(),21);text(d.getDisplayId()==Display.DEFAULT_DISPLAY?"Màn hình mặc định":"Màn hình bổ sung (chưa xác định loại)",14);android.hardware.display.DeviceProductInfo p=d.getDeviceProductInfo();if(p!=null)text("Model: "+p.getName(),15);text("Chế độ hiện tại: "+mode(active)+"\nTần số Android báo: "+rate(d.getRefreshRate()),16);Display.Mode[] modes=d.getSupportedModes();Arrays.sort(modes,Comparator.comparingLong((Display.Mode m)->(long)m.getPhysicalWidth()*m.getPhysicalHeight()).reversed().thenComparing(Comparator.comparingDouble((Display.Mode m)->m.getRefreshRate()).reversed()));text("Chế độ được công bố ("+modes.length+")",16);for(Display.Mode m:modes)text((active!=null&&active.getModeId()==m.getModeId()?"● Đang dùng: ":"○ ")+mode(m),14);}catch(RuntimeException e){text("Màn hình không đọc được hoặc vừa ngắt kết nối",14);}}}catch(RuntimeException e){text("Không đọc được danh sách màn hình. Thử làm mới.",16);}text("Pixel của mode không phải kích thước cửa sổ. Mode được công bố không đảm bảo có thể ép tần số. ID có thể đổi khi kết nối lại.",13);button("Quay lại DexAdvanced Lab",this::finish);}
}
