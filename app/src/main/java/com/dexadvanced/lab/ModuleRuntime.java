package com.dexadvanced.lab;

import android.content.Context;
import com.dexadvanced.bridge.ModularFeature;
import com.dexadvanced.sdk.CoreServices;
import com.dexadvanced.sdk.ModuleLifecycle;
import com.dexadvanced.sdk.ModulePlugin;
import java.util.Map;

final class ModuleRuntime {
    private static final ModuleLifecycle M = CoreServices.lifecycle();

    static void start(Context c, ModuleRegistry.Spec s) throws Exception {
        if (s.foregroundOnly) throw new IllegalArgumentException("Open foreground module instead");
        if (!ModuleRegistry.installed(c, s)) throw new IllegalStateException("Not installed");
        if (state(s) == ModuleLifecycle.State.RUNNING) return;
        ModulePlugin plugin;
        if (s.pluginClass != null) {
            plugin = Class.forName(s.pluginClass, true, c.getClassLoader())
                    .asSubclass(ModulePlugin.class).getDeclaredConstructor().newInstance();
        } else {
            ModularFeature feature = ModuleRegistry.loadFeature(c, s);
            if (feature == null) throw new IllegalStateException("Module feature entrypoint unavailable");
            plugin = feature.createPlugin(c.getApplicationContext());
            if (plugin == null) throw new IllegalStateException("Module has no startable background plugin");
        }
        M.start(s.id, s.resources, plugin);
    }

    static void stop(ModuleRegistry.Spec s) throws Exception {
        M.stop(s.id);
    }

    static ModuleLifecycle.State state(ModuleRegistry.Spec s) {
        return M.state(s.id);
    }

    static boolean hasActiveOrQuarantined() {
        return M.hasActiveOrQuarantined();
    }

    static Map<String, String> leases() {
        return M.leases();
    }
}
