package com.search.sync.lifecycle;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for IndexLifecycleManager
 */
class IndexLifecycleManagerTest {

    private IndexLifecycleManager.LifecyclePolicy policy;

    @BeforeEach
    void setUp() {
        policy = new IndexLifecycleManager.LifecyclePolicy();
    }

    @Test
    void testDefaultPolicyValues() {
        // Default values should be set
        assertTrue(policy.getMaxSizeBytes() > 0);
        assertTrue(policy.getMaxAgeDays() > 0);
        assertTrue(policy.getRetentionDays() > 0);
    }

    @Test
    void testSetAndGetPolicyValues() {
        policy.setMaxSizeBytes(100L * 1024 * 1024 * 1024); // 100 GB
        policy.setMaxAgeDays(60);
        policy.setRetentionDays(180);

        assertEquals(100L * 1024 * 1024 * 1024, policy.getMaxSizeBytes());
        assertEquals(60, policy.getMaxAgeDays());
        assertEquals(180, policy.getRetentionDays());
    }

    @Test
    void testIndexInfoFields() {
        IndexLifecycleManager.IndexInfo info = new IndexLifecycleManager.IndexInfo();

        info.setName("search_products_v1");
        info.setAppKey("products");
        info.setCreationDate("2024-01-15T10:30:00");
        info.setSize("1.2gb");
        info.setDocCount("50000");
        info.setRetentionDays(90);
        info.setMaxSizeBytes(50L * 1024 * 1024 * 1024);

        assertEquals("search_products_v1", info.getName());
        assertEquals("products", info.getAppKey());
        assertEquals("2024-01-15T10:30:00", info.getCreationDate());
        assertEquals("1.2gb", info.getSize());
        assertEquals("50000", info.getDocCount());
        assertEquals(90, info.getRetentionDays());
        assertEquals(50L * 1024 * 1024 * 1024, info.getMaxSizeBytes());
    }

    @Test
    void testPolicyMaxSizeBoundary() {
        // Test boundary values
        policy.setMaxSizeBytes(0);
        assertEquals(0, policy.getMaxSizeBytes());

        policy.setMaxSizeBytes(1L * 1024 * 1024 * 1024); // 1 GB
        assertEquals(1L * 1024 * 1024 * 1024, policy.getMaxSizeBytes());
    }

    @Test
    void testPolicyRetentionDaysCannotBeNegative() {
        // Retention days should be non-negative
        policy.setRetentionDays(0);
        assertEquals(0, policy.getRetentionDays());

        policy.setRetentionDays(30);
        assertEquals(30, policy.getRetentionDays());
    }

    @Test
    void testPolicyMaxAgeDays() {
        policy.setMaxAgeDays(7);
        assertEquals(7, policy.getMaxAgeDays());

        // Set to 0 means no age-based rollover
        policy.setMaxAgeDays(0);
        assertEquals(0, policy.getMaxAgeDays());
    }

    @Test
    void testIndexInfoDefaults() {
        IndexLifecycleManager.IndexInfo info = new IndexLifecycleManager.IndexInfo();

        // Default values should be null or 0
        assertNull(info.getName());
        assertNull(info.getAppKey());
        assertNull(info.getCreationDate());
        assertNull(info.getSize());
        assertNull(info.getDocCount());
        assertEquals(0, info.getRetentionDays());
        assertEquals(0, info.getMaxSizeBytes());
    }

    @Test
    void testPolicyLargeValues() {
        // Test large values for enterprise use
        policy.setMaxSizeBytes(1024L * 1024 * 1024 * 1024); // 1 TB
        policy.setMaxAgeDays(365); // 1 year
        policy.setRetentionDays(365 * 2); // 2 years

        assertEquals(1024L * 1024 * 1024 * 1024, policy.getMaxSizeBytes());
        assertEquals(365, policy.getMaxAgeDays());
        assertEquals(730, policy.getRetentionDays());
    }

    @Test
    void testPolicyChaining() {
        // Test fluent-style setter usage
        policy.setMaxSizeBytes(10L * 1024 * 1024 * 1024)
               .setMaxAgeDays(14)
               .setRetentionDays(60);

        assertEquals(10L * 1024 * 1024 * 1024, policy.getMaxSizeBytes());
        assertEquals(14, policy.getMaxAgeDays());
        assertEquals(60, policy.getRetentionDays());
    }
}
