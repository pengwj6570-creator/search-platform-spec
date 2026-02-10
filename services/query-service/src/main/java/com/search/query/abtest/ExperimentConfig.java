package com.search.query.abtest;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

/**
 * Configuration for an A/B test experiment
 *
 * Experiments allow testing different search configurations
 * by splitting traffic between variants.
 */
public class ExperimentConfig {

    @JsonProperty("id")
    private String id;

    @JsonProperty("name")
    private String name;

    @JsonProperty("description")
    private String description;

    @JsonProperty("enabled")
    private boolean enabled;

    @JsonProperty("trafficPercentage")
    private int trafficPercentage; // 0-100

    @JsonProperty("variants")
    private Map<String, VariantConfig> variants;

    @JsonProperty("startDate")
    private Long startDate;

    @JsonProperty("endDate")
    private Long endDate;

    /**
     * Variant configuration
     *
     * Each variant represents a different configuration to test.
     */
    public static class VariantConfig {

        @JsonProperty("name")
        private String name;

        @JsonProperty("weight")
        private double weight = 1.0;

        @JsonProperty("config")
        private Map<String, Object> config;

        // Getters and Setters
        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public double getWeight() {
            return weight;
        }

        public void setWeight(double weight) {
            this.weight = weight;
        }

        public Map<String, Object> getConfig() {
            return config;
        }

        public void setConfig(Map<String, Object> config) {
            this.config = config;
        }
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getTrafficPercentage() {
        return trafficPercentage;
    }

    public void setTrafficPercentage(int trafficPercentage) {
        this.trafficPercentage = trafficPercentage;
    }

    public Map<String, VariantConfig> getVariants() {
        return variants;
    }

    public void setVariants(Map<String, VariantConfig> variants) {
        this.variants = variants;
    }

    public Long getStartDate() {
        return startDate;
    }

    public void setStartDate(Long startDate) {
        this.startDate = startDate;
    }

    public Long getEndDate() {
        return endDate;
    }

    public void setEndDate(Long endDate) {
        this.endDate = endDate;
    }
}
