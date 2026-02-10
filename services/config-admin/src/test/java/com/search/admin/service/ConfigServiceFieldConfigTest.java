package com.search.admin.service;

import com.search.config.model.FieldConfig;
import com.search.config.model.FieldType;
import com.search.config.model.SearchObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigServiceFieldConfigTest {

    private ConfigService configService;

    @BeforeEach
    void setUp() {
        configService = new ConfigService();
    }

    @Test
    void createObject_withVectorField_shouldSucceed() {
        // Given
        SearchObject object = new SearchObject();
        object.setObjectId("product");
        object.setSourceId("mysql-source");
        object.setPrimaryKey("id");

        // Add vector field configuration
        FieldConfig titleField = new FieldConfig("title", FieldType.TEXT);
        titleField.setVectorize(true);

        FieldConfig vectorField = new FieldConfig("title_vector", FieldType.DENSE_VECTOR);
        vectorField.setVectorDim(768);
        vectorField.setVectorSourceFields(List.of("title"));
        vectorField.setVectorTargetField("title_vector");

        object.setFields(List.of(titleField, vectorField));

        // When
        SearchObject created = configService.createObject(object);

        // Then
        assertThat(created).isNotNull();
        assertThat(created.getObjectId()).isEqualTo("product");
    }

    @Test
    void getObject_shouldReturnCreatedObject() {
        // Given
        SearchObject object = new SearchObject();
        object.setObjectId("test-obj");
        object.setSourceId("test-source");
        configService.createObject(object);

        // When
        SearchObject retrieved = configService.getObject("test-obj");

        // Then
        assertThat(retrieved).isNotNull();
        assertThat(retrieved.getObjectId()).isEqualTo("test-obj");
    }
}
