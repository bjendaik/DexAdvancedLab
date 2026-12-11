package com.dexadvanced.lab;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import java.util.Arrays;

public final class ModuleRegistry {
    public static final String HOST = "com.dexadvanced.app.lab";
    public static final String TEST_ID = "testmodule";
    public static final String TEST_ACTIVITY = "com.dexadvanced.lab.testmodule.TestActivity";

    private ModuleRegistry() {}

    static boolean contains(String[] splits, String id) {
        return splits != null && Arrays.asList(splits).contains(id);
    }

    public static boolean installed(Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return contains(info.splitNames, TEST_ID);
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
