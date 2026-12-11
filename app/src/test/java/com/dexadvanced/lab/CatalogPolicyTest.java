package com.dexadvanced.lab;
import org.junit.Test;
import static org.junit.Assert.*;

public class CatalogPolicyTest {
    private static final String BUILD = "a".repeat(40) + "-123-1";
    private static final String DIGEST = "b".repeat(64);
    @Test public void acceptsMatchingCatalog() {
        CatalogPolicy.validate(BUILD, 2, DIGEST, BUILD, 2, DIGEST, DIGEST, 1024);
        assertTrue(CatalogPolicy.location(BUILD, "catalog.json").endsWith(BUILD + "/catalog.json"));
    }
    @Test(expected = IllegalArgumentException.class)
    public void rejectsWrongVersion() {
        CatalogPolicy.validate(BUILD, 2, DIGEST, BUILD, 1, DIGEST, DIGEST, 1024);
    }
    @Test(expected = IllegalArgumentException.class)
    public void rejectsDifferentSigner() {
        CatalogPolicy.validate(BUILD, 2, DIGEST, BUILD, 2, "c".repeat(64), DIGEST, 1024);
    }
    @Test(expected = IllegalArgumentException.class)
    public void rejectsOversizedApk() {
        CatalogPolicy.validate(BUILD, 2, DIGEST, BUILD, 2, DIGEST, DIGEST, CatalogPolicy.MAX_APK + 1);
    }
    @Test(expected = IllegalArgumentException.class)
    public void rejectsArbitraryPath() { CatalogPolicy.location(BUILD, "../other.apk"); }
    @Test public void rejectsInvalidBuildIds() {
        assertTrue(CatalogPolicy.validBuildId(BUILD+"-upgrade"));
        assertFalse(CatalogPolicy.validBuildId(BUILD+"-upgrade-extra"));
        assertFalse(CatalogPolicy.validBuildId("local"));
        assertFalse(CatalogPolicy.validBuildId(BUILD + "/../"));
        assertFalse(CatalogPolicy.validDigest("ABC"));
    }
}
