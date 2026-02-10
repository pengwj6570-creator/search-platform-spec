package com.search.sync.validator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for data consistency validation
 *
 * Provides endpoints for:
 * - Triggering validation
 * - Getting validation history
 * - Getting inconsistent validations
 * - Compensating missing records
 */
@RestController
@RequestMapping("/api/v1/data-consistency")
public class DataConsistencyController {

    private static final Logger log = LoggerFactory.getLogger(DataConsistencyController.class);

    private final DataConsistencyValidator validator;

    public DataConsistencyController(DataConsistencyValidator validator) {
        this.validator = validator;
    }

    /**
     * Validate record count for an app
     *
     * GET /api/v1/data-consistency/validate/{appKey}
     *
     * @param appKey the application key
     * @return validation result
     */
    @GetMapping("/validate/{appKey}")
    public ResponseEntity<DataConsistencyValidator.ValidationResult> validate(@PathVariable String appKey) {
        DataConsistencyValidator.ValidationResult result = validator.validateRecordCount(appKey);
        return ResponseEntity.ok(result);
    }

    /**
     * Validate content for an app
     *
     * GET /api/v1/data-consistency/validate/{appKey}/content?sampleSize=10
     *
     * @param appKey the application key
     * @param sampleSize number of records to validate
     * @return validation result
     */
    @GetMapping("/validate/{appKey}/content")
    public ResponseEntity<DataConsistencyValidator.ContentValidationResult> validateContent(
            @PathVariable String appKey,
            @RequestParam(defaultValue = "10") int sampleSize) {
        DataConsistencyValidator.ContentValidationResult result = validator.validateContent(appKey, sampleSize);
        return ResponseEntity.ok(result);
    }

    /**
     * Validate all apps
     *
     * POST /api/v1/data-consistency/validate-all
     *
     * @return list of validation results
     */
    @PostMapping("/validate-all")
    public ResponseEntity<Map<String, Object>> validateAll() {
        List<DataConsistencyValidator.ValidationResult> results = validator.validateAll();

        long inconsistentCount = results.stream()
                .filter(r -> "inconsistent".equals(r.getStatus()))
                .count();

        Map<String, Object> response = new HashMap<>();
        response.put("results", results);
        response.put("total", results.size());
        response.put("inconsistent", inconsistentCount);
        response.put("consistent", results.size() - inconsistentCount);

        log.info("Validated {} apps, {} inconsistent", results.size(), inconsistentCount);

        return ResponseEntity.ok(response);
    }

    /**
     * Get validation history for an app
     *
     * GET /api/v1/data-consistency/history/{appKey}?limit=50
     *
     * @param appKey the application key
     * @param limit max number of results
     * @return validation history
     */
    @GetMapping("/history/{appKey}")
    public ResponseEntity<List<DataConsistencyValidator.ValidationResult>> getHistory(
            @PathVariable String appKey,
            @RequestParam(defaultValue = "50") int limit) {
        List<DataConsistencyValidator.ValidationResult> history = validator.getValidationHistory(appKey, limit);
        return ResponseEntity.ok(history);
    }

    /**
     * Get all inconsistent validations
     *
     * GET /api/v1/data-consistency/inconsistent
     *
     * @return list of inconsistent validations
     */
    @GetMapping("/inconsistent")
    public ResponseEntity<List<DataConsistencyValidator.ValidationResult>> getInconsistent() {
        List<DataConsistencyValidator.ValidationResult> inconsistent = validator.getInconsistentValidations();
        return ResponseEntity.ok(inconsistent);
    }

    /**
     * Compensate missing records for an app
     *
     * POST /api/v1/data-consistency/compensate/{appKey}
     *
     * @param appKey the application key
     * @return compensation result
     */
    @PostMapping("/compensate/{appKey}")
    public ResponseEntity<Map<String, Object>> compensate(@PathVariable String appKey) {
        int compensated = validator.compensateMissingRecords(appKey);

        Map<String, Object> response = new HashMap<>();
        response.put("appKey", appKey);
        response.put("compensatedRecords", compensated);
        response.put("message", compensated > 0 ?
                "Successfully compensated missing records" :
                "No compensation needed or already in sync");

        log.info("Manual compensation for appKey={}, compensated={} records", appKey, compensated);

        return ResponseEntity.ok(response);
    }

    /**
     * Set source record count (for testing/management)
     *
     * POST /api/v1/data-consistency/source-count/{appKey}
     *
     * @param appKey the application key
     * @param body request with count
     * @return updated count
     */
    @PostMapping("/source-count/{appKey}")
    public ResponseEntity<Map<String, Object>> setSourceCount(
            @PathVariable String appKey,
            @RequestBody Map<String, Long> body) {
        Long count = body.get("count");
        if (count == null) {
            return ResponseEntity.badRequest().build();
        }

        validator.setSourceRecordCount(appKey, count);

        Map<String, Object> response = new HashMap<>();
        response.put("appKey", appKey);
        response.put("sourceCount", count);

        return ResponseEntity.ok(response);
    }

    /**
     * Set target record count (for testing/management)
     *
     * POST /api/v1/data-consistency/target-count/{appKey}
     *
     * @param appKey the application key
     * @param body request with count
     * @return updated count
     */
    @PostMapping("/target-count/{appKey}")
    public ResponseEntity<Map<String, Object>> setTargetCount(
            @PathVariable String appKey,
            @RequestBody Map<String, Long> body) {
        Long count = body.get("count");
        if (count == null) {
            return ResponseEntity.badRequest().build();
        }

        validator.setTargetRecordCount(appKey, count);

        Map<String, Object> response = new HashMap<>();
        response.put("appKey", appKey);
        response.put("targetCount", count);

        return ResponseEntity.ok(response);
    }
}
