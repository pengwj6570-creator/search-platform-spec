package com.search.query.analytics;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for search analytics
 *
 * Provides endpoints for:
 * - Top queries
 * - Zero-result searches
 * - Search statistics
 * - Click tracking
 */
@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsController.class);

    private final SearchAnalytics searchAnalytics;

    public AnalyticsController(SearchAnalytics searchAnalytics) {
        this.searchAnalytics = searchAnalytics;
    }

    /**
     * Get top search queries
     *
     * GET /api/v1/analytics/top-queries?appKey=xxx&limit=10
     *
     * @param appKey optional application key filter
     * @param limit maximum number of results (default 10)
     * @return list of top queries
     */
    @GetMapping("/top-queries")
    public ResponseEntity<List<SearchAnalytics.QueryStat>> getTopQueries(
            @RequestParam(required = false) String appKey,
            @RequestParam(defaultValue = "10") int limit) {
        log.debug("Getting top queries: appKey={}, limit={}", appKey, limit);
        List<SearchAnalytics.QueryStat> topQueries = searchAnalytics.getTopQueries(appKey, limit);
        return ResponseEntity.ok(topQueries);
    }

    /**
     * Get zero-result searches
     *
     * GET /api/v1/analytics/zero-results?appKey=xxx&limit=10
     *
     * @param appKey optional application key filter
     * @param limit maximum number of results (default 10)
     * @return list of zero-result search events
     */
    @GetMapping("/zero-results")
    public ResponseEntity<List<SearchAnalytics.SearchEvent>> getZeroResultSearches(
            @RequestParam(required = false) String appKey,
            @RequestParam(defaultValue = "10") int limit) {
        log.debug("Getting zero-result searches: appKey={}, limit={}", appKey, limit);
        List<SearchAnalytics.SearchEvent> zeroResults =
                searchAnalytics.getZeroResultSearches(appKey, limit);
        return ResponseEntity.ok(zeroResults);
    }

    /**
     * Get search statistics
     *
     * GET /api/v1/analytics/stats?appKey=xxx
     *
     * @param appKey optional application key filter
     * @return search statistics summary
     */
    @GetMapping("/stats")
    public ResponseEntity<SearchAnalytics.SearchStats> getSearchStats(
            @RequestParam(required = false) String appKey) {
        log.debug("Getting search stats: appKey={}", appKey);
        SearchAnalytics.SearchStats stats = searchAnalytics.getSearchStats(appKey);
        return ResponseEntity.ok(stats);
    }

    /**
     * Record a click event
     *
     * POST /api/v1/analytics/click
     *
     * @param body click event data
     * @return 204 on success
     */
    @PostMapping("/click")
    public ResponseEntity<Void> recordClick(@RequestBody Map<String, String> body) {
        String appKey = body.get("appKey");
        String resultId = body.get("resultId");
        String query = body.get("query");

        if (appKey != null && resultId != null) {
            searchAnalytics.recordClick(appKey, resultId, query);
            log.debug("Recorded click: appKey={}, resultId={}", appKey, resultId);
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.badRequest().build();
    }
}
