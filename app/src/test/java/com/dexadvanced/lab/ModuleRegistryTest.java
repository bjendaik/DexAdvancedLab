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
    @Test public void batteryIsForegroundOnly() {
        ModuleRegistry.Spec s=ModuleRegistry.find("batterymonitor");
        assertNotNull(s);assertTrue(s.foregroundOnly);assertTrue(s.resources.isEmpty());assertNull(s.pluginClass);
        assertEquals(5,ModuleRegistry.ALL.size());
        ModuleRegistry.Spec d=ModuleRegistry.find("displayinventory");assertNotNull(d);assertTrue(d.foregroundOnly);assertTrue(d.resources.isEmpty());assertNull(d.pluginClass);
    }
    @Test(expected = java.io.IOException.class)
    public void rejectsInvalidManifest() throws Exception { ApkIdentity.requireManifest(new byte[0]); }
}
