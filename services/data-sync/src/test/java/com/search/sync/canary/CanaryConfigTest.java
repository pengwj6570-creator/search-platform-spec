package com.search.sync.canary;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for CanaryConfig
 */
class CanaryConfigTest {

    private CanaryConfig canaryConfig;

    @BeforeEach
    void setUp() {
        canaryConfig = new CanaryConfig();
    }

    @Test
    void testCreateDeployment() {
        CanaryConfig.CanaryDeployment deployment = new CanaryConfig.CanaryDeployment();
        deployment.enabled = true;
        deployment.trafficPercentage = 10;
        deployment.sourceIndex = "search_products_v1";
        deployment.targetIndex = "search_products_v2";

        canaryConfig.setDeployment("products", deployment);

        CanaryConfig.CanaryDeployment retrieved = canaryConfig.getDeployment("products");

        assertNotNull(retrieved);
        assertTrue(retrieved.enabled);
        assertEquals(10, retrieved.trafficPercentage);
        assertEquals("search_products_v1", retrieved.sourceIndex);
        assertEquals("search_products_v2", retrieved.targetIndex);
    }

    @Test
    void testShouldRouteToCanaryWhenEnabled() {
        CanaryConfig.CanaryDeployment deployment = new CanaryConfig.CanaryDeployment();
        deployment.enabled = true;
        deployment.trafficPercentage = 100; // All traffic to canary

        canaryConfig.setDeployment("products", deployment);

        assertTrue(canaryConfig.shouldRouteToCanary("products", "user123"));
    }

    @Test
    void testShouldNotRouteToCanaryWhenDisabled() {
        CanaryConfig.CanaryDeployment deployment = new CanaryConfig.CanaryDeployment();
        deployment.enabled = false;
        deployment.trafficPercentage = 100;

        canaryConfig.setDeployment("products", deployment);

        assertFalse(canaryConfig.shouldRouteToCanary("products", "user123"));
    }

    @Test
    void testShouldRouteToCanaryWithPartialTraffic() {
        CanaryConfig.CanaryDeployment deployment = new CanaryConfig.CanaryDeployment();
        deployment.enabled = true;
        deployment.trafficPercentage = 50; // 50% traffic

        canaryConfig.setDeployment("products", deployment);

        // Test multiple users - should get roughly 50/50 split
        int canaryCount = 0;
        int totalUsers = 1000;

        for (int i = 0; i < totalUsers; i++) {
            if (canaryConfig.shouldRouteToCanary("products", "user" + i)) {
                canaryCount++;
            }
        }

        // Should be roughly 50% (between 40% and 60%)
        double ratio = (double) canaryCount / totalUsers;
        assertTrue(ratio > 0.4 && ratio < 0.6,
            "Expected ~50% ratio, got " + (ratio * 100) + "%");
    }

    @Test
    void testConsistentRoutingForSameUser() {
        CanaryConfig.CanaryDeployment deployment = new CanaryConfig.CanaryDeployment();
        deployment.enabled = true;
        deployment.trafficPercentage = 50;

        canaryConfig.setDeployment("products", deployment);

        // Same user should always get same routing
        boolean firstRoute = canaryConfig.shouldRouteToCanary("products", "user123");
        boolean secondRoute = canaryConfig.shouldRouteToCanary("products", "user123");

        assertEquals(firstRoute, secondRoute);
    }

    @Test
    void testRemoveDeployment() {
        CanaryConfig.CanaryDeployment deployment = new CanaryConfig.CanaryDeployment();
        deployment.enabled = true;
        canaryConfig.setDeployment("products", deployment);

        assertNotNull(canaryConfig.getDeployment("products"));

        canaryConfig.removeDeployment("products");

        assertNull(canaryConfig.getDeployment("products"));
    }

    @Test
    void testGetStatusForAllApps() {
        // Create multiple deployments
        CanaryConfig.CanaryDeployment products = new CanaryConfig.CanaryDeployment();
        products.enabled = true;
        products.trafficPercentage = 25;
        products.sourceIndex = "search_products_v1";
        products.targetIndex = "search_products_v2";

        CanaryConfig.CanaryDeployment articles = new CanaryConfig.CanaryDeployment();
        articles.enabled = false;
        articles.trafficPercentage = 0;
        articles.sourceIndex = "search_articles_v1";
        articles.targetIndex = "search_articles_v2";

        canaryConfig.setDeployment("products", products);
        canaryConfig.setDeployment("articles", articles);

        Map<String, CanaryConfig.CanaryStatus> status = canaryConfig.getStatus();

        assertEquals(2, status.size());
        assertTrue(status.get("products").enabled);
        assertFalse(status.get("articles").enabled);
    }

    @Test
    void testPhaseDetermination() {
        // Test different traffic percentages
        CanaryConfig.CanaryDeployment deployment0 = new CanaryConfig.CanaryDeployment();
        deployment0.enabled = true;
        deployment0.trafficPercentage = 0;
        deployment0.sourceIndex = "v1";
        deployment0.targetIndex = "v2";

        CanaryConfig.CanaryDeployment deployment5 = new CanaryConfig.CanaryDeployment();
        deployment5.enabled = true;
        deployment5.trafficPercentage = 5;
        deployment5.sourceIndex = "v1";
        deployment5.targetIndex = "v2";

        CanaryConfig.CanaryDeployment deployment25 = new CanaryConfig.CanaryDeployment();
        deployment25.enabled = true;
        deployment25.trafficPercentage = 25;
        deployment25.sourceIndex = "v1";
        deployment25.targetIndex = "v2";

        CanaryConfig.CanaryDeployment deployment75 = new CanaryConfig.CanaryDeployment();
        deployment75.enabled = true;
        deployment75.trafficPercentage = 75;
        deployment75.sourceIndex = "v1";
        deployment75.targetIndex = "v2";

        CanaryConfig.CanaryDeployment deployment100 = new CanaryConfig.CanaryDeployment();
        deployment100.enabled = true;
        deployment100.trafficPercentage = 100;
        deployment100.sourceIndex = "v1";
        deployment100.targetIndex = "v2";

        canaryConfig.setDeployment("test0", deployment0);
        canaryConfig.setDeployment("test5", deployment5);
        canaryConfig.setDeployment("test25", deployment25);
        canaryConfig.setDeployment("test75", deployment75);
        canaryConfig.setDeployment("test100", deployment100);

        Map<String, CanaryConfig.CanaryStatus> updatedStatus = canaryConfig.getStatus();

        assertEquals("initialized", updatedStatus.get("test0").getPhase());
        assertEquals("beta", updatedStatus.get("test5").getPhase());
        assertEquals("gradual", updatedStatus.get("test25").getPhase());
        assertEquals("majority", updatedStatus.get("test75").getPhase());
        assertEquals("full", updatedStatus.get("test100").getPhase());
    }

    @Test
    void testPhaseDeterminationDisabled() {
        CanaryConfig.CanaryDeployment deployment = new CanaryConfig.CanaryDeployment();
        deployment.enabled = false;
        deployment.trafficPercentage = 50;

        canaryConfig.setDeployment("products", deployment);

        Map<String, CanaryConfig.CanaryStatus> status = canaryConfig.getStatus();

        assertEquals("disabled", status.get("products").phase);
    }

    @Test
    void testZeroPercentTrafficRoutesNoOne() {
        CanaryConfig.CanaryDeployment deployment = new CanaryConfig.CanaryDeployment();
        deployment.enabled = true;
        deployment.trafficPercentage = 0;

        canaryConfig.setDeployment("products", deployment);

        // No users should route to canary with 0% traffic
        for (int i = 0; i < 100; i++) {
            assertFalse(canaryConfig.shouldRouteToCanary("products", "user" + i));
        }
    }

    @Test
    void testHundredPercentTrafficRoutesAll() {
        CanaryConfig.CanaryDeployment deployment = new CanaryConfig.CanaryDeployment();
        deployment.enabled = true;
        deployment.trafficPercentage = 100;

        canaryConfig.setDeployment("products", deployment);

        // All users should route to canary with 100% traffic
        for (int i = 0; i < 100; i++) {
            assertTrue(canaryConfig.shouldRouteToCanary("products", "user" + i));
        }
    }

    @Test
    void testDeploymentDefaults() {
        CanaryConfig.CanaryDeployment deployment = new CanaryConfig.CanaryDeployment();

        assertFalse(deployment.enabled);
        assertEquals(0, deployment.trafficPercentage);
        assertNull(deployment.sourceIndex);
        assertNull(deployment.targetIndex);
        assertTrue(deployment.createdAt > 0);
    }

    @Test
    void testDeploymentSetters() {
        CanaryConfig.CanaryDeployment deployment = new CanaryConfig.CanaryDeployment();
        deployment.setEnabled(true);
        deployment.setTrafficPercentage(75);
        deployment.setSourceIndex("old_index");
        deployment.setTargetIndex("new_index");
        deployment.setCreatedAt(12345L);

        assertTrue(deployment.enabled);
        assertEquals(75, deployment.trafficPercentage);
        assertEquals("old_index", deployment.sourceIndex);
        assertEquals("new_index", deployment.targetIndex);
        assertEquals(12345L, deployment.createdAt);
    }

    @Test
    void testGetNonExistentDeployment() {
        assertNull(canaryConfig.getDeployment("nonexistent"));
    }

    @Test
    void testEmptyStatus() {
        Map<String, CanaryConfig.CanaryStatus> status = canaryConfig.getStatus();

        assertTrue(status.isEmpty());
    }
}
