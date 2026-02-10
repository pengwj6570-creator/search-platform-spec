package com.search.query.service;

import com.search.query.model.SearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Unit tests for SpellCheckService
 */
class SpellCheckServiceTest {

    @Mock
    private OpenSearchClient mockClient;

    private SpellCheckService spellCheckService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        spellCheckService = new SpellCheckService(mockClient);
        ReflectionTestUtils.setField(spellCheckService, "spellCheckEnabled", true);
    }

    @Test
    void testGetSuggestionsReturnsEmptyWhenDisabled() {
        ReflectionTestUtils.setField(spellCheckService, "spellCheckEnabled", false);

        List<SearchResponse.Suggestion> result = spellCheckService.getSuggestions("test", "laptp");

        assertTrue(result.isEmpty());
        verifyNoInteractions(mockClient);
    }

    @Test
    void testGetSuggestionsReturnsEmptyForNullQuery() {
        List<SearchResponse.Suggestion> result = spellCheckService.getSuggestions("test", null);

        assertTrue(result.isEmpty());
        verifyNoInteractions(mockClient);
    }

    @Test
    void testGetSuggestionsReturnsEmptyForEmptyQuery() {
        List<SearchResponse.Suggestion> result = spellCheckService.getSuggestions("test", "");

        assertTrue(result.isEmpty());
        verifyNoInteractions(mockClient);
    }

    @Test
    void testGetSuggestionsReturnsEmptyList() {
        // Simplified implementation returns empty list
        List<SearchResponse.Suggestion> result = spellCheckService.getSuggestions("test", "query");

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetDidYouMeanReturnsNullWhenResultsAreHigh() {
        // When results >= 5, no suggestion should be made
        String result = spellCheckService.getDidYouMean("test", "laptp", 10);

        assertNull(result);
        verifyNoInteractions(mockClient);
    }

    @Test
    void testGetDidYouMeanReturnsNullWhenNoSuggestions() {
        ReflectionTestUtils.setField(spellCheckService, "spellCheckEnabled", false);

        String result = spellCheckService.getDidYouMean("test", "laptp", 2);

        assertNull(result);
    }

    @Test
    void testGetDidYouMeanReturnsNullWhenScoreLow() {
        // Simplified implementation returns null
        String result = spellCheckService.getDidYouMean("test", "query", 0);

        assertNull(result);
    }

    @Test
    void testGetIndexNameWithAppKey() {
        String result = ReflectionTestUtils.invokeMethod(spellCheckService, "getIndexName", "ecommerce");

        assertEquals("search_ecommerce", result);
    }

    @Test
    void testGetIndexNameWithNullAppKey() {
        String result = ReflectionTestUtils.invokeMethod(spellCheckService, "getIndexName", (String) null);

        assertEquals("search_default", result);
    }

    @Test
    void testGetIndexNameWithEmptyAppKey() {
        String result = ReflectionTestUtils.invokeMethod(spellCheckService, "getIndexName", "");

        assertEquals("search_default", result);
    }

    @Test
    void testIsEnabled() {
        assertTrue(spellCheckService.isEnabled());
    }

    @Test
    void testIsDisabled() {
        ReflectionTestUtils.setField(spellCheckService, "spellCheckEnabled", false);

        assertFalse(spellCheckService.isEnabled());
    }

    @Test
    void testSetSpellCheckEnabled() {
        spellCheckService.setSpellCheckEnabled(false);
        assertFalse(spellCheckService.isEnabled());

        spellCheckService.setSpellCheckEnabled(true);
        assertTrue(spellCheckService.isEnabled());
    }

    @Test
    void testSetSuggesterName() {
        spellCheckService.setSuggesterName("custom_suggester");

        // Verify the suggester name is set (cannot directly access, but no exception should be thrown)
        assertDoesNotThrow(() -> spellCheckService.setSuggesterName("another_suggester"));
    }

    @Test
    void testGetSuggestionsReturnsEmptyWhenQueryIsBlank() {
        List<SearchResponse.Suggestion> result = spellCheckService.getSuggestions("test", "   ");

        // Empty query returns empty (after trim)
        assertTrue(result.isEmpty());
        verifyNoInteractions(mockClient);
    }

    @Test
    void testGetDidYouMeanWithEdgeCaseFiveResults() {
        // Exactly 5 results should not trigger suggestion
        String result = spellCheckService.getDidYouMean("test", "query", 5);

        assertNull(result);
        verifyNoInteractions(mockClient);
    }

    @Test
    void testGetDidYouMeanWithNullQuery() {
        String result = spellCheckService.getDidYouMean("test", null, 0);

        assertNull(result);
        verifyNoInteractions(mockClient);
    }

    @Test
    void testGetDidYouMeanWithEmptyQuery() {
        String result = spellCheckService.getDidYouMean("test", "", 0);

        assertNull(result);
        verifyNoInteractions(mockClient);
    }
}
