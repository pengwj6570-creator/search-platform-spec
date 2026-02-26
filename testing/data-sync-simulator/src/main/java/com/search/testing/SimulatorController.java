package com.search.testing;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API for controlling the simulator
 */
@RestController
@RequestMapping("/api/v1/simulator")
public class SimulatorController {

    private final CdcSimulator simulator;

    public SimulatorController(CdcSimulator simulator) {
        this.simulator = simulator;
    }

    /**
     * Send single event
     * POST /api/v1/simulator/event
     */
    @PostMapping("/event")
    public ResponseEntity<Map<String, Object>> sendEvent(@RequestBody Map<String, Object> request) {
        String operation = (String) request.getOrDefault("operation", "INSERT");
        String indexName = (String) request.get("indexName");
        String documentId = (String) request.get("documentId");
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) request.get("data");

        boolean success = simulator.sendEvent(operation, indexName, documentId, data);

        return ResponseEntity.ok(Map.of(
            "success", success,
            "operation", operation,
            "documentId", documentId
        ));
    }

    /**
     * Send batch of INSERT events
     * POST /api/v1/simulator/batch/insert
     */
    @PostMapping("/batch/insert")
    public ResponseEntity<Map<String, Object>> batchInsert(@RequestBody Map<String, Object> request) {
        String indexName = (String) request.getOrDefault("indexName", "product");
        int count = (Integer) request.getOrDefault("count", 100);
        String idPrefix = (String) request.getOrDefault("idPrefix", "test");

        int successCount = simulator.sendBatchInserts(indexName, count, idPrefix);

        return ResponseEntity.ok(Map.of(
            "total", count,
            "success", successCount,
            "indexName", indexName
        ));
    }

    /**
     * Send batch of UPDATE events
     * POST /api/v1/simulator/batch/update
     */
    @PostMapping("/batch/update")
    public ResponseEntity<Map<String, Object>> batchUpdate(@RequestBody Map<String, Object> request) {
        String indexName = (String) request.getOrDefault("indexName", "product");
        int count = (Integer) request.getOrDefault("count", 100);
        String idPrefix = (String) request.getOrDefault("idPrefix", "test");

        int successCount = simulator.sendBatchUpdates(indexName, count, idPrefix);

        return ResponseEntity.ok(Map.of(
            "total", count,
            "success", successCount
        ));
    }

    /**
     * Send batch of DELETE events
     * POST /api/v1/simulator/batch/delete
     */
    @PostMapping("/batch/delete")
    public ResponseEntity<Map<String, Object>> batchDelete(@RequestBody Map<String, Object> request) {
        String indexName = (String) request.getOrDefault("indexName", "product");
        int count = (Integer) request.getOrDefault("count", 100);
        String idPrefix = (String) request.getOrDefault("idPrefix", "test");

        int successCount = simulator.sendBatchDeletes(indexName, count, idPrefix);

        return ResponseEntity.ok(Map.of(
            "total", count,
            "success", successCount
        ));
    }

    /**
     * Get simulator statistics
     * GET /api/v1/simulator/stats
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        return ResponseEntity.ok(simulator.getStats());
    }
}
