package com.dexadvanced.lab.freemodule;

import com.dexadvanced.sdk.ModulePlugin;
import java.util.Set;

/** Harmless process-local test plugin. No actual device resource is opened. */
public final class FreePlugin implements ModulePlugin {
    private boolean running;
    public String id() { return "freemodule"; }
    public int apiVersion() { return 1; }
    public Set<String> requiredResources() { return Set.of("mock.camera"); }
    public void start() { if(running) throw new IllegalStateException("Already running"); running=true; }
    public void stop() { running=false; }
}
