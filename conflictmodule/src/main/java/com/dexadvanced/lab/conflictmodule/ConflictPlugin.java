package com.dexadvanced.lab.conflictmodule;

import com.dexadvanced.sdk.ModulePlugin;
import java.util.Set;

/** Harmless process-local test plugin. No actual device resource is opened. */
public final class ConflictPlugin implements ModulePlugin {
    private boolean running;
    public String id() { return "conflictmodule"; }
    public int apiVersion() { return 1; }
    public Set<String> requiredResources() { return Set.of("mock.display"); }
    public void start() { if(running) throw new IllegalStateException("Already running"); running=true; }
    public void stop() { running=false; }
}
