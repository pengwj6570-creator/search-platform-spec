package com.search.query.abtest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for managing A/B test experiments
 *
 * Provides:
 * - Experiment lifecycle management (create, update, delete)
 * - User-to-variant assignment based on consistent hashing
 * - Traffic allocation control
 */
@Service
public class ExperimentService {

    private static final Logger log = LoggerFactory.getLogger(ExperimentService.class);

    // In-memory experiment storage (can be replaced with database)
    private final Map<String, ExperimentConfig> experiments = new ConcurrentHashMap<>();

    /**
     * Get all active experiments
     *
     * Active experiments are enabled and within their time window.
     */
    public List<ExperimentConfig> getActiveExperiments() {
        long now = System.currentTimeMillis();
        return experiments.values().stream()
                .filter(exp -> exp.isEnabled())
                .filter(exp -> exp.getStartDate() == null || exp.getStartDate() <= now)
                .filter(exp -> exp.getEndDate() == null || exp.getEndDate() >= now)
                .toList();
    }

    /**
     * Get experiment by ID
     */
    public ExperimentConfig getExperiment(String id) {
        return experiments.get(id);
    }

    /**
     * Create or update experiment
     */
    public ExperimentConfig saveExperiment(ExperimentConfig config) {
        if (config.getId() == null) {
            config.setId(UUID.randomUUID().toString());
        }
        experiments.put(config.getId(), config);
        log.info("Saved experiment: id={}, name={}", config.getId(), config.getName());
        return config;
    }

    /**
     * Delete experiment
     */
    public void deleteExperiment(String id) {
        experiments.remove(id);
        log.info("Deleted experiment: {}", id);
    }

    /**
     * Assign user to variant based on experiment configuration
     *
     * Uses consistent hashing based on user ID to ensure
     * the same user always gets the same variant.
     *
     * @param userId the user identifier
     * @param experiment the experiment
     * @return variant name, or null if user not in experiment traffic
     */
    public String assignVariant(String userId, ExperimentConfig experiment) {
        if (!experiment.isEnabled()) {
            return null;
        }

        // Check if user falls within traffic percentage
        int userHash = Math.abs(userId.hashCode());
        boolean inTraffic = (userHash % 100) < experiment.getTrafficPercentage();

        if (!inTraffic) {
            log.debug("User {} not in experiment {} traffic ({}%)",
                userId, experiment.getId(), experiment.getTrafficPercentage());
            return null;
        }

        // Assign to variant based on weight
        List<String> variantNames = new ArrayList<>(experiment.getVariants().keySet());
        if (variantNames.isEmpty()) {
            return null;
        }

        double totalWeight = experiment.getVariants().values().stream()
                .mapToDouble(ExperimentConfig.VariantConfig::getWeight)
                .sum();

        double hashValue = (userHash % 1000) / 1000.0; // Normalize to 0-1
        double cumulativeWeight = 0;

        for (String variantName : variantNames) {
            ExperimentConfig.VariantConfig variant = experiment.getVariants().get(variantName);
            double variantWeight = variant.getWeight() / totalWeight;
            cumulativeWeight += variantWeight;

            if (hashValue <= cumulativeWeight) {
                log.debug("User {} assigned to variant {} in experiment {}",
                    userId, variantName, experiment.getId());
                return variantName;
            }
        }

        // Fallback to first variant
        return variantNames.get(0);
    }

    /**
     * Get variant config for search request
     *
     * Returns the configuration associated with a variant,
     * which can be used to customize search behavior.
     */
    public Map<String, Object> getVariantConfig(String variantName, ExperimentConfig experiment) {
        if (variantName == null || experiment == null) {
            return Map.of();
        }

        ExperimentConfig.VariantConfig variant = experiment.getVariants().get(variantName);
        return variant != null ? variant.getConfig() : Map.of();
    }
}
