package com.dexadvanced.lab;

import org.junit.Test;
import static org.junit.Assert.*;

public class ModuleRegistryTest {
    @Test public void detectsExactInstalledSplit() {
        assertFalse(ModuleRegistry.contains(null, "testmodule"));
        assertFalse(ModuleRegistry.contains(new String[]{"config.en"}, "testmodule"));
        assertFalse(ModuleRegistry.contains(new String[]{"testmodule.config.en"}, "testmodule"));
        assertTrue(ModuleRegistry.contains(new String[]{"testmodule"}, "testmodule"));
    }

    @Test public void realAndReadonlyModulesAreRegistered() {
        ModuleRegistry.Spec battery = ModuleRegistry.find("batterymonitor");
        assertNotNull(battery);
        assertTrue(battery.foregroundOnly);
        assertTrue(battery.resources.isEmpty());
        assertNull(battery.pluginClass);

        ModuleRegistry.Spec displayInventory = ModuleRegistry.find("displayinventory");
        assertNotNull(displayInventory);
        assertTrue(displayInventory.foregroundOnly);
        assertTrue(displayInventory.resources.isEmpty());

        assertEquals(8, ModuleRegistry.REAL_SPECS.size());
        assertEquals(3, ModuleRegistry.MOCK_SPECS.size());
        assertEquals(11, ModuleRegistry.ALL.size());
        assertNotNull(ModuleRegistry.find("bypass"));
        assertNotNull(ModuleRegistry.find("displaycontrol"));
        assertNotNull(ModuleRegistry.find("phonemirror"));
        assertNotNull(ModuleRegistry.find("multimonitor"));
        assertNotNull(ModuleRegistry.find("dexweb"));
        assertNotNull(ModuleRegistry.find("spen"));
    }

    @Test(expected = java.io.IOException.class)
    public void rejectsInvalidManifest() throws Exception {
        ApkIdentity.requireManifest(new byte[0]);
    }
}
