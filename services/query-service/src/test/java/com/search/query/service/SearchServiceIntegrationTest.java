package com.search.query.service;

import com.search.query.cache.SearchCacheService;
import com.search.query.model.SearchRequest;
import com.search.query.model.SearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for SearchService with spell check and cache
 *
 * Note: These tests verify service initialization and configuration.
 * Tests requiring OpenSearch connection are disabled.
 */
@SpringBootTest(classes = com.search.query.QueryServiceApplication.class)
@TestPropertySource(properties = {
    "search.cache.enabled=true",
    "search.spellcheck.enabled=true",
    "opensearch.host=http://localhost:9200"
})
class SearchServiceIntegrationTest {

    @Autowired(required = false)
    private SearchService searchService;

    @Autowired(required = false)
    private SearchCacheService cacheService;

    @Autowired(required = false)
    private SpellCheckService spellCheckService;

    @BeforeEach
    void setUp() {
        // Clear cache before each test
        if (cacheService != null) {
            cacheService.clear();
        }
    }

    @Test
    void testSearchServiceIsAvailable() {
        // Verify Spring context loads successfully
        assertNotNull(searchService);
    }

    @Test
    void testSpellCheckServiceIsAvailable() {
        assertNotNull(spellCheckService);
        assertTrue(spellCheckService.isEnabled());
    }

    @Test
    void testCacheServiceIsAvailable() {
        assertNotNull(cacheService);
    }

    @Test
    void testGetSuggestionsWithoutOpenSearch() {
        // This should not throw even without OpenSearch running
        assertDoesNotThrow(() -> {
            var suggestions = spellCheckService.getSuggestions("test", "laptp");
            assertNotNull(suggestions);
        });
    }

    @Test
    void testGetDidYouMeanWithLowResults() {
        // When results are low, didYouMean might be suggested
        String didYouMean = spellCheckService.getDidYouMean("test", "testquery", 0);

        // Without real OpenSearch data, should return null
        assertNull(didYouMean);
    }

    @Test
    void testGetDidYouMeanWithHighResults() {
        // When results are high (>= 5), should not suggest
        String didYouMean = spellCheckService.getDidYouMean("test", "testquery", 10);

        assertNull(didYouMean);
    }

    @Test
    void testCacheStats() {
        if (cacheService != null) {
            var stats = cacheService.getStats();

            assertNotNull(stats);
            assertTrue((Boolean) stats.get("enabled"));
            // hitCount may be > 0 due to previous tests
            assertTrue((Long) stats.get("hitCount") >= 0);
        }
    }

    @Test
    void testCachePutAndGetFlow() {
        if (cacheService == null) {
            return;
        }

        SearchRequest request = new SearchRequest();
        request.setAppKey("test");
        request.setQuery("cache test");
        request.setPage(1);
        request.setPageSize(10);

        SearchResponse response = new SearchResponse();
        response.setTotal(5);
        response.setPage(1);
        response.setPageSize(10);

        // Put and get
        cacheService.put(request, response);
        SearchResponse cached = cacheService.get(request);

        assertNotNull(cached);
        assertEquals(5, cached.getTotal());
    }

    @Test
    void testSpellCheckDisabledBehavior() {
        if (spellCheckService == null) {
            return;
        }

        // Disable and check
        spellCheckService.setSpellCheckEnabled(false);
        assertFalse(spellCheckService.isEnabled());

        // Re-enable
        spellCheckService.setSpellCheckEnabled(true);
        assertTrue(spellCheckService.isEnabled());
    }

    @Test
    void testCacheClear() {
        if (cacheService == null) {
            return;
        }

        // Add something to cache
        SearchRequest request = new SearchRequest();
        request.setAppKey("test");
        request.setQuery("clear test");
        request.setPage(1);
        request.setPageSize(10);

        SearchResponse response = new SearchResponse();
        response.setTotal(1);
        response.setPage(1);
        response.setPageSize(10);

        cacheService.put(request, response);
        assertNotNull(cacheService.get(request));

        // Clear and verify
        cacheService.clear();
        assertNull(cacheService.get(request));
    }
}
