package com.search.testing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Simulates CDC events by sending messages to Kafka
 */
@Component
public class CdcSimulator {

    private static final Logger log = LoggerFactory.getLogger(CdcSimulator.class);

    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${simulator.topic:data-change-events}")
    private String topic;

    @Value("${simulator.batch-size:100}")
    private int batchSize;

    @Value("${simulator.delay-ms:100}")
    private long delayMs;

    private final AtomicLong sentCount = new AtomicLong(0);
    private final AtomicLong errorCount = new AtomicLong(0);

    public CdcSimulator(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * Send a single CDC event
     */
    public boolean sendEvent(String operation, String indexName,
                             String documentId, Map<String, Object> data) {
        String eventJson = TestDataGenerator.generateCdcEvent(
            operation, indexName, documentId, data);

        try {
            kafkaTemplate.send(topic, documentId, eventJson).get();
            sentCount.incrementAndGet();
            log.debug("Sent CDC event: op={}, id={}", operation, documentId);
            return true;
        } catch (Exception e) {
            errorCount.incrementAndGet();
            log.error("Failed to send CDC event: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Send batch of INSERT events
     */
    public int sendBatchInserts(String indexName, int count, String idPrefix) {
        int successCount = 0;
        List<Map<String, Object>> products = TestDataGenerator.generateProductBatch(count, idPrefix);

        for (Map<String, Object> product : products) {
            String docId = (String) product.get("id");
            if (sendEvent("INSERT", indexName, docId, product)) {
                successCount++;
            }

            if (delayMs > 0) {
                try { Thread.sleep(delayMs); } catch (InterruptedException ignored) {}
            }
        }

        log.info("Batch insert complete: {}/{} events sent", successCount, count);
        return successCount;
    }

    /**
     * Send UPDATE events for existing documents
     */
    public int sendBatchUpdates(String indexName, int count, String idPrefix) {
        int successCount = 0;

        for (int i = 0; i < count; i++) {
            String docId = idPrefix + "_" + i;
            Map<String, Object> updatedData = TestDataGenerator.generateProduct(docId);
            updatedData.put("updatedAt", System.currentTimeMillis());

            if (sendEvent("UPDATE", indexName, docId, updatedData)) {
                successCount++;
            }
        }

        return successCount;
    }

    /**
     * Send DELETE events
     */
    public int sendBatchDeletes(String indexName, int count, String idPrefix) {
        int successCount = 0;

        for (int i = 0; i < count; i++) {
            String docId = idPrefix + "_" + i;
            if (sendEvent("DELETE", indexName, docId, null)) {
                successCount++;
            }
        }

        return successCount;
    }

    public long getSentCount() { return sentCount.get(); }
    public long getErrorCount() { return errorCount.get(); }

    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("sentCount", sentCount.get());
        stats.put("errorCount", errorCount.get());
        stats.put("topic", topic);
        return stats;
    }
}
