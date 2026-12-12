package com.dexadvanced.sdk;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class CoreServicesTest {
    @Test public void resourceConflictsAndPartialRelease() {
        ResourceManager rm = new ResourceManager();
        assertNull(rm.acquire("displaycontrol", Set.of(ResourceCatalog.DISPLAY_EXTERNAL_MODE, ResourceCatalog.DISPLAY_PHONE_REFRESH)));
        Map<String, String> conflicts = rm.conflicts("phonemirror", Set.of(ResourceCatalog.DISPLAY_PHONE_REFRESH, ResourceCatalog.OVERLAY_WINDOW));
        assertEquals(1, conflicts.size());
        assertEquals("displaycontrol", conflicts.get(ResourceCatalog.DISPLAY_PHONE_REFRESH));

        rm.releaseSpecific("displaycontrol", Set.of(ResourceCatalog.DISPLAY_PHONE_REFRESH));
        assertNull(rm.ownerOf(ResourceCatalog.DISPLAY_PHONE_REFRESH));
        assertEquals("displaycontrol", rm.ownerOf(ResourceCatalog.DISPLAY_EXTERNAL_MODE));
    }

    @Test public void recoveryRegistryHandlesPartialFailures() {
        RecoveryRegistry registry = new RecoveryRegistry();
        registry.register(new RecoveryRegistry.Provider() {
            public String moduleId() { return "alpha"; }
            public List<RecoveryRegistry.Item> inspect(Object context) {
                return List.of(new RecoveryRegistry.Item("a1", "alpha", "Alpha", "Pending", true, true, false, "Hint"));
            }
            public String recover(Object context) { return "Alpha restored"; }
        });
        registry.register(new RecoveryRegistry.Provider() {
            public String moduleId() { return "beta"; }
            public List<RecoveryRegistry.Item> inspect(Object context) {
                return List.of(new RecoveryRegistry.Item("b1", "beta", "Beta", "Pending", true, false, false, "Hint"));
            }
            public String recover(Object context) { throw new IllegalStateException("Shizuku disconnected"); }
        });

        assertTrue(registry.hasPendingOrCorrupted(null));
        List<RecoveryRegistry.RecoveryOutcome> outcomes = registry.recoverAll(null);
        assertEquals(2, outcomes.size());
        assertTrue(outcomes.get(0).success());
        assertFalse(outcomes.get(1).success());
        assertEquals("Shizuku disconnected", outcomes.get(1).message());
    }

    @Test public void displayStateSnapshotObserversReceiveUpdates() {
        List<CoreServices.DisplayStateSnapshot> seen = new ArrayList<>();
        AutoCloseable sub = CoreServices.observeDisplayState(seen::add);
        try {
            CoreServices.DisplayStateSnapshot next = new CoreServices.DisplayStateSnapshot(
                    true, 1, new CoreServices.DisplaySignal(2, 1920, 1080, 120f),
                    true, true, false, "ON", "MANAGED", "SAMSUNG_BINDER", "SUPPORTED",
                    false, "EXTERNAL_MONITOR", "MANAGED", false);
            CoreServices.updateDisplayState(next);
            assertEquals(1, seen.size());
            assertEquals(Boolean.TRUE, CoreServices.displayState().wiredDisplayConnected());
        } finally {
            try { sub.close(); } catch (Exception ignored) {}
            CoreServices.updateDisplayState(CoreServices.DisplayStateSnapshot.EMPTY);
        }
    }
}
