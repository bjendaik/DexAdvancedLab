package com.dexadvanced.lab;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.view.WindowInsets;
import android.widget.*;
import com.dexadvanced.sdk.ModuleLifecycle;
public final class MainActivity extends Activity {
 private LinearLayout body; private String page="Overview",picked; private final Runnable refresh=this::render;
 @Override public void onCreate(Bundle b){super.onCreate(b);if(b!=null){page=b.getString("page","Overview");picked=b.getString("picked");}ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setBackgroundColor(0xfff2f5f9);scroll.addView(body);scroll.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());body.setPadding(24+bars.left,24+bars.top,24+bars.right,24+bars.bottom);return i;});setContentView(scroll);render();}
 @Override protected void onResume(){super.onResume();InstallStatusReceiver.listener=refresh;render();}
 @Override protected void onPause(){if(InstallStatusReceiver.listener==refresh)InstallStatusReceiver.listener=null;super.onPause();}
 @Override protected void onSaveInstanceState(Bundle b){b.putString("page",page);b.putString("picked",picked);super.onSaveInstanceState(b);}
 private void text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xff17253a);t.setPadding(8,12,8,12);body.addView(t);}
 private void btn(String s,boolean enabled,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setEnabled(enabled);body.addView(b);b.setOnClickListener(v->r.run());}
 private void render(){if(body==null||isFinishing())return;body.removeAllViews();boolean busy=ModuleInstaller.busy(this);text("DexAdvanced Lab "+BuildConfig.VERSION_NAME,24);
 for(String tab:new String[]{"Overview","Modules","Settings"})btn(tab,!page.equals(tab),()->{page=tab;render();});
 if(page.equals("Settings")){
 text("SDK API 1 | "+getPackageName(),16);
 text("Version code: "+BuildConfig.VERSION_CODE,14);
 try{text("Signing SHA-256: "+ModuleCatalog.installedSigner(this),13);}catch(Exception e){text("Cannot read signing certificate",13);}
 SharedPreferences prefs=getSharedPreferences("lab_upgrade",MODE_PRIVATE);
 text("Upgrade marker: "+prefs.getString("marker","Not created"),18);
 btn("Create upgrade marker",!busy && !prefs.contains("marker"),()->{prefs.edit().putString("marker",java.util.UUID.randomUUID().toString()).apply();render();});
 text("The marker must survive updating Lab without uninstalling.",14);
 btn("Core Shizuku / Notifications",!busy,()->startActivity(new Intent(this,CoreStatusActivity.class)));
 btn("Allow APK installation",true,this::permission);
 }
 else if(page.equals("Overview")){int n=0,r=0;for(ModuleRegistry.Spec s:ModuleRegistry.ALL)if(ModuleRegistry.installed(this,s)){n++;if(ModuleRuntime.state(s)==ModuleLifecycle.State.RUNNING)r++;btn("Open "+s.title,!busy,()->open(s));}text(n+"/"+ModuleRegistry.ALL.size()+" installed | "+r+" running",18);}
 else {text("Module Center — Display, Battery and regression modules",18);for(ModuleRegistry.Spec s:ModuleRegistry.ALL){boolean installed=ModuleRegistry.installed(this,s);ModuleLifecycle.State state=ModuleRuntime.state(s);text(s.title+" | "+(s.foregroundOnly?"Read-only foreground screen":s.resources)+" | "+(installed?(s.foregroundOnly?"Installed":state):"Not installed"),19);
 if(installed){btn("Open "+s.title,!busy,()->open(s));if(!s.foregroundOnly)btn(state==ModuleLifecycle.State.STOPPED?"Start "+s.title:"Stop / retry cleanup "+s.title,!busy,()->{try{if(state==ModuleLifecycle.State.STOPPED)ModuleRuntime.start(this,s);else ModuleRuntime.stop(s);InstallStatusReceiver.report(this,s.title+" "+ModuleRuntime.state(s));}catch(Exception|LinkageError e){InstallStatusReceiver.report(this,e.getMessage());}render();});btn("Uninstall "+s.title,!busy,()->{if(allowed())new AlertDialog.Builder(this).setTitle("Remove "+s.title+"?").setMessage("Other splits remain installed. Android may restart Lab.").setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,w)->ModuleInstaller.request(this,s,null,true)).show();});}
 else {btn("Install "+s.title+" from GitHub",!busy,()->{if(allowed())ModuleInstaller.requestDownload(this,s);});btn("Choose APK for "+s.title,!busy,()->{if(allowed()){picked=s.id;startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),10);}});}}}
 text("Resource Manager: "+ModuleRuntime.leases(),17);text(InstallStatusReceiver.lastStatus(this),14);
 if(InstallStatusReceiver.hasConfirmation())btn("Confirm install / removal",true,()->{Intent i=InstallStatusReceiver.takeConfirmation();if(i!=null)try{startActivity(i);}catch(RuntimeException e){InstallStatusReceiver.report(this,e.getMessage());}render();});
 if(ModuleInstaller.canCancel(this))btn("Cancel pending session",true,()->ModuleInstaller.cancelPending(this));btn("Refresh",true,this::render);}
 private boolean allowed(){if(getPackageManager().canRequestPackageInstalls())return true;permission();return false;}
 private void permission(){startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}
 private void open(ModuleRegistry.Spec s){try{startActivity(new Intent().setClassName(getPackageName(),s.activityClass));}catch(RuntimeException e){InstallStatusReceiver.report(this,e.getMessage());}}
 @Override protected void onActivityResult(int r,int result,Intent data){super.onActivityResult(r,result,data);if(r==10&&result==RESULT_OK&&data!=null&&data.getData()!=null){ModuleRegistry.Spec s=ModuleRegistry.find(picked);picked=null;if(s!=null)ModuleInstaller.request(this,s,data.getData(),false);}}
}
