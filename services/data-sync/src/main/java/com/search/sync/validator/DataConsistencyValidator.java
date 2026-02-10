package com.search.sync.validator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Data consistency validator
 *
 * Provides:
 * - Record count comparison between source and OpenSearch
 * - Sample content validation
 * - Inconsistency alerts and compensation
 */
@Service
public class DataConsistencyValidator {

    private static final Logger log = LoggerFactory.getLogger(DataConsistencyValidator.class);

    // Validation results history
    private final Map<String, List<ValidationResult>> validationHistory = new ConcurrentHashMap<>();

    // Source record counts (simulated - would query actual DB in production)
    private final Map<String, Long> sourceRecordCounts = new ConcurrentHashMap<>();

    // OpenSearch record counts (simulated - would query actual ES in production)
    private final Map<String, Long> targetRecordCounts = new ConcurrentHashMap<>();

    // Threshold for inconsistency alert (percentage difference)
    private static final double INCONSISTENCY_THRESHOLD = 0.05; // 5%

    /**
     * Validate record count for an app
     *
     * @param appKey the application key
     * @return validation result
     */
    public ValidationResult validateRecordCount(String appKey) {
        ValidationResult result = new ValidationResult();
        result.setAppKey(appKey);
        result.setTimestamp(System.currentTimeMillis());
        result.setType("record_count");

        Long sourceCount = sourceRecordCounts.get(appKey);
        Long targetCount = targetRecordCounts.get(appKey);

        if (sourceCount == null) {
            result.setStatus("skipped");
            result.setMessage("No source data available");
            return result;
        }

        result.setSourceCount(sourceCount);
        result.setTargetCount(targetCount != null ? targetCount : 0L);

        // Calculate difference
        long diff = Math.abs(sourceCount - result.getTargetCount());
        double diffPercent = sourceCount > 0 ? (double) diff / sourceCount : 0;

        result.setDifference(diff);
        result.setDifferencePercent(diffPercent);

        // Check if within threshold
        if (diffPercent <= INCONSISTENCY_THRESHOLD) {
            result.setStatus("consistent");
            result.setMessage("Record counts are consistent");
        } else {
            result.setStatus("inconsistent");
            result.setMessage(String.format("Record count difference: %.2f%% (threshold: %.2f%%)",
                diffPercent * 100, INCONSISTENCY_THRESHOLD * 100));
        }

        // Store in history
        validationHistory.computeIfAbsent(appKey, k -> new ArrayList<>()).add(result);

        // Keep only last 100 results per app
        List<ValidationResult> history = validationHistory.get(appKey);
        if (history.size() > 100) {
            history.remove(0);
        }

        log.info("Record count validation for {}: source={}, target={}, status={}",
            appKey, sourceCount, result.getTargetCount(), result.getStatus());

        return result;
    }

    /**
     * Validate content sample for an app
     *
     * @param appKey the application key
     * @param sampleSize number of records to validate
     * @return validation result
     */
    public ContentValidationResult validateContent(String appKey, int sampleSize) {
        ContentValidationResult result = new ContentValidationResult();
        result.setAppKey(appKey);
        result.setTimestamp(System.currentTimeMillis());
        result.setSampleSize(sampleSize);
        result.setType("content");

        // Simulated validation - would fetch actual records in production
        int validated = Math.min(sampleSize, 10); // Simulate having some records
        result.setValidatedCount(validated);
        result.setMismatchCount(0); // No mismatches in simulation

        double matchRate = validated > 0 ? (double) (validated - result.getMismatchCount()) / validated : 1.0;
        result.setMatchRate(matchRate);

        if (matchRate >= 0.95) {
            result.setStatus("consistent");
            result.setMessage("Content validation passed");
        } else {
            result.setStatus("inconsistent");
            result.setMessage(String.format("Content mismatch rate: %.2f%%", (1 - matchRate) * 100));
        }

        log.info("Content validation for {}: sample={}, validated={}, mismatches={}, status={}",
            appKey, sampleSize, validated, result.getMismatchCount(), result.getStatus());

        return result;
    }

    /**
     * Run full validation for all apps
     *
     * @return list of validation results
     */
    public List<ValidationResult> validateAll() {
        List<ValidationResult> results = new ArrayList<>();

        for (String appKey : sourceRecordCounts.keySet()) {
            results.add(validateRecordCount(appKey));
        }

        return results;
    }

    /**
     * Get validation history for an app
     *
     * @param appKey the application key
     * @param limit max number of results
     * @return list of validation results
     */
    public List<ValidationResult> getValidationHistory(String appKey, int limit) {
        List<ValidationResult> history = validationHistory.get(appKey);
        if (history == null || history.isEmpty()) {
            return List.of();
        }

        // Return last N results
        int fromIndex = Math.max(0, history.size() - limit);
        return new ArrayList<>(history.subList(fromIndex, history.size()));
    }

    /**
     * Get inconsistent validations
     *
     * @return list of inconsistent validations
     */
    public List<ValidationResult> getInconsistentValidations() {
        List<ValidationResult> inconsistent = new ArrayList<>();

        for (List<ValidationResult> history : validationHistory.values()) {
            for (ValidationResult result : history) {
                if ("inconsistent".equals(result.getStatus())) {
                    inconsistent.add(result);
                }
            }
        }

        // Sort by timestamp descending
        inconsistent.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));

        return inconsistent;
    }

    /**
     * Compensate for missing records
     *
     * @param appKey the application key
     * @return number of records compensated
     */
    public int compensateMissingRecords(String appKey) {
        ValidationResult lastValidation = getLastValidation(appKey);
        if (lastValidation == null || !"inconsistent".equals(lastValidation.getStatus())) {
            return 0;
        }

        long missingCount = lastValidation.getSourceCount() - lastValidation.getTargetCount();
        if (missingCount <= 0) {
            return 0;
        }

        // Simulate compensation - would trigger sync job in production
        log.info("Compensating {} missing records for appKey={}", missingCount, appKey);

        // Update target count to simulate successful compensation
        Long currentTarget = targetRecordCounts.getOrDefault(appKey, 0L);
        targetRecordCounts.put(appKey, currentTarget + missingCount);

        return (int) missingCount;
    }

    /**
     * Set source record count (for testing/simulation)
     */
    public void setSourceRecordCount(String appKey, long count) {
        sourceRecordCounts.put(appKey, count);
    }

    /**
     * Set target record count (for testing/simulation)
     */
    public void setTargetRecordCount(String appKey, long count) {
        targetRecordCounts.put(appKey, count);
    }

    /**
     * Get last validation result for an app
     */
    private ValidationResult getLastValidation(String appKey) {
        List<ValidationResult> history = validationHistory.get(appKey);
        if (history == null || history.isEmpty()) {
            return null;
        }
        return history.get(history.size() - 1);
    }

    /**
     * Scheduled validation - runs every hour
     */
    @Scheduled(cron = "0 0 * * * ?")
    public void scheduledValidation() {
        log.info("Starting scheduled data consistency validation");
        List<ValidationResult> results = validateAll();

        long inconsistentCount = results.stream()
                .filter(r -> "inconsistent".equals(r.getStatus()))
                .count();

        log.info("Scheduled validation completed: {} apps checked, {} inconsistent",
            results.size(), inconsistentCount);

        // TODO: Send alert if inconsistencies found
    }

    /**
     * Validation result
     */
    public static class ValidationResult {
        private String appKey;
        private long timestamp;
        private String type;
        private String status; // consistent, inconsistent, skipped
        private String message;
        private long sourceCount;
        private long targetCount;
        private long difference;
        private double differencePercent;

        public String getAppKey() { return appKey; }
        public void setAppKey(String appKey) { this.appKey = appKey; }

        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public long getSourceCount() { return sourceCount; }
        public void setSourceCount(long sourceCount) { this.sourceCount = sourceCount; }

        public long getTargetCount() { return targetCount; }
        public void setTargetCount(long targetCount) { this.targetCount = targetCount; }

        public long getDifference() { return difference; }
        public void setDifference(long difference) { this.difference = difference; }

        public double getDifferencePercent() { return differencePercent; }
        public void setDifferencePercent(double differencePercent) { this.differencePercent = differencePercent; }
    }

    /**
     * Content validation result
     */
    public static class ContentValidationResult extends ValidationResult {
        private int sampleSize;
        private int validatedCount;
        private int mismatchCount;
        private double matchRate;

        public int getSampleSize() { return sampleSize; }
        public void setSampleSize(int sampleSize) { this.sampleSize = sampleSize; }

        public int getValidatedCount() { return validatedCount; }
        public void setValidatedCount(int validatedCount) { this.validatedCount = validatedCount; }

        public int getMismatchCount() { return mismatchCount; }
        public void setMismatchCount(int mismatchCount) { this.mismatchCount = mismatchCount; }

        public double getMatchRate() { return matchRate; }
        public void setMatchRate(double matchRate) { this.matchRate = matchRate; }
    }
}
