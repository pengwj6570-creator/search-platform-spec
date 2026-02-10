package com.search.sync.canary;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Canary deployment configuration
 *
 * Manages canary release settings for gradual rollout.
 */
@Component
public class CanaryConfig {

    private static final Logger log = LoggerFactory.getLogger(CanaryConfig.class);

    // Canary deployment configurations per app
    private final Map<String, CanaryDeployment> deployments = new ConcurrentHashMap<>();

    /**
     * Get canary deployment for an app
     */
    public CanaryDeployment getDeployment(String appKey) {
        return deployments.get(appKey);
    }

    /**
     * Set canary deployment for an app
     */
    public void setDeployment(String appKey, CanaryDeployment deployment) {
        deployments.put(appKey, deployment);
        log.info("Set canary deployment for appKey={}, traffic={}%, targetIndex={}",
            appKey, deployment.trafficPercentage, deployment.targetIndex);
    }

    /**
     * Remove canary deployment for an app
     */
    public void removeDeployment(String appKey) {
        CanaryDeployment removed = deployments.remove(appKey);
        if (removed != null) {
            log.info("Removed canary deployment for appKey={}", appKey);
        }
    }

    /**
     * Check if traffic should go to canary index
     *
     * @param appKey the application key
     * @param userId the user ID (for consistent hashing)
     * @return true if traffic should go to canary
     */
    public boolean shouldRouteToCanary(String appKey, String userId) {
        CanaryDeployment deployment = deployments.get(appKey);

        if (deployment == null || !deployment.enabled) {
            return false;
        }

        // Consistent hashing based on user ID
        int userHash = Math.abs(userId.hashCode());
        boolean inCanary = (userHash % 100) < deployment.trafficPercentage;

        if (inCanary && log.isDebugEnabled()) {
            log.debug("Routing user {} to canary index for appKey={}", userId, appKey);
        }

        return inCanary;
    }

    /**
     * Get current canary status for all apps
     */
    public Map<String, CanaryStatus> getStatus() {
        Map<String, CanaryStatus> status = new HashMap<>();

        for (Map.Entry<String, CanaryDeployment> entry : deployments.entrySet()) {
            CanaryDeployment deployment = entry.getValue();
            CanaryStatus s = new CanaryStatus();
            s.appKey = entry.getKey();
            s.enabled = deployment.enabled;
            s.trafficPercentage = deployment.trafficPercentage;
            s.targetIndex = deployment.targetIndex;
            s.sourceIndex = deployment.sourceIndex;
            s.phase = determinePhase(deployment);
            status.put(entry.getKey(), s);
        }

        return status;
    }

    /**
     * Determine canary phase based on traffic percentage
     */
    private String determinePhase(CanaryDeployment deployment) {
        if (!deployment.enabled) {
            return "disabled";
        } else if (deployment.trafficPercentage == 0) {
            return "initialized";
        } else if (deployment.trafficPercentage < 10) {
            return "beta";
        } else if (deployment.trafficPercentage < 50) {
            return "gradual";
        } else if (deployment.trafficPercentage < 100) {
            return "majority";
        } else {
            return "full";
        }
    }

    /**
     * Canary deployment configuration
     */
    public static class CanaryDeployment {
        @JsonProperty("enabled")
        public boolean enabled = false;

        @JsonProperty("trafficPercentage")
        public int trafficPercentage = 0; // 0-100

        @JsonProperty("sourceIndex")
        public String sourceIndex; // Current production index

        @JsonProperty("targetIndex")
        public String targetIndex; // New canary index

        @JsonProperty("createdAt")
        public long createdAt = System.currentTimeMillis();

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }

        public int getTrafficPercentage() { return trafficPercentage; }
        public void setTrafficPercentage(int trafficPercentage) { this.trafficPercentage = trafficPercentage; }

        public String getSourceIndex() { return sourceIndex; }
        public void setSourceIndex(String sourceIndex) { this.sourceIndex = sourceIndex; }

        public String getTargetIndex() { return targetIndex; }
        public void setTargetIndex(String targetIndex) { this.targetIndex = targetIndex; }

        public long getCreatedAt() { return createdAt; }
        public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    }

    /**
     * Canary status
     */
    public static class CanaryStatus {
        public String appKey;
        public boolean enabled;
        public int trafficPercentage;
        public String sourceIndex;
        public String targetIndex;
        public String phase; // disabled, initialized, beta, gradual, majority, full

        public String getAppKey() { return appKey; }
        public void setAppKey(String appKey) { this.appKey = appKey; }

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }

        public int getTrafficPercentage() { return trafficPercentage; }
        public void setTrafficPercentage(int trafficPercentage) { this.trafficPercentage = trafficPercentage; }

        public String getSourceIndex() { return sourceIndex; }
        public void setSourceIndex(String sourceIndex) { this.sourceIndex = sourceIndex; }

        public String getTargetIndex() { return targetIndex; }
        public void setTargetIndex(String targetIndex) { this.targetIndex = targetIndex; }

        public String getPhase() { return phase; }
        public void setPhase(String phase) { this.phase = phase; }
    }
}
