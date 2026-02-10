package com.search.sync.canary;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for canary deployment management
 *
 * Provides endpoints for:
 * - Creating/updating canary deployments
 * - Getting canary status
 * - Adjusting canary traffic percentage
 * - Completing canary (switching to full traffic)
 */
@RestController
@RequestMapping("/api/v1/canary")
public class CanaryController {

    private static final Logger log = LoggerFactory.getLogger(CanaryController.class);

    private final CanaryConfig canaryConfig;

    public CanaryController(CanaryConfig canaryConfig) {
        this.canaryConfig = canaryConfig;
    }

    /**
     * Get all canary deployments status
     *
     * GET /api/v1/canary/status
     *
     * @return map of app keys to canary status
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        Map<String, CanaryConfig.CanaryStatus> deployments = canaryConfig.getStatus();

        Map<String, Object> response = new HashMap<>();
        response.put("deployments", deployments);
        response.put("total", deployments.size());

        return ResponseEntity.ok(response);
    }

    /**
     * Get canary status for a specific app
     *
     * GET /api/v1/canary/status/{appKey}
     *
     * @param appKey the application key
     * @return canary status
     */
    @GetMapping("/status/{appKey}")
    public ResponseEntity<CanaryConfig.CanaryStatus> getAppStatus(@PathVariable String appKey) {
        CanaryConfig.CanaryDeployment deployment = canaryConfig.getDeployment(appKey);

        if (deployment == null) {
            return ResponseEntity.notFound().build();
        }

        CanaryConfig.CanaryStatus status = new CanaryConfig.CanaryStatus();
        status.appKey = appKey;
        status.enabled = deployment.enabled;
        status.trafficPercentage = deployment.trafficPercentage;
        status.sourceIndex = deployment.sourceIndex;
        status.targetIndex = deployment.targetIndex;

        return ResponseEntity.ok(status);
    }

    /**
     * Create or update canary deployment
     *
     * PUT /api/v1/canary/deployment/{appKey}
     *
     * @param appKey the application key
     * @param deployment the canary deployment configuration
     * @return updated status
     */
    @PutMapping("/deployment/{appKey}")
    public ResponseEntity<CanaryConfig.CanaryStatus> setDeployment(
            @PathVariable String appKey,
            @RequestBody CanaryConfig.CanaryDeployment deployment) {

        deployment.createdAt = System.currentTimeMillis();
        canaryConfig.setDeployment(appKey, deployment);

        log.info("Canary deployment updated: appKey={}, enabled={}, traffic={}%",
            appKey, deployment.enabled, deployment.trafficPercentage);

        return ResponseEntity.ok(getStatusForApp(appKey, deployment));
    }

    /**
     * Update canary traffic percentage
     *
     * PATCH /api/v1/canary/traffic/{appKey}?percentage=50
     *
     * @param appKey the application key
     * @param percentage new traffic percentage (0-100)
     * @return updated status
     */
    @PatchMapping("/traffic/{appKey}")
    public ResponseEntity<CanaryConfig.CanaryStatus> updateTraffic(
            @PathVariable String appKey,
            @RequestParam int percentage) {

        if (percentage < 0 || percentage > 100) {
            return ResponseEntity.badRequest().build();
        }

        CanaryConfig.CanaryDeployment deployment = canaryConfig.getDeployment(appKey);

        if (deployment == null) {
            return ResponseEntity.notFound().build();
        }

        int oldPercentage = deployment.trafficPercentage;
        deployment.trafficPercentage = percentage;

        // Auto-enable if setting traffic > 0
        if (percentage > 0 && !deployment.enabled) {
            deployment.enabled = true;
        }

        canaryConfig.setDeployment(appKey, deployment);

        log.info("Canary traffic updated: appKey={}, {}% -> {}%", appKey, oldPercentage, percentage);

        return ResponseEntity.ok(getStatusForApp(appKey, deployment));
    }

    /**
     * Enable canary deployment
     *
     * POST /api/v1/canary/enable/{appKey}
     *
     * @param appKey the application key
     * @return updated status
     */
    @PostMapping("/enable/{appKey}")
    public ResponseEntity<CanaryConfig.CanaryStatus> enableCanary(@PathVariable String appKey) {
        CanaryConfig.CanaryDeployment deployment = canaryConfig.getDeployment(appKey);

        if (deployment == null) {
            return ResponseEntity.notFound().build();
        }

        deployment.enabled = true;
        canaryConfig.setDeployment(appKey, deployment);

        log.info("Canary enabled for appKey={}", appKey);

        return ResponseEntity.ok(getStatusForApp(appKey, deployment));
    }

    /**
     * Disable canary deployment
     *
     * POST /api/v1/canary/disable/{appKey}
     *
     * @param appKey the application key
     * @return updated status
     */
    @PostMapping("/disable/{appKey}")
    public ResponseEntity<CanaryConfig.CanaryStatus> disableCanary(@PathVariable String appKey) {
        CanaryConfig.CanaryDeployment deployment = canaryConfig.getDeployment(appKey);

        if (deployment == null) {
            return ResponseEntity.notFound().build();
        }

        deployment.enabled = false;
        canaryConfig.setDeployment(appKey, deployment);

        log.info("Canary disabled for appKey={}", appKey);

        return ResponseEntity.ok(getStatusForApp(appKey, deployment));
    }

    /**
     * Complete canary (switch to 100% traffic)
     *
     * POST /api/v1/canary/complete/{appKey}
     *
     * @param appKey the application key
     * @return completion message
     */
    @PostMapping("/complete/{appKey}")
    public ResponseEntity<Map<String, Object>> completeCanary(@PathVariable String appKey) {
        CanaryConfig.CanaryDeployment deployment = canaryConfig.getDeployment(appKey);

        if (deployment == null) {
            return ResponseEntity.notFound().build();
        }

        // Set to 100% traffic
        deployment.trafficPercentage = 100;
        deployment.enabled = true;
        canaryConfig.setDeployment(appKey, deployment);

        log.info("Canary completed for appKey={}, switching to 100% traffic on target index: {}",
            appKey, deployment.targetIndex);

        Map<String, Object> response = new HashMap<>();
        response.put("appKey", appKey);
        response.put("message", "Canary deployment completed successfully");
        response.put("targetIndex", deployment.targetIndex);
        response.put("trafficPercentage", 100);

        return ResponseEntity.ok(response);
    }

    /**
     * Delete canary deployment
     *
     * DELETE /api/v1/canary/deployment/{appKey}
     *
     * @param appKey the application key
     * @return 204 on success
     */
    @DeleteMapping("/deployment/{appKey}")
    public ResponseEntity<Void> deleteDeployment(@PathVariable String appKey) {
        CanaryConfig.CanaryDeployment existing = canaryConfig.getDeployment(appKey);

        if (existing == null) {
            return ResponseEntity.notFound().build();
        }

        canaryConfig.removeDeployment(appKey);

        log.info("Canary deployment deleted for appKey={}", appKey);

        return ResponseEntity.noContent().build();
    }

    /**
     * Test routing for a user
     *
     * GET /api/v1/canary/route/{appKey}?userId=user123
     *
     * @param appKey the application key
     * @param userId the user ID
     * @return routing decision
     */
    @GetMapping("/route/{appKey}")
    public ResponseEntity<Map<String, Object>> testRouting(
            @PathVariable String appKey,
            @RequestParam String userId) {

        boolean routeToCanary = canaryConfig.shouldRouteToCanary(appKey, userId);
        CanaryConfig.CanaryDeployment deployment = canaryConfig.getDeployment(appKey);

        Map<String, Object> response = new HashMap<>();
        response.put("appKey", appKey);
        response.put("userId", userId);
        response.put("routeToCanary", routeToCanary);

        if (deployment != null) {
            response.put("sourceIndex", deployment.sourceIndex);
            response.put("targetIndex", deployment.targetIndex);
            response.put("selectedIndex", routeToCanary ? deployment.targetIndex : deployment.sourceIndex);
        }

        return ResponseEntity.ok(response);
    }

    /**
     * Helper to get status for an app
     */
    private CanaryConfig.CanaryStatus getStatusForApp(String appKey, CanaryConfig.CanaryDeployment deployment) {
        CanaryConfig.CanaryStatus status = new CanaryConfig.CanaryStatus();
        status.appKey = appKey;
        status.enabled = deployment.enabled;
        status.trafficPercentage = deployment.trafficPercentage;
        status.sourceIndex = deployment.sourceIndex;
        status.targetIndex = deployment.targetIndex;

        // Determine phase
        if (!deployment.enabled) {
            status.phase = "disabled";
        } else if (deployment.trafficPercentage == 0) {
            status.phase = "initialized";
        } else if (deployment.trafficPercentage < 10) {
            status.phase = "beta";
        } else if (deployment.trafficPercentage < 50) {
            status.phase = "gradual";
        } else if (deployment.trafficPercentage < 100) {
            status.phase = "majority";
        } else {
            status.phase = "full";
        }

        return status;
    }
}
