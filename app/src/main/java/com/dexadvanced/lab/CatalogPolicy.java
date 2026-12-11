package com.dexadvanced.lab;

/** Shared validation rules for the Lab-only, build-bound catalog. */
final class CatalogPolicy {
    static final long MAX_APK = 16L * 1024 * 1024;
    static final String FILE = "DexAdvancedLab-testmodule.apk";
    static final String ROOT = "https://raw.githubusercontent.com/bjendaik/DexAdvancedLab/lab-catalog/catalog/";
    private CatalogPolicy() {}

    static boolean validBuildId(String value) {
        return value != null && value.matches("[a-f0-9]{40}-[0-9]{1,20}-[0-9]{1,10}(-upgrade)?");
    }

    static boolean validDigest(String value) {
        return value != null && value.matches("[a-f0-9]{64}");
    }

    static String location(String buildId, String filename) {
        if (!validBuildId(buildId) || !java.util.Set.of("catalog.json", FILE, "DexAdvancedLab-conflictmodule.apk", "DexAdvancedLab-freemodule.apk", "DexAdvancedLab-batterymonitor.apk", "DexAdvancedLab-displayinventory.apk").contains(filename))
            throw new IllegalArgumentException("Invalid Lab catalog location");
        return ROOT + buildId + "/" + filename;
    }

    static void validate(String expectedBuild, int expectedVersion, String expectedSigner,
                         String build, int version, String signer, String hash, long bytes) {
        if (!validBuildId(expectedBuild) || !expectedBuild.equals(build) ||
                expectedVersion <= 0 || version != expectedVersion ||
                !validDigest(expectedSigner) || !expectedSigner.equals(signer) ||
                !validDigest(hash) || bytes <= 0 || bytes > MAX_APK)
            throw new IllegalArgumentException("Danh mục không tương thích với bản Lab đang cài.");
    }
}
