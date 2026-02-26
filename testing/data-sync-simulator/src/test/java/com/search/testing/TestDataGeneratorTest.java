package com.search.testing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for TestDataGenerator
 */
class TestDataGeneratorTest {

    private final TestDataGenerator generator = new TestDataGenerator();

    @Test
    @DisplayName("Should generate unique product IDs")
    void testGenerateProductId() {
        String id1 = generator.generateProductId();
        String id2 = generator.generateProductId();

        assertNotNull(id1);
        assertNotNull(id2);
        assertTrue(id1.startsWith("PROD-"));
        assertNotEquals(id1, id2);
    }

    @Test
    @DisplayName("Should generate valid product data")
    void testGenerateProductData() {
        var product = generator.generateProductData();

        assertNotNull(product.get("id"));
        assertNotNull(product.get("name"));
        assertNotNull(product.get("brand"));
        assertNotNull(product.get("category"));
        assertNotNull(product.get("price"));
        assertNotNull(product.get("stock"));
    }

    @Test
    @DisplayName("Should generate product data with specific ID")
    void testGenerateProductDataWithId() {
        String productId = "PROD-TEST123";
        var product = generator.generateProductData(productId);

        assertEquals(productId, product.get("id"));
    }

    @Test
    @DisplayName("Should create valid INSERT event")
    void testCreateInsertEvent() {
        var event = generator.createInsertEvent("products");

        assertEquals(TestDataGenerator.CdcOperation.INSERT, event.getOp());
        assertNotNull(event.getAfter());
        assertNull(event.getBefore());
        assertNotNull(event.getSource());
        assertEquals("products", event.getSource().getTable());
    }

    @Test
    @DisplayName("Should create valid UPDATE event")
    void testCreateUpdateEvent() {
        String productId = "PROD-TEST123";
        var beforeData = generator.generateProductData(productId);
        var event = generator.createUpdateEvent("products", productId, beforeData);

        assertEquals(TestDataGenerator.CdcOperation.UPDATE, event.getOp());
        assertNotNull(event.getAfter());
        assertNotNull(event.getBefore());
        assertEquals(productId, event.getBefore().get("id"));
    }

    @Test
    @DisplayName("Should create valid DELETE event")
    void testCreateDeleteEvent() {
        String productId = "PROD-TEST123";
        var event = generator.createDeleteEvent("products", productId);

        assertEquals(TestDataGenerator.CdcOperation.DELETE, event.getOp());
        assertNull(event.getAfter());
        assertNotNull(event.getBefore());
        assertEquals(productId, event.getBefore().get("id"));
    }

    @Test
    @DisplayName("Should generate valid JSON")
    void testToJson() {
        var event = generator.createInsertEvent("products");
        String json = generator.toJson(event);

        assertNotNull(json);
        // Check for operation code - Jackson may serialize with different ordering
        assertTrue(json.contains("\"op\"") && json.contains("\"c\""),
            "JSON should contain op field with value c. Actual JSON: " + json);
        assertTrue(json.contains("\"after\":"),
            "JSON should contain after field. Actual JSON: " + json);
    }

    @Test
    @DisplayName("Should generate batch of product data")
    void testGenerateProductDataBatch() {
        int count = 10;
        var products = generator.generateProductDataBatch(count);

        assertEquals(count, products.size());
        // Verify all products have unique IDs
        long uniqueCount = products.stream()
            .map(p -> p.get("id"))
            .distinct()
            .count();
        assertEquals(count, uniqueCount);
    }

    @Test
    @DisplayName("Should generate batch of INSERT events")
    void testGenerateInsertEventBatch() {
        int count = 5;
        var events = generator.generateInsertEventBatch("products", count);

        assertEquals(count, events.size());
        for (var event : events) {
            assertEquals(TestDataGenerator.CdcOperation.INSERT, event.getOp());
        }
    }
}
