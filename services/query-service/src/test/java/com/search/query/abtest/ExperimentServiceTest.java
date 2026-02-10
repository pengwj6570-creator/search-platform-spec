package com.search.query.abtest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ExperimentService
 */
class ExperimentServiceTest {

    private ExperimentService experimentService;

    @BeforeEach
    void setUp() {
        experimentService = new ExperimentService();
    }

    @Test
    void testSaveAndGetExperiment() {
        ExperimentConfig config = new ExperimentConfig();
        config.setName("Test Experiment");
        config.setEnabled(true);
        config.setTrafficPercentage(100);

        Map<String, ExperimentConfig.VariantConfig> variants = new HashMap<>();
        ExperimentConfig.VariantConfig control = new ExperimentConfig.VariantConfig();
        control.setName("control");
        control.setWeight(1.0);
        variants.put("control", control);

        ExperimentConfig.VariantConfig treatment = new ExperimentConfig.VariantConfig();
        treatment.setName("treatment");
        treatment.setWeight(1.0);
        variants.put("treatment", treatment);

        config.setVariants(variants);

        ExperimentConfig saved = experimentService.saveExperiment(config);

        assertNotNull(saved.getId());
        assertEquals("Test Experiment", saved.getName());

        ExperimentConfig retrieved = experimentService.getExperiment(saved.getId());
        assertEquals(saved.getId(), retrieved.getId());
        assertEquals("Test Experiment", retrieved.getName());
    }

    @Test
    void testGetActiveExperiments() {
        ExperimentConfig config = new ExperimentConfig();
        config.setName("Active Experiment");
        config.setEnabled(true);
        config.setTrafficPercentage(100);
        config.setVariants(new HashMap<>());

        experimentService.saveExperiment(config);

        List<ExperimentConfig> active = experimentService.getActiveExperiments();
        assertEquals(1, active.size());
        assertEquals("Active Experiment", active.get(0).getName());
    }

    @Test
    void testGetActiveExperimentsFiltersDisabled() {
        ExperimentConfig config = new ExperimentConfig();
        config.setName("Disabled Experiment");
        config.setEnabled(false);
        config.setTrafficPercentage(100);
        config.setVariants(new HashMap<>());

        experimentService.saveExperiment(config);

        List<ExperimentConfig> active = experimentService.getActiveExperiments();
        assertTrue(active.isEmpty());
    }

    @Test
    void testDeleteExperiment() {
        ExperimentConfig config = new ExperimentConfig();
        config.setName("To Delete");
        config.setEnabled(true);
        config.setTrafficPercentage(100);
        config.setVariants(new HashMap<>());

        ExperimentConfig saved = experimentService.saveExperiment(config);
        assertNotNull(experimentService.getExperiment(saved.getId()));

        experimentService.deleteExperiment(saved.getId());
        assertNull(experimentService.getExperiment(saved.getId()));
    }

    @Test
    void testAssignVariantWithFullTraffic() {
        ExperimentConfig config = new ExperimentConfig();
        config.setId("test-exp");
        config.setEnabled(true);
        config.setTrafficPercentage(100);

        Map<String, ExperimentConfig.VariantConfig> variants = new HashMap<>();
        ExperimentConfig.VariantConfig control = new ExperimentConfig.VariantConfig();
        control.setName("control");
        control.setWeight(1.0);
        variants.put("control", control);

        config.setVariants(variants);

        String variant = experimentService.assignVariant("user123", config);
        assertEquals("control", variant);
    }

    @Test
    void testAssignVariantWithPartialTraffic() {
        ExperimentConfig config = new ExperimentConfig();
        config.setId("test-exp");
        config.setEnabled(true);
        config.setTrafficPercentage(50);

        Map<String, ExperimentConfig.VariantConfig> variants = new HashMap<>();
        ExperimentConfig.VariantConfig control = new ExperimentConfig.VariantConfig();
        control.setName("control");
        control.setWeight(1.0);
        variants.put("control", control);

        config.setVariants(variants);

        // Test with a user ID that should fall within 50% traffic
        String variant = experimentService.assignVariant("user1", config);

        // Either gets variant or null based on hash
        assertTrue(variant == null || "control".equals(variant));
    }

    @Test
    void testAssignVariantWithZeroTraffic() {
        ExperimentConfig config = new ExperimentConfig();
        config.setId("test-exp");
        config.setEnabled(true);
        config.setTrafficPercentage(0);

        Map<String, ExperimentConfig.VariantConfig> variants = new HashMap<>();
        ExperimentConfig.VariantConfig control = new ExperimentConfig.VariantConfig();
        control.setName("control");
        variants.put("control", control);

        config.setVariants(variants);

        String variant = experimentService.assignVariant("user123", config);
        assertNull(variant);
    }

    @Test
    void testAssignVariantDisabledExperiment() {
        ExperimentConfig config = new ExperimentConfig();
        config.setId("test-exp");
        config.setEnabled(false);
        config.setTrafficPercentage(100);

        Map<String, ExperimentConfig.VariantConfig> variants = new HashMap<>();
        ExperimentConfig.VariantConfig control = new ExperimentConfig.VariantConfig();
        control.setName("control");
        variants.put("control", control);

        config.setVariants(variants);

        String variant = experimentService.assignVariant("user123", config);
        assertNull(variant);
    }

    @Test
    void testAssignVariantConsistentHashing() {
        ExperimentConfig config = new ExperimentConfig();
        config.setId("test-exp");
        config.setEnabled(true);
        config.setTrafficPercentage(100);

        Map<String, ExperimentConfig.VariantConfig> variants = new HashMap<>();
        ExperimentConfig.VariantConfig control = new ExperimentConfig.VariantConfig();
        control.setName("control");
        control.setWeight(1.0);
        variants.put("control", control);

        config.setVariants(variants);

        String variant1 = experimentService.assignVariant("user123", config);
        String variant2 = experimentService.assignVariant("user123", config);

        assertEquals(variant1, variant2, "Same user should get same variant");
    }

    @Test
    void testGetVariantConfig() {
        ExperimentConfig config = new ExperimentConfig();
        config.setId("test-exp");

        Map<String, ExperimentConfig.VariantConfig> variants = new HashMap<>();
        ExperimentConfig.VariantConfig control = new ExperimentConfig.VariantConfig();
        control.setName("control");

        Map<String, Object> variantSettings = new HashMap<>();
        variantSettings.put("boostFactor", 2.0);
        control.setConfig(variantSettings);

        variants.put("control", control);
        config.setVariants(variants);

        Map<String, Object> result = experimentService.getVariantConfig("control", config);
        assertEquals(2.0, result.get("boostFactor"));
    }

    @Test
    void testGetVariantConfigWithNullVariant() {
        Map<String, Object> result = experimentService.getVariantConfig(null, null);
        assertTrue(result.isEmpty());
    }
}
