package com.search.testing;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;

/**
 * Generates test data for CDC events
 */
public class TestDataGenerator {

    private static final ObjectMapper mapper = new ObjectMapper();
    private static final Random random = new Random();

    private static final String[] PRODUCT_NAMES = {
        "iPhone 15 Pro", "MacBook Pro", "iPad Air", "Apple Watch",
        "AirPods Pro", "Samsung Galaxy", "Dell XPS", "Sony WH-1000XM5",
        "Nintendo Switch", "PlayStation 5", "Xbox Series X", "Kindle"
    };

    private static final String[] CATEGORIES = {
        "Electronics", "Computers", "Mobile", "Gaming", "Audio", "Wearables"
    };

    /**
     * Generate a single product document
     */
    public static Map<String, Object> generateProduct(String id) {
        Map<String, Object> product = new HashMap<>();
        product.put("id", id);
        product.put("name", PRODUCT_NAMES[random.nextInt(PRODUCT_NAMES.length)]);
        product.put("category", CATEGORIES[random.nextInt(CATEGORIES.length)]);
        product.put("price", 99.99 + random.nextDouble() * 2000);
        product.put("stock", random.nextInt(1000));
        product.put("rating", 3.0 + random.nextDouble() * 2.0);
        product.put("description", "High quality product with excellent features");
        product.put("brand", "Brand" + random.nextInt(10));
        product.put("createdAt", System.currentTimeMillis());
        return product;
    }

    /**
     * Generate CDC event message
     */
    public static String generateCdcEvent(String operation, String indexName,
                                          String documentId, Map<String, Object> data) {
        try {
            Map<String, Object> event = new HashMap<>();
            event.put("operation", operation); // INSERT, UPDATE, DELETE
            event.put("indexName", indexName);
            event.put("documentId", documentId);
            event.put("timestamp", System.currentTimeMillis());
            event.put("data", operation.equals("DELETE") ? null : data);
            event.put("source", "simulator");
            return mapper.writeValueAsString(event);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate CDC event", e);
        }
    }

    /**
     * Generate batch of products
     */
    public static List<Map<String, Object>> generateProductBatch(int count, String idPrefix) {
        List<Map<String, Object>> products = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            products.add(generateProduct(idPrefix + "_" + i));
        }
        return products;
    }
}
