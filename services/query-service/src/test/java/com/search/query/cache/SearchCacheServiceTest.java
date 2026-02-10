package com.search.query.cache;

import com.search.query.model.SearchRequest;
import com.search.query.model.SearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SearchCacheService
 */
class SearchCacheServiceTest {

    private SearchCacheService cacheService;

    @BeforeEach
    void setUp() {
        cacheService = new SearchCacheService();
        ReflectionTestUtils.setField(cacheService, "cacheEnabled", true);
        ReflectionTestUtils.setField(cacheService, "cacheTtlMinutes", 5);
        ReflectionTestUtils.setField(cacheService, "maxCacheSize", 100);
    }

    private SearchRequest createSearchRequest(String query, int page, int size) {
        SearchRequest request = new SearchRequest();
        request.setAppKey("test");
        request.setQuery(query);
        request.setPage(page);
        request.setPageSize(size);
        return request;
    }

    private SearchResponse createSearchResponse(int total) {
        SearchResponse response = new SearchResponse();
        response.setTotal(total);
        response.setPage(1);
        response.setPageSize(10);
        response.setTook(50L);

        if (total > 0) {
            SearchResponse.Hit hit = new SearchResponse.Hit();
            hit.setId("doc1");
            hit.setScore(1.0f);
            hit.setSource(new HashMap<>());
            response.setHits(List.of(hit));
        }

        return response;
    }

    @Test
    void testGetReturnsNullWhenCacheDisabled() {
        ReflectionTestUtils.setField(cacheService, "cacheEnabled", false);

        SearchRequest request = createSearchRequest("test", 1, 10);
        SearchResponse result = cacheService.get(request);

        assertNull(result);
    }

    @Test
    void testGetReturnsNullForCacheMiss() {
        SearchRequest request = createSearchRequest("test", 1, 10);
        SearchResponse result = cacheService.get(request);

        assertNull(result);
    }

    @Test
    void testPutAndGetReturnsCachedResult() {
        SearchRequest request = createSearchRequest("laptop", 1, 10);
        SearchResponse response = createSearchResponse(5);

        cacheService.put(request, response);
        SearchResponse cached = cacheService.get(request);

        assertNotNull(cached);
        assertEquals(5, cached.getTotal());
        assertEquals(1, cached.getHits().size());
    }

    @Test
    void testPutDoesNotCacheEmptyResults() {
        SearchRequest request = createSearchRequest("empty", 1, 10);
        SearchResponse response = createSearchResponse(0);

        cacheService.put(request, response);
        SearchResponse cached = cacheService.get(request);

        assertNull(cached);
    }

    @Test
    void testPutDoesNotCacheLargeResults() {
        SearchRequest request = createSearchRequest("large", 1, 10);
        SearchResponse response = createSearchResponse(150); // > 100

        cacheService.put(request, response);
        SearchResponse cached = cacheService.get(request);

        assertNull(cached);
    }

    @Test
    void testDifferentRequestsReturnDifferentCaches() {
        SearchRequest request1 = createSearchRequest("laptop", 1, 10);
        SearchRequest request2 = createSearchRequest("phone", 1, 10);

        SearchResponse response1 = createSearchResponse(5);
        SearchResponse response2 = createSearchResponse(3);

        cacheService.put(request1, response1);
        cacheService.put(request2, response2);

        assertEquals(5, cacheService.get(request1).getTotal());
        assertEquals(3, cacheService.get(request2).getTotal());
    }

    @Test
    void testDifferentPagesReturnDifferentCaches() {
        SearchRequest request1 = createSearchRequest("laptop", 1, 10);
        SearchRequest request2 = createSearchRequest("laptop", 2, 10);

        SearchResponse response1 = createSearchResponse(5);
        SearchResponse response2 = createSearchResponse(3);

        cacheService.put(request1, response1);
        cacheService.put(request2, response2);

        assertEquals(5, cacheService.get(request1).getTotal());
        assertEquals(3, cacheService.get(request2).getTotal());
    }

    @Test
    void testDifferentPageSizesReturnDifferentCaches() {
        SearchRequest request1 = createSearchRequest("laptop", 1, 10);
        SearchRequest request2 = createSearchRequest("laptop", 1, 20);

        SearchResponse response = createSearchResponse(5);

        cacheService.put(request1, response);
        assertNull(cacheService.get(request2)); // Different page size, miss
    }

    @Test
    void testInvalidateRemovesAppKeyEntries() {
        SearchRequest request1 = createSearchRequest("laptop", 1, 10);
        request1.setAppKey("electronics");
        SearchRequest request2 = createSearchRequest("phone", 1, 10);
        request2.setAppKey("books");

        SearchResponse response = createSearchResponse(5);

        cacheService.put(request1, response);
        cacheService.put(request2, response);

        assertNotNull(cacheService.get(request1));
        assertNotNull(cacheService.get(request2));

        cacheService.invalidate("electronics");

        assertNull(cacheService.get(request1));
        assertNotNull(cacheService.get(request2)); // Other app key still cached
    }

    @Test
    void testClearRemovesAllEntries() {
        SearchRequest request = createSearchRequest("test", 1, 10);
        SearchResponse response = createSearchResponse(5);

        cacheService.put(request, response);
        assertNotNull(cacheService.get(request));

        cacheService.clear();
        assertNull(cacheService.get(request));
    }

    @Test
    void testGetStats() {
        SearchRequest request = createSearchRequest("test", 1, 10);
        SearchResponse response = createSearchResponse(5);

        // Before any cache operations
        Map<String, Object> stats = cacheService.getStats();
        assertTrue((Boolean) stats.get("enabled"));
        assertEquals(0L, stats.get("hitCount"));
        assertEquals(0L, stats.get("missCount"));

        // After put and get (hit)
        cacheService.put(request, response);
        cacheService.get(request);

        stats = cacheService.getStats();
        assertEquals(1L, stats.get("hitCount"));
        assertEquals(0L, stats.get("missCount"));

        // Cache miss
        SearchRequest missRequest = createSearchRequest("miss", 1, 10);
        cacheService.get(missRequest);

        stats = cacheService.getStats();
        assertEquals(1L, stats.get("hitCount"));
        assertEquals(1L, stats.get("missCount"));
    }

    @Test
    void testPutDoesNotCacheWhenDisabled() {
        ReflectionTestUtils.setField(cacheService, "cacheEnabled", false);

        SearchRequest request = createSearchRequest("test", 1, 10);
        SearchResponse response = createSearchResponse(5);

        cacheService.put(request, response);

        // Re-enable and check if anything was cached
        ReflectionTestUtils.setField(cacheService, "cacheEnabled", true);
        assertNull(cacheService.get(request));
    }

    @Test
    void testCacheKeyWithSort() {
        SearchRequest request1 = createSearchRequest("test", 1, 10);
        SearchRequest request2 = createSearchRequest("test", 1, 10);

        SearchRequest.Sort sort1 = new SearchRequest.Sort();
        sort1.setField("price");
        sort1.setOrder("asc");
        request1.setSort(sort1);

        SearchRequest.Sort sort2 = new SearchRequest.Sort();
        sort2.setField("price");
        sort2.setOrder("desc");
        request2.setSort(sort2);

        SearchResponse response = createSearchResponse(5);

        cacheService.put(request1, response);

        // Different sort order should be cache miss
        assertNull(cacheService.get(request2));
    }

    @Test
    void testCacheKeyWithFilters() {
        SearchRequest request1 = createSearchRequest("test", 1, 10);
        SearchRequest request2 = createSearchRequest("test", 1, 10);

        Map<String, Object> filters1 = new HashMap<>();
        filters1.put("category", "electronics");
        request1.setFilters(filters1);

        Map<String, Object> filters2 = new HashMap<>();
        filters2.put("category", "books");
        request2.setFilters(filters2);

        SearchResponse response = createSearchResponse(5);

        cacheService.put(request1, response);

        // Different filters should be cache miss
        assertNull(cacheService.get(request2));
    }

    @Test
    void testCacheKeyWithNullAppKey() {
        SearchRequest request = createSearchRequest("test", 1, 10);
        request.setAppKey(null);

        SearchResponse response = createSearchResponse(5);

        cacheService.put(request, response);
        SearchResponse cached = cacheService.get(request);

        assertNotNull(cached);
        assertEquals(5, cached.getTotal());
    }

    @Test
    void testCacheKeyWithNullQuery() {
        SearchRequest request = new SearchRequest();
        request.setAppKey("test");
        request.setQuery(null);
        request.setPage(1);
        request.setPageSize(10);

        SearchResponse response = createSearchResponse(5);

        cacheService.put(request, response);
        SearchResponse cached = cacheService.get(request);

        assertNotNull(cached);
        assertEquals(5, cached.getTotal());
    }

    @Test
    void testCacheWithExactlyBoundaryResults() {
        // Test boundary condition: exactly 100 results
        SearchRequest request = createSearchRequest("boundary", 1, 10);
        SearchResponse response = createSearchResponse(100);

        cacheService.put(request, response);
        SearchResponse cached = cacheService.get(request);

        // 100 is allowed (not > 100)
        assertNotNull(cached);
        assertEquals(100, cached.getTotal());
    }

    @Test
    void testCacheWithJustAboveBoundaryResults() {
        // Test boundary condition: 101 results
        SearchRequest request = createSearchRequest("boundary", 1, 10);
        SearchResponse response = createSearchResponse(101);

        cacheService.put(request, response);
        SearchResponse cached = cacheService.get(request);

        // 101 is > 100, should not be cached
        assertNull(cached);
    }

    @Test
    void testInvalidateWithNonExistentAppKey() {
        // Should not throw exception for non-existent app key
        assertDoesNotThrow(() -> cacheService.invalidate("nonexistent"));
    }

    @Test
    void testGetWithNullRequest() {
        // SearchCacheService does not handle null request, will throw NPE
        assertThrows(NullPointerException.class, () -> cacheService.get(null));
    }

    @Test
    void testPutWithNullRequest() {
        // SearchCacheService does not handle null request, will throw NPE
        SearchResponse response = createSearchResponse(5);
        assertThrows(NullPointerException.class, () -> cacheService.put(null, response));
    }
}
