package com.dexadvanced.lab;
import android.content.Context;
import com.dexadvanced.sdk.*;
import java.util.Map;
final class ModuleRuntime {
 private static final ModuleLifecycle M=new ModuleLifecycle(new ResourceManager());
 static void start(Context c,ModuleRegistry.Spec s)throws Exception{if(s.foregroundOnly)throw new IllegalArgumentException("Open foreground module instead");if(!ModuleRegistry.installed(c,s))throw new IllegalStateException("Not installed");if(state(s)==ModuleLifecycle.State.RUNNING)return;M.start(s.id,s.resources,Class.forName(s.pluginClass,true,c.getClassLoader()).asSubclass(ModulePlugin.class).getDeclaredConstructor().newInstance());}
 static void stop(ModuleRegistry.Spec s)throws Exception{M.stop(s.id);}
 static ModuleLifecycle.State state(ModuleRegistry.Spec s){return M.state(s.id);}
 static Map<String,String> leases(){return M.leases();}
}
