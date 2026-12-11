package com.dexadvanced.lab;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import java.util.*;
public final class ModuleRegistry {
 public static final String HOST="com.dexadvanced.app.lab", TEST_ID="testmodule", TEST_ACTIVITY="com.dexadvanced.lab.testmodule.TestActivity";
 public static final class Spec {
 public final String id,title,filename,pluginClass,activityClass; public final Set<String> resources; public final boolean foregroundOnly;
 Spec(String id,String title,String name,String resource){this.id=id;this.title=title;filename="DexAdvancedLab-"+id+".apk";String prefix="com.dexadvanced.lab."+id+"."+name;foregroundOnly=resource==null;pluginClass=foregroundOnly?null:prefix+"Plugin";activityClass=prefix+"Activity";resources=foregroundOnly?Set.of():Set.of(resource);}
 }
 public static final List<Spec> ALL=List.of(new Spec(TEST_ID,"Module A","Test","mock.display"),new Spec("conflictmodule","Module B","Conflict","mock.display"),new Spec("freemodule","Module C","Free","mock.camera"),new Spec("batterymonitor","Battery Monitor","Battery",null),new Spec("displayinventory","Display Inventory","Display",null));
 public static Spec find(String id){for(Spec s:ALL)if(s.id.equals(id))return s;return null;}
 static boolean contains(String[] splits,String id){return splits!=null&&Arrays.asList(splits).contains(id);}
 public static boolean installed(Context c){return installed(c,ALL.get(0));}
 public static boolean installed(Context c,Spec s){try{return contains(c.getPackageManager().getPackageInfo(c.getPackageName(),0).splitNames,s.id);}catch(PackageManager.NameNotFoundException e){return false;}}
}
