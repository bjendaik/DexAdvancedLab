package com.dexadvanced.sdk;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Central registry for persistent recovery journals across Base and installed feature splits. */
public final class RecoveryRegistry {
    public record Item(
            String id,
            String moduleId,
            String title,
            String detail,
            boolean pending,
            boolean recoverableNow,
            boolean corrupted,
            String manualHint
    ) {}

    public interface Provider {
        String moduleId();
        List<Item> inspect(Object context);
        String recover(Object context) throws Exception;
    }

    public record RecoveryOutcome(String moduleId, boolean success, String message) {}

    private final Map<String, Provider> providers = new ConcurrentHashMap<>();

    public void register(Provider provider) {
        Objects.requireNonNull(provider, "provider");
        providers.put(provider.moduleId(), provider);
    }

    public void unregister(String moduleId) {
        if (moduleId != null) providers.remove(moduleId);
    }

    public List<Item> inspectAll(Object context) {
        List<Item> items = new ArrayList<>();
        List<String> keys = new ArrayList<>(providers.keySet());
        Collections.sort(keys);
        for (String key : keys) {
            Provider provider = providers.get(key);
            if (provider == null) continue;
            try {
                List<Item> found = provider.inspect(context);
                if (found != null) items.addAll(found);
            } catch (Exception | LinkageError e) {
                items.add(new Item(
                        key + ".inspect_error",
                        key,
                        key + " recovery check",
                        e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName(),
                        true,
                        false,
                        true,
                        "Open module or check system settings manually."
                ));
            }
        }
        return Collections.unmodifiableList(items);
    }

    public boolean hasPendingOrCorrupted(Object context) {
        for (Item item : inspectAll(context)) {
            if (item.pending() || item.corrupted()) return true;
        }
        return false;
    }

    public RecoveryOutcome recoverModule(Object context, String moduleId) {
        Provider provider = providers.get(moduleId);
        if (provider == null) {
            return new RecoveryOutcome(moduleId, false, "No recovery provider registered for " + moduleId);
        }
        try {
            String msg = provider.recover(context);
            return new RecoveryOutcome(moduleId, true, msg != null ? msg : "Recovered");
        } catch (Exception | LinkageError e) {
            String detail = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            return new RecoveryOutcome(moduleId, false, detail);
        }
    }

    public List<RecoveryOutcome> recoverAll(Object context) {
        List<RecoveryOutcome> outcomes = new ArrayList<>();
        Set<String> modules = new TreeSet<>();
        for (Item item : inspectAll(context)) {
            if (item.pending() || item.corrupted()) modules.add(item.moduleId());
        }
        for (String moduleId : modules) {
            outcomes.add(recoverModule(context, moduleId));
        }
        return Collections.unmodifiableList(outcomes);
    }
}
