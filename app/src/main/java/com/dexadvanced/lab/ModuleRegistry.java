package com.dexadvanced.lab;

import android.content.Context;
import android.content.pm.PackageManager;
import com.dexadvanced.bridge.ModularFeature;
import com.dexadvanced.sdk.ResourceCatalog;
import java.util.*;

public final class ModuleRegistry {
    public static final String HOST = "com.dexadvanced.app.lab";
    public static final String TEST_ID = "testmodule";
    public static final String TEST_ACTIVITY = "com.dexadvanced.lab.testmodule.TestActivity";

    public enum Kind { MODULAR_FEATURE, FOREGROUND_READONLY, MOCK_REGRESSION }

    public static final class Spec {
        public final String id;
        public final String title;
        public final int titleRes;
        public final int descriptionRes;
        public final int iconRes;
        public final String filename;
        public final String entryClass;
        public final String pluginClass;
        public final String activityClass;
        public final Set<String> resources;
        public final Set<String> permissions;
        public final Set<String> capabilities;
        public final boolean foregroundOnly;
        public final Kind kind;

        Spec(String id, String title, int titleRes, int descriptionRes, int iconRes,
             String entryClass, String pluginClass, String activityClass,
             Set<String> resources, Set<String> permissions, Set<String> capabilities,
             Kind kind) {
            this.id = id;
            this.title = title;
            this.titleRes = titleRes;
            this.descriptionRes = descriptionRes;
            this.iconRes = iconRes;
            this.filename = "DexAdvancedLab-" + id + ".apk";
            this.entryClass = entryClass;
            this.pluginClass = pluginClass;
            this.activityClass = activityClass;
            this.resources = Set.copyOf(resources);
            this.permissions = Set.copyOf(permissions);
            this.capabilities = Set.copyOf(capabilities);
            this.kind = kind;
            this.foregroundOnly = kind == Kind.FOREGROUND_READONLY;
        }
    }

    public static final List<Spec> REAL_SPECS = List.of(
            new Spec(
                    "displaycontrol", "Display Control", R.string.nav_display, R.string.desc_displaycontrol, R.drawable.ic_display,
                    "com.dexadvanced.lab.displaycontrol.DisplayFeatureEntry",
                    null, null,
                    Set.of(
                            ResourceCatalog.DISPLAY_EXTERNAL_MODE,
                            ResourceCatalog.DISPLAY_EXTERNAL_PACING,
                            ResourceCatalog.DISPLAY_EXTERNAL_BRIGHTNESS,
                            ResourceCatalog.DISPLAY_PHONE_REFRESH,
                            ResourceCatalog.DISPLAY_PHONE_SCALE
                    ),
                    Set.of("Shizuku (UID 2000)", "POST_NOTIFICATIONS"),
                    Set.of("display.mode", "display.scale", "display.refresh", "display.ddc", "display.high_refresh"),
                    Kind.MODULAR_FEATURE
            ),
            new Spec(
                    "bypass", "Battery Protection", R.string.nav_charging, R.string.desc_bypass, R.drawable.ic_battery,
                    "com.dexadvanced.lab.bypass.BypassFeatureEntry",
                    null, null,
                    Set.of(ResourceCatalog.POWER_BATTERY_PROTECTION),
                    Set.of("Shizuku (UID 2000)", "POST_NOTIFICATIONS"),
                    Set.of("battery.power_monitor", "battery.protection_limit", "battery.wired_dex_auto"),
                    Kind.MODULAR_FEATURE
            ),
            new Spec(
                    "phonemirror", "PhoneMirror", R.string.nav_phone_mirror, R.string.desc_phonemirror, R.drawable.ic_phone_mirror,
                    "com.dexadvanced.lab.phonemirror.PhoneMirrorFeatureEntry",
                    null, null,
                    Set.of(
                            ResourceCatalog.DISPLAY_VIRTUAL_MIRROR,
                            ResourceCatalog.INPUT_INJECTION_PHONE,
                            ResourceCatalog.OVERLAY_WINDOW
                    ),
                    Set.of("Shizuku (UID 2000)", "SYSTEM_ALERT_WINDOW"),
                    Set.of("mirror.virtual", "mirror.screencap", "mirror.pip_overlay", "mirror.dex_screen_off"),
                    Kind.MODULAR_FEATURE
            ),
            new Spec(
                    "multimonitor", "Multi Monitor", R.string.nav_multi_monitor, R.string.desc_multimonitor, R.drawable.ic_multi_monitor,
                    "com.dexadvanced.lab.multimonitor.MultiMonitorFeatureEntry",
                    null, null,
                    Set.of(
                            ResourceCatalog.DISPLAY_WIRELESS_MIRACAST,
                            ResourceCatalog.DISPLAY_POINTER_LAYOUT
                    ),
                    Set.of("Shizuku (UID 2000)", "ACCESS_WIFI_STATE"),
                    Set.of("multimonitor.miracast", "multimonitor.pointer_layout", "multimonitor.wired_recovery"),
                    Kind.MODULAR_FEATURE
            ),
            new Spec(
                    "dexweb", "DeX Web", R.string.nav_dex_web, R.string.desc_dexweb, R.drawable.ic_dex_web,
                    "com.dexadvanced.lab.dexweb.DexWebFeatureEntry",
                    null, null,
                    Set.of(ResourceCatalog.DISPLAY_VIRTUAL_DEXWEB),
                    Set.of("Shizuku (UID 2000)", "INTERNET", "POST_NOTIFICATIONS"),
                    Set.of("dexweb.lan_stream", "dexweb.virtual_display", "dexweb.file_transfer"),
                    Kind.MODULAR_FEATURE
            ),
            new Spec(
                    "spen", "S Pen Air Mouse", R.string.nav_spen, R.string.desc_spen, R.drawable.ic_pen,
                    "com.dexadvanced.lab.spen.SpenFeatureEntry",
                    null, null,
                    Set.of(
                            ResourceCatalog.BLUETOOTH_SPEN,
                            ResourceCatalog.INPUT_VIRTUAL_MOUSE
                    ),
                    Set.of("Shizuku (UID 2000)", "BLUETOOTH_CONNECT", "POST_NOTIFICATIONS"),
                    Set.of("spen.air_mouse", "spen.uhid_uinput"),
                    Kind.MODULAR_FEATURE
            ),
            new Spec(
                    "batterymonitor", "Battery Monitor", R.string.battery_module_title, R.string.desc_batterymonitor, R.drawable.ic_battery,
                    null, null, "com.dexadvanced.lab.batterymonitor.BatteryActivity",
                    Set.of(),
                    Set.of(),
                    Set.of("battery.readonly_telemetry"),
                    Kind.FOREGROUND_READONLY
            ),
            new Spec(
                    "displayinventory", "Display Inventory", R.string.display_inventory_title, R.string.desc_displayinventory, R.drawable.ic_display,
                    null, null, "com.dexadvanced.lab.displayinventory.DisplayActivity",
                    Set.of(),
                    Set.of(),
                    Set.of("display.readonly_inventory"),
                    Kind.FOREGROUND_READONLY
            )
    );

    public static final List<Spec> MOCK_SPECS = List.of(
            new Spec(
                    TEST_ID, "Module A", R.string.test_module_title, R.string.desc_mock, R.drawable.ic_dashboard,
                    null, "com.dexadvanced.lab.testmodule.TestPlugin", TEST_ACTIVITY,
                    Set.of(ResourceCatalog.MOCK_DISPLAY), Set.of(), Set.of("mock.test"),
                    Kind.MOCK_REGRESSION
            ),
            new Spec(
                    "conflictmodule", "Module B", R.string.conflict_module_title, R.string.desc_mock, R.drawable.ic_dashboard,
                    null, "com.dexadvanced.lab.conflictmodule.ConflictPlugin", "com.dexadvanced.lab.conflictmodule.ConflictActivity",
                    Set.of(ResourceCatalog.MOCK_DISPLAY), Set.of(), Set.of("mock.conflict"),
                    Kind.MOCK_REGRESSION
            ),
            new Spec(
                    "freemodule", "Module C", R.string.free_module_title, R.string.desc_mock, R.drawable.ic_dashboard,
                    null, "com.dexadvanced.lab.freemodule.FreePlugin", "com.dexadvanced.lab.freemodule.FreeActivity",
                    Set.of(ResourceCatalog.MOCK_CAMERA), Set.of(), Set.of("mock.free"),
                    Kind.MOCK_REGRESSION
            )
    );

    public static final List<Spec> ALL;
    static {
        List<Spec> combined = new ArrayList<>(REAL_SPECS);
        combined.addAll(MOCK_SPECS);
        ALL = Collections.unmodifiableList(combined);
    }

    public static List<Spec> visibleSpecs() {
        return BuildConfig.INCLUDE_MOCK_MODULES ? ALL : REAL_SPECS;
    }

    public static Spec find(String id) {
        if (id == null) return null;
        for (Spec s : ALL) if (s.id.equals(id)) return s;
        return null;
    }

    static boolean contains(String[] splits, String id) {
        return splits != null && Arrays.asList(splits).contains(id);
    }

    public static boolean installed(Context c) { return installed(c, find(TEST_ID)); }

    public static boolean installed(Context c, Spec s) {
        if (s == null) return false;
        try {
            return contains(c.getPackageManager().getPackageInfo(c.getPackageName(), 0).splitNames, s.id);
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static ModularFeature loadFeature(Context c, Spec s) {
        if (s == null || s.entryClass == null || !installed(c, s)) return null;
        try {
            Class<?> clazz = Class.forName(s.entryClass, true, c.getClassLoader());
            return clazz.asSubclass(ModularFeature.class).getDeclaredConstructor().newInstance();
        } catch (Throwable ignored) {
            return null;
        }
    }
}
