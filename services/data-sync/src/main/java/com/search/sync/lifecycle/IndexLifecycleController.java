package com.search.sync.lifecycle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for index lifecycle management
 *
 * Provides endpoints for:
 * - Listing managed indices
 * - Triggering index rollover
 * - Cleaning up expired indices
 * - Managing lifecycle policies
 */
@RestController
@RequestMapping("/api/v1/index-lifecycle")
public class IndexLifecycleController {

    private static final Logger log = LoggerFactory.getLogger(IndexLifecycleController.class);

    private final IndexLifecycleManager lifecycleManager;

    public IndexLifecycleController(IndexLifecycleManager lifecycleManager) {
        this.lifecycleManager = lifecycleManager;
    }

    /**
     * List all managed indices
     *
     * GET /api/v1/index-lifecycle/indices
     *
     * @return list of index information
     */
    @GetMapping("/indices")
    public ResponseEntity<Map<String, Object>> listIndices() {
        List<IndexLifecycleManager.IndexInfo> indices = lifecycleManager.getManagedIndices();

        Map<String, Object> response = new HashMap<>();
        response.put("indices", indices);
        response.put("total", indices.size());

        return ResponseEntity.ok(response);
    }

    /**
     * Check if an index needs rollover
     *
     * GET /api/v1/index-lifecycle/rollover/check/{indexName}
     *
     * @param indexName the index name
     * @return rollover status
     */
    @GetMapping("/rollover/check/{indexName}")
    public ResponseEntity<Map<String, Object>> checkRollover(@PathVariable String indexName) {
        boolean needsRollover = lifecycleManager.needsRollover(indexName);

        Map<String, Object> response = new HashMap<>();
        response.put("index", indexName);
        response.put("needsRollover", needsRollover);

        return ResponseEntity.ok(response);
    }

    /**
     * Perform index rollover
     *
     * POST /api/v1/index-lifecycle/rollover/{indexName}
     *
     * @param indexName the current index name
     * @return new index name
     */
    @PostMapping("/rollover/{indexName}")
    public ResponseEntity<Map<String, Object>> rolloverIndex(@PathVariable String indexName) {
        String newIndexName = lifecycleManager.rolloverIndex(indexName);

        Map<String, Object> response = new HashMap<>();
        response.put("oldIndex", indexName);
        response.put("newIndex", newIndexName);
        response.put("message", "Index rolled over successfully");

        log.info("Manual rollover performed: {} -> {}", indexName, newIndexName);

        return ResponseEntity.ok(response);
    }

    /**
     * Delete expired indices
     *
     * POST /api/v1/index-lifecycle/cleanup
     *
     * @return list of deleted index names
     */
    @PostMapping("/cleanup")
    public ResponseEntity<Map<String, Object>> cleanupExpired() {
        List<String> deleted = lifecycleManager.deleteExpiredIndices();

        Map<String, Object> response = new HashMap<>();
        response.put("deleted", deleted);
        response.put("count", deleted.size());
        response.put("message", "Cleaned up " + deleted.size() + " expired indices");

        log.info("Manual cleanup performed: {} indices deleted", deleted.size());

        return ResponseEntity.ok(response);
    }

    /**
     * Get lifecycle policy for an app
     *
     * GET /api/v1/index-lifecycle/policy/{appKey}
     *
     * @param appKey the application key
     * @return the lifecycle policy
     */
    @GetMapping("/policy/{appKey}")
    public ResponseEntity<IndexLifecycleManager.LifecyclePolicy> getPolicy(@PathVariable String appKey) {
        IndexLifecycleManager.LifecyclePolicy policy = lifecycleManager.getPolicy(appKey);
        return ResponseEntity.ok(policy);
    }

    /**
     * Set or update lifecycle policy for an app
     *
     * PUT /api/v1/index-lifecycle/policy/{appKey}
     *
     * @param appKey the application key
     * @param policy the lifecycle policy
     * @return updated policy
     */
    @PutMapping("/policy/{appKey}")
    public ResponseEntity<IndexLifecycleManager.LifecyclePolicy> setPolicy(
            @PathVariable String appKey,
            @RequestBody IndexLifecycleManager.LifecyclePolicy policy) {
        lifecycleManager.registerPolicy(appKey, policy);

        log.info("Updated lifecycle policy for appKey={}, retention={}days",
            appKey, policy.getRetentionDays());

        return ResponseEntity.ok(policy);
    }
}
