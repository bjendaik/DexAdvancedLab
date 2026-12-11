package com.dexadvanced.sdk;

import java.util.Set;

/** Host-owned lifecycle API. Plugins never directly acquire another plugin's resources. */
public interface ModulePlugin {
    int API_VERSION = 1;
    String id();
    int apiVersion();
    Set<String> requiredResources();
    void start() throws Exception;
    void stop() throws Exception;
}
