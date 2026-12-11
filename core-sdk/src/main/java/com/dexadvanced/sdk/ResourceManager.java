package com.dexadvanced.sdk;

import java.util.*;

/** Process-local, exclusive mock leases. Real Android resources need additional adapters. */
public final class ResourceManager {
    private final Map<String, String> owners = new TreeMap<>();

    /** All-or-nothing acquire. Returns null on success, otherwise an explanatory conflict. */
    public synchronized String acquire(String owner, Set<String> resources) {
        validate(owner);
        Objects.requireNonNull(resources, "resources");
        Set<String> requested = new TreeSet<>(resources);
        for (String resource : requested) {
            validate(resource);
            String holder = owners.get(resource);
            if (holder != null && !holder.equals(owner))
                return resource + " is held by " + holder;
        }
        for (String resource : requested) owners.put(resource, owner);
        return null;
    }

    public synchronized void release(String owner) {
        validate(owner);
        owners.entrySet().removeIf(entry -> entry.getValue().equals(owner));
    }

    public synchronized Map<String, String> snapshot() {
        return Collections.unmodifiableMap(new TreeMap<>(owners));
    }

    private static void validate(String id) {
        if (id == null || !id.matches("[a-z][a-z0-9_.-]{0,63}"))
            throw new IllegalArgumentException("Invalid owner/resource identity: " + id);
    }
}
