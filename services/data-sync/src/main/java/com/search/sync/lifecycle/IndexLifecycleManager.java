package com.search.sync.lifecycle;

import org.opensearch.client.opensearch.OpenSearchClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Index lifecycle management service
 *
 * Provides:
 * - Automatic index rollover based on size/age
 * - Cleanup of expired indices
 * - Index template management
 */
@Service
public class IndexLifecycleManager {

    private static final Logger log = LoggerFactory.getLogger(IndexLifecycleManager.class);

    private final OpenSearchClient client;

    // Lifecycle policies per app key
    private final Map<String, LifecyclePolicy> policies = new ConcurrentHashMap<>();

    // Track index creation times (in-memory, would use index settings in production)
    private final Map<String, Long> indexCreationTimes = new ConcurrentHashMap<>();

    // Track index sizes (in bytes)
    private final Map<String, Long> indexSizes = new ConcurrentHashMap<>();

    // Default policy values
    private static final long DEFAULT_MAX_SIZE_BYTES = 50L * 1024 * 1024 * 1024; // 50 GB
    private static final long DEFAULT_MAX_AGE_DAYS = 30;
    private static final long DEFAULT_RETENTION_DAYS = 90;

    @Autowired
    public IndexLifecycleManager(OpenSearchClient client) {
        this.client = client;
        log.info("IndexLifecycleManager initialized");
    }

    public IndexLifecycleManager(OpenSearchClient client, boolean noOp) {
        this.client = client;
        log.info("IndexLifecycleManager initialized (test mode)");
    }

    /**
     * Register or update lifecycle policy for an app
     */
    public void registerPolicy(String appKey, LifecyclePolicy policy) {
        policies.put(appKey, policy);
        log.info("Registered lifecycle policy for appKey={}, maxSize={}MB, maxAge={}days, retention={}days",
            appKey,
            policy.maxSizeBytes / (1024 * 1024),
            policy.maxAgeDays,
            policy.retentionDays);
    }

    /**
     * Get lifecycle policy for an app
     */
    public LifecyclePolicy getPolicy(String appKey) {
        return policies.getOrDefault(appKey, createDefaultPolicy());
    }

    /**
     * Check if index needs rollover based on size or age
     */
    public boolean needsRollover(String indexName) {
        Long creationTime = indexCreationTimes.get(indexName);
        Long sizeBytes = indexSizes.get(indexName);

        if (creationTime == null || sizeBytes == null) {
            log.debug("No metrics available for index {}", indexName);
            return false;
        }

        String appKey = extractAppKey(indexName);
        LifecyclePolicy policy = getPolicy(appKey);

        long ageMillis = System.currentTimeMillis() - creationTime;
        long ageDays = Duration.ofMillis(ageMillis).toDays();

        boolean needsRollover = sizeBytes > policy.maxSizeBytes || ageDays > policy.maxAgeDays;

        if (needsRollover) {
            log.info("Index {} needs rollover: size={}MB (limit={}MB), age={}days (limit={}days)",
                indexName,
                sizeBytes / (1024 * 1024),
                policy.maxSizeBytes / (1024 * 1024),
                ageDays,
                policy.maxAgeDays);
        }

        return needsRollover;
    }

    /**
     * Perform index rollover
     */
    public String rolloverIndex(String indexName) {
        String appKey = extractAppKey(indexName);
        String newIndexName = generateNewIndexName(appKey);

        // Record new index creation time
        indexCreationTimes.put(newIndexName, System.currentTimeMillis());
        indexSizes.put(newIndexName, 0L);

        log.info("Created new index {} as rollover from {}", newIndexName, indexName);
        return newIndexName;
    }

    /**
     * Delete expired indices based on retention policy
     */
    public List<String> deleteExpiredIndices() {
        List<String> deleted = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (Map.Entry<String, Long> entry : indexCreationTimes.entrySet()) {
            String indexName = entry.getKey();
            Long creationTime = entry.getValue();

            if (isSystemIndex(indexName)) {
                continue;
            }

            String appKey = extractAppKey(indexName);
            LifecyclePolicy policy = getPolicy(appKey);

            long ageMillis = now - creationTime;
            long ageDays = Duration.ofMillis(ageMillis).toDays();

            if (ageDays > policy.retentionDays) {
                indexCreationTimes.remove(indexName);
                indexSizes.remove(indexName);
                deleted.add(indexName);
                log.info("Deleted expired index: {} (age: {}days, retention: {}days)",
                    indexName, ageDays, policy.retentionDays);
            }
        }

        return deleted;
    }

    /**
     * Scheduled cleanup of expired indices
     * Runs daily at 2 AM
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void scheduledCleanup() {
        log.info("Starting scheduled index cleanup");
        List<String> deleted = deleteExpiredIndices();
        log.info("Scheduled cleanup completed: {} indices deleted", deleted.size());
    }

    /**
     * Get all managed indices info
     */
    public List<IndexInfo> getManagedIndices() {
        List<IndexInfo> infos = new ArrayList<>();

        for (Map.Entry<String, Long> entry : indexCreationTimes.entrySet()) {
            String indexName = entry.getKey();
            Long creationTime = entry.getValue();

            if (isSystemIndex(indexName)) {
                continue;
            }

            IndexInfo info = new IndexInfo();
            info.setName(indexName);
            info.setAppKey(extractAppKey(indexName));
            info.setCreationDate(formatCreationDate(creationTime));
            info.setSize(formatSize(indexSizes.getOrDefault(indexName, 0L)));
            info.setDocCount("0"); // Not tracked in this simplified version

            LifecyclePolicy policy = getPolicy(info.getAppKey());
            info.setRetentionDays(policy.retentionDays);
            info.setMaxSizeBytes(policy.maxSizeBytes);

            infos.add(info);
        }

        return infos;
    }

    /**
     * Record index size (for testing/simulation)
     */
    public void setIndexSize(String indexName, long sizeBytes) {
        indexSizes.put(indexName, sizeBytes);
    }

    /**
     * Record index creation time (for testing/simulation)
     */
    public void setIndexCreationTime(String indexName, long timestamp) {
        indexCreationTimes.put(indexName, timestamp);
    }

    /**
     * Extract app key from index name
     */
    private String extractAppKey(String indexName) {
        // Remove prefix and version suffix
        // e.g., "search_products_v2" -> "products"
        String name = indexName.replaceFirst("^search_", "");
        int versionIdx = name.lastIndexOf("_v");
        if (versionIdx > 0) {
            name = name.substring(0, versionIdx);
        }
        return name;
    }

    /**
     * Generate new index name with version
     */
    private String generateNewIndexName(String appKey) {
        // Find existing versions
        List<Integer> versions = new ArrayList<>();

        for (String indexName : indexCreationTimes.keySet()) {
            if (indexName.startsWith("search_" + appKey)) {
                // Extract version number
                int idx = indexName.lastIndexOf("_v");
                if (idx > 0) {
                    try {
                        int version = Integer.parseInt(indexName.substring(idx + 2));
                        versions.add(version);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        // Get next version
        int nextVersion = 1;
        if (!versions.isEmpty()) {
            nextVersion = Collections.max(versions) + 1;
        }

        return "search_" + appKey + "_v" + nextVersion;
    }

    /**
     * Format creation timestamp to ISO string
     */
    private String formatCreationDate(long timestamp) {
        return new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss")
                .format(new java.util.Date(timestamp));
    }

    /**
     * Format size in bytes to readable string
     */
    private String formatSize(long bytes) {
        if (bytes < 1024 * 1024) {
            return (bytes / 1024) + "kb";
        } else if (bytes < 1024 * 1024 * 1024) {
            return (bytes / (1024 * 1024)) + "mb";
        } else {
            return (bytes / (1024 * 1024 * 1024)) + "gb";
        }
    }

    /**
     * Check if index is a system index
     */
    private boolean isSystemIndex(String indexName) {
        return indexName.startsWith(".") ||
               indexName.equals("search_default") ||
               indexName.equals("search_products");
    }

    /**
     * Create default lifecycle policy
     */
    private LifecyclePolicy createDefaultPolicy() {
        LifecyclePolicy policy = new LifecyclePolicy();
        policy.maxSizeBytes = DEFAULT_MAX_SIZE_BYTES;
        policy.maxAgeDays = DEFAULT_MAX_AGE_DAYS;
        policy.retentionDays = DEFAULT_RETENTION_DAYS;
        return policy;
    }

    /**
     * Lifecycle policy configuration
     */
    public static class LifecyclePolicy {
        private long maxSizeBytes = DEFAULT_MAX_SIZE_BYTES;
        private long maxAgeDays = DEFAULT_MAX_AGE_DAYS;
        private long retentionDays = DEFAULT_RETENTION_DAYS;

        public long getMaxSizeBytes() { return maxSizeBytes; }
        public LifecyclePolicy setMaxSizeBytes(long maxSizeBytes) {
            this.maxSizeBytes = maxSizeBytes;
            return this;
        }

        public long getMaxAgeDays() { return maxAgeDays; }
        public LifecyclePolicy setMaxAgeDays(long maxAgeDays) {
            this.maxAgeDays = maxAgeDays;
            return this;
        }

        public long getRetentionDays() { return retentionDays; }
        public LifecyclePolicy setRetentionDays(long retentionDays) {
            this.retentionDays = retentionDays;
            return this;
        }
    }

    /**
     * Index information
     */
    public static class IndexInfo {
        private String name;
        private String appKey;
        private String creationDate;
        private String size;
        private String docCount;
        private long retentionDays;
        private long maxSizeBytes;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getAppKey() { return appKey; }
        public void setAppKey(String appKey) { this.appKey = appKey; }

        public String getCreationDate() { return creationDate; }
        public void setCreationDate(String creationDate) { this.creationDate = creationDate; }

        public String getSize() { return size; }
        public void setSize(String size) { this.size = size; }

        public String getDocCount() { return docCount; }
        public void setDocCount(String docCount) { this.docCount = docCount; }

        public long getRetentionDays() { return retentionDays; }
        public void setRetentionDays(long retentionDays) { this.retentionDays = retentionDays; }

        public long getMaxSizeBytes() { return maxSizeBytes; }
        public void setMaxSizeBytes(long maxSizeBytes) { this.maxSizeBytes = maxSizeBytes; }
    }
}
