package com.dexadvanced.sdk;

import java.util.*;

/** Serializes lifecycle operations and keeps failed-cleanup leases quarantined. */
public final class ModuleLifecycle {
    public enum State { STOPPED, RUNNING, CLEANUP_REQUIRED }
    private static final class Entry {
        final ModulePlugin plugin;
        State state = State.CLEANUP_REQUIRED;
        Entry(ModulePlugin plugin) { this.plugin = plugin; }
    }
    private final ResourceManager resources;
    private final Map<String, Entry> entries = new HashMap<>();

    public ModuleLifecycle(ResourceManager resources) {
        this.resources = Objects.requireNonNull(resources);
    }

    public synchronized void start(String id, Set<String> allowedResources, ModulePlugin plugin) throws Exception {
        Objects.requireNonNull(plugin, "plugin");
        Set<String> declared = Set.copyOf(allowedResources);
        if (!id.equals(plugin.id()) || plugin.apiVersion() != ModulePlugin.API_VERSION ||
                !declared.equals(plugin.requiredResources()))
            throw new IllegalArgumentException("Module descriptor / SDK mismatch: " + id);
        Entry previous = entries.get(id);
        if (previous != null) {
            if (previous.state == State.RUNNING) return;
            throw new IllegalStateException("Cleanup required before starting " + id);
        }
        String conflict = resources.acquire(id, declared);
        if (conflict != null) throw new IllegalStateException("Resource conflict: " + conflict);
        Entry entry = new Entry(plugin);
        entries.put(id, entry);
        try {
            plugin.start();
            entry.state = State.RUNNING;
        } catch (Exception | LinkageError failure) {
            try {
                plugin.stop();
                entries.remove(id);
                resources.release(id);
            } catch (Exception | LinkageError cleanup) {
                if (failure != cleanup) failure.addSuppressed(cleanup);
            }
            throw failure;
        }
    }

    public synchronized void stop(String id) throws Exception {
        Entry entry = entries.get(id);
        if (entry == null) return;
        entry.state = State.CLEANUP_REQUIRED;
        entry.plugin.stop();
        entries.remove(id);
        resources.release(id);
    }

    public synchronized State state(String id) {
        Entry e = entries.get(id);
        return e == null ? State.STOPPED : e.state;
    }

    public synchronized Set<String> activeModules() {
        Set<String> active = new LinkedHashSet<>();
        for (Map.Entry<String, Entry> e : entries.entrySet()) {
            if (e.getValue().state == State.RUNNING) active.add(e.getKey());
        }
        return Collections.unmodifiableSet(active);
    }

    public synchronized Set<String> quarantinedModules() {
        Set<String> stuck = new LinkedHashSet<>();
        for (Map.Entry<String, Entry> e : entries.entrySet()) {
            if (e.getValue().state == State.CLEANUP_REQUIRED) stuck.add(e.getKey());
        }
        return Collections.unmodifiableSet(stuck);
    }

    public synchronized boolean hasActiveOrQuarantined() {
        return !entries.isEmpty() || !resources.snapshot().isEmpty();
    }

    public synchronized Map<String, String> stopAll() {
        Map<String, String> failures = new LinkedHashMap<>();
        for (String id : new ArrayList<>(entries.keySet())) {
            try {
                stop(id);
            } catch (Exception | LinkageError e) {
                failures.put(id, e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
            }
        }
        return Collections.unmodifiableMap(failures);
    }

    public synchronized Map<String, String> leases() { return resources.snapshot(); }
}
