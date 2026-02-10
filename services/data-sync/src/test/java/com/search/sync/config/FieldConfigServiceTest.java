package com.search.sync.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FieldConfigServiceTest {

    private FieldConfigService fieldConfigService;

    @BeforeEach
    void setUp() {
        fieldConfigService = new FieldConfigService();
        ReflectionTestUtils.setField(fieldConfigService, "remoteConfigEnabled", false);
        // Load default configs for testing
        fieldConfigService.loadFieldConfigs();
    }

    @Test
    void getVectorConfigs_forProductIndex_shouldReturnDefaultConfig() {
        // When
        List<FieldConfigService.FieldVectorConfig> configs =
            fieldConfigService.getVectorConfigs("product");

        // Then
        assertThat(configs).isNotEmpty();
        assertThat(configs).anyMatch(c ->
            "combined_vector".equals(c.getTargetField()));
    }

    @Test
    void getVectorConfigs_forUnknownIndex_shouldReturnDefaultConfig() {
        // When
        List<FieldConfigService.FieldVectorConfig> configs =
            fieldConfigService.getVectorConfigs("unknown-index");

        // Then - should return default config for unknown indices
        assertThat(configs).isNotEmpty();
        assertThat(configs).anyMatch(c ->
            "combined_vector".equals(c.getTargetField()));
    }

    @Test
    void needsVectorization_forProductIndex_shouldReturnTrue() {
        assertThat(fieldConfigService.needsVectorization("product")).isTrue();
    }

    @Test
    void needsVectorization_forUnknownIndex_shouldReturnTrue() {
        // Unknown indices should also return default config
        assertThat(fieldConfigService.needsVectorization("unknown-index")).isTrue();
    }

    @Test
    void FieldVectorConfig_shouldHoldCorrectValues() {
        // Given
        List<String> sourceFields = List.of("title", "description");
        String targetField = "combined_vector";

        // When
        FieldConfigService.FieldVectorConfig config =
            new FieldConfigService.FieldVectorConfig(sourceFields, targetField);

        // Then
        assertThat(config.getSourceFields()).isEqualTo(sourceFields);
        assertThat(config.getTargetField()).isEqualTo(targetField);
    }

    @Test
    void loadFieldConfigs_withRemoteDisabled_shouldLoadDefaults() {
        // Given
        FieldConfigService service = new FieldConfigService();
        ReflectionTestUtils.setField(service, "remoteConfigEnabled", false);

        // When
        service.loadFieldConfigs();

        // Then - should load default configs
        assertThat(service.needsVectorization("product")).isTrue();
    }
}
