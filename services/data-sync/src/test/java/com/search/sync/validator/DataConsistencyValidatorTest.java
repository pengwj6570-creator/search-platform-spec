package com.search.sync.validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for DataConsistencyValidator
 */
class DataConsistencyValidatorTest {

    private DataConsistencyValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DataConsistencyValidator();
    }

    @Test
    void testValidateRecordCountConsistent() {
        validator.setSourceRecordCount("products", 1000L);
        validator.setTargetRecordCount("products", 995L); // 0.5% difference

        DataConsistencyValidator.ValidationResult result = validator.validateRecordCount("products");

        assertEquals("products", result.getAppKey());
        assertEquals("consistent", result.getStatus());
        assertEquals(1000L, result.getSourceCount());
        assertEquals(995L, result.getTargetCount());
    }

    @Test
    void testValidateRecordCountInconsistent() {
        validator.setSourceRecordCount("products", 1000L);
        validator.setTargetRecordCount("products", 900L); // 10% difference

        DataConsistencyValidator.ValidationResult result = validator.validateRecordCount("products");

        assertEquals("inconsistent", result.getStatus());
        assertEquals(100L, result.getDifference());
        assertTrue(result.getDifferencePercent() > 0.05);
    }

    @Test
    void testValidateRecordCountNoSource() {
        DataConsistencyValidator.ValidationResult result = validator.validateRecordCount("products");

        assertEquals("skipped", result.getStatus());
        assertEquals("No source data available", result.getMessage());
    }

    @Test
    void testValidateRecordCountNoTarget() {
        validator.setSourceRecordCount("products", 1000L);
        // No target set

        DataConsistencyValidator.ValidationResult result = validator.validateRecordCount("products");

        assertEquals("inconsistent", result.getStatus());
        assertEquals(1000L, result.getSourceCount());
        assertEquals(0L, result.getTargetCount());
    }

    @Test
    void testValidateContent() {
        validator.setSourceRecordCount("products", 100L);

        DataConsistencyValidator.ContentValidationResult result = validator.validateContent("products", 10);

        assertEquals("products", result.getAppKey());
        assertEquals("content", result.getType());
        assertEquals("consistent", result.getStatus());
        assertEquals(10, result.getSampleSize());
        assertTrue(result.getMatchRate() >= 0.95);
    }

    @Test
    void testValidateAll() {
        validator.setSourceRecordCount("products", 1000L);
        validator.setTargetRecordCount("products", 995L);
        validator.setSourceRecordCount("articles", 500L);
        validator.setTargetRecordCount("articles", 500L);

        List<DataConsistencyValidator.ValidationResult> results = validator.validateAll();

        assertEquals(2, results.size());
    }

    @Test
    void testGetValidationHistory() {
        validator.setSourceRecordCount("products", 1000L);
        validator.setTargetRecordCount("products", 995L);

        // Run multiple validations
        validator.validateRecordCount("products");
        validator.validateRecordCount("products");
        validator.validateRecordCount("products");

        List<DataConsistencyValidator.ValidationResult> history = validator.getValidationHistory("products", 10);

        assertEquals(3, history.size());
    }

    @Test
    void testGetValidationHistoryWithLimit() {
        validator.setSourceRecordCount("products", 1000L);
        validator.setTargetRecordCount("products", 995L);

        // Run 5 validations
        for (int i = 0; i < 5; i++) {
            validator.validateRecordCount("products");
        }

        List<DataConsistencyValidator.ValidationResult> history = validator.getValidationHistory("products", 3);

        assertEquals(3, history.size()); // Should return only last 3
    }

    @Test
    void testGetInconsistentValidations() {
        validator.setSourceRecordCount("products", 1000L);
        validator.setTargetRecordCount("products", 800L); // 20% diff - inconsistent

        validator.validateRecordCount("products");

        List<DataConsistencyValidator.ValidationResult> inconsistent = validator.getInconsistentValidations();

        assertEquals(1, inconsistent.size());
        assertEquals("inconsistent", inconsistent.get(0).getStatus());
    }

    @Test
    void testCompensateMissingRecords() {
        validator.setSourceRecordCount("products", 1000L);
        validator.setTargetRecordCount("products", 800L); // 200 missing

        // First validation to record the state
        validator.validateRecordCount("products");

        int compensated = validator.compensateMissingRecords("products");

        assertEquals(200, compensated);
    }

    @Test
    void testCompensateAlreadyConsistent() {
        validator.setSourceRecordCount("products", 1000L);
        validator.setTargetRecordCount("products", 995L); // Consistent

        validator.validateRecordCount("products");

        int compensated = validator.compensateMissingRecords("products");

        assertEquals(0, compensated);
    }

    @Test
    void testCompensateNoHistory() {
        validator.setSourceRecordCount("products", 1000L);
        validator.setTargetRecordCount("products", 800L);

        // No validation run first

        int compensated = validator.compensateMissingRecords("products");

        assertEquals(0, compensated); // No history to determine what to compensate
    }

    @Test
    void testValidationResultFields() {
        validator.setSourceRecordCount("products", 1000L);
        validator.setTargetRecordCount("products", 900L);

        DataConsistencyValidator.ValidationResult result = validator.validateRecordCount("products");

        assertTrue(result.getTimestamp() > 0);
        assertEquals("record_count", result.getType());
        assertNotNull(result.getMessage());
    }

    @Test
    void testSetAndGetRecordCounts() {
        validator.setSourceRecordCount("products", 500L);
        validator.setTargetRecordCount("products", 500L);

        // Validate to check counts are used
        DataConsistencyValidator.ValidationResult result = validator.validateRecordCount("products");

        assertEquals(500L, result.getSourceCount());
        assertEquals(500L, result.getTargetCount());
    }

    @Test
    void testMultipleAppsHistoryIsolation() {
        validator.setSourceRecordCount("products", 1000L);
        validator.setTargetRecordCount("products", 1000L);
        validator.setSourceRecordCount("articles", 500L);
        validator.setTargetRecordCount("articles", 500L);

        validator.validateRecordCount("products");
        validator.validateRecordCount("articles");

        List<DataConsistencyValidator.ValidationResult> productHistory = validator.getValidationHistory("products", 10);
        List<DataConsistencyValidator.ValidationResult> articleHistory = validator.getValidationHistory("articles", 10);

        assertEquals(1, productHistory.size());
        assertEquals(1, articleHistory.size());
        assertEquals("products", productHistory.get(0).getAppKey());
        assertEquals("articles", articleHistory.get(0).getAppKey());
    }
}
