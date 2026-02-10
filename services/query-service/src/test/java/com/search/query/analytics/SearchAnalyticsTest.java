package com.search.query.analytics;

import com.search.query.model.SearchRequest;
import com.search.query.model.SearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SearchAnalytics
 */
class SearchAnalyticsTest {

    private SearchAnalytics searchAnalytics;

    @BeforeEach
    void setUp() {
        searchAnalytics = new SearchAnalytics();
    }

    @Test
    void testRecordAndGetTopQueries() {
        SearchRequest request = new SearchRequest();
        request.setQuery("laptop");
        request.setAppKey("products");
        request.setPage(1);
        request.setPageSize(20);

        SearchResponse response = new SearchResponse();
        response.setTotal(10);
        response.setPage(1);
        response.setPageSize(20);

        // Record multiple searches
        searchAnalytics.recordSearch("products", request, response, 50, false);
        searchAnalytics.recordSearch("products", request, response, 60, false);

        // Add different query
        request.setQuery("phone");
        searchAnalytics.recordSearch("products", request, response, 40, false);

        List<SearchAnalytics.QueryStat> topQueries = searchAnalytics.getTopQueries("products", 10);

        assertEquals(2, topQueries.size());
        assertEquals("laptop", topQueries.get(0).getQuery());
        assertEquals(2, topQueries.get(0).getCount());
        assertEquals("phone", topQueries.get(1).getQuery());
    }

    @Test
    void testGetTopQueriesFiltersByAppKey() {
        SearchRequest request = new SearchRequest();
        request.setQuery("laptop");
        request.setPage(1);
        request.setPageSize(20);

        SearchResponse response = new SearchResponse();
        response.setTotal(10);

        searchAnalytics.recordSearch("products", request, response, 50, false);

        // Different query for articles
        request.setQuery("phone");
        request.setAppKey("articles");
        searchAnalytics.recordSearch("articles", request, response, 50, false);

        List<SearchAnalytics.QueryStat> productQueries = searchAnalytics.getTopQueries("products", 10);
        List<SearchAnalytics.QueryStat> allQueries = searchAnalytics.getTopQueries(null, 10);

        assertEquals(1, productQueries.size());
        assertEquals("laptop", productQueries.get(0).getQuery());

        // Both queries should appear in all results
        assertEquals(2, allQueries.size());
    }

    @Test
    void testRecordAndGetZeroResultSearches() {
        SearchRequest request = new SearchRequest();
        request.setQuery("nonexistent");
        request.setAppKey("products");
        request.setPage(1);
        request.setPageSize(20);

        SearchResponse response = new SearchResponse();
        response.setTotal(0);
        response.setPage(1);
        response.setPageSize(20);

        searchAnalytics.recordSearch("products", request, response, 30, false);

        List<SearchAnalytics.SearchEvent> zeroResults =
                searchAnalytics.getZeroResultSearches("products", 10);

        assertEquals(1, zeroResults.size());
        assertEquals("nonexistent", zeroResults.get(0).getQuery());
        assertEquals(0, zeroResults.get(0).getResultCount());
    }

    @Test
    void testGetSearchStats() {
        SearchRequest request = new SearchRequest();
        request.setQuery("test");
        request.setAppKey("products");
        request.setPage(1);
        request.setPageSize(20);

        SearchResponse response = new SearchResponse();
        response.setTotal(10);
        response.setPage(1);
        response.setPageSize(20);

        searchAnalytics.recordSearch("products", request, response, 50, false);

        // Zero result search
        response.setTotal(0);
        request.setQuery("empty");
        searchAnalytics.recordSearch("products", request, response, 30, false);

        SearchAnalytics.SearchStats stats = searchAnalytics.getSearchStats("products");

        assertEquals(2, stats.getTotalSearches());
        assertEquals(1, stats.getZeroResultSearches());
        assertEquals(0.5, stats.getZeroResultRate(), 0.01);
        assertTrue(stats.getAvgDurationMs() > 0);
    }

    @Test
    void testGetSearchStatsForAllApps() {
        SearchRequest request = new SearchRequest();
        request.setQuery("test");
        request.setPage(1);
        request.setPageSize(20);

        SearchResponse response = new SearchResponse();
        response.setTotal(10);

        searchAnalytics.recordSearch("products", request, response, 50, false);
        searchAnalytics.recordSearch("articles", request, response, 40, false);

        SearchAnalytics.SearchStats stats = searchAnalytics.getSearchStats(null);

        assertEquals(2, stats.getTotalSearches());
        assertEquals(0, stats.getZeroResultSearches());
    }

    @Test
    void testRecordClick() {
        // Should not throw exception
        assertDoesNotThrow(() -> {
            searchAnalytics.recordClick("products", "item123", "laptop");
        });
    }

    @Test
    void testGetTopQueriesWithLimit() {
        SearchRequest request = new SearchRequest();
        request.setPage(1);
        request.setPageSize(20);

        SearchResponse response = new SearchResponse();
        response.setTotal(10);

        for (int i = 0; i < 5; i++) {
            request.setQuery("query" + i);
            searchAnalytics.recordSearch("products", request, response, 50, false);
        }

        List<SearchAnalytics.QueryStat> top2 = searchAnalytics.getTopQueries("products", 2);

        assertEquals(2, top2.size());
    }

    @Test
    void testSearchEventFields() {
        SearchRequest request = new SearchRequest();
        request.setQuery("test query");
        request.setAppKey("products");
        request.setPage(2);
        request.setPageSize(50);

        SearchResponse response = new SearchResponse();
        response.setTotal(100);
        response.setPage(2);
        response.setPageSize(50);

        searchAnalytics.recordSearch("products", request, response, 123, false);

        List<SearchAnalytics.SearchEvent> zeroResults =
                searchAnalytics.getZeroResultSearches("products", 10);

        // Since we have results, this should be empty
        assertTrue(zeroResults.isEmpty());

        // But we can check stats
        SearchAnalytics.SearchStats stats = searchAnalytics.getSearchStats("products");
        assertEquals(1, stats.getTotalSearches());
        assertEquals(123.0, stats.getAvgDurationMs(), 0.1);
    }
}
