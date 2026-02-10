package com.search.query.analytics;

import com.search.query.model.SearchRequest;
import com.search.query.model.SearchResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Service for collecting and aggregating search analytics
 *
 * Provides:
 * - Search event logging
 * - Query statistics (top queries, zero-result queries)
 * - Search performance metrics
 */
@Service
public class SearchAnalytics {

    private static final Logger log = LoggerFactory.getLogger(SearchAnalytics.class);

    @Autowired(required = false)
    private AnalyticsMetrics metrics;

    // In-memory storage of search logs (in production, use Kafka/ClickHouse)
    private final List<SearchEvent> recentSearches = new ArrayList<>();

    /**
     * Record a search event
     *
     * @param appKey the application key
     * @param request the search request
     * @param response the search response
     * @param durationMs search duration in milliseconds
     * @param isError whether the search resulted in an error
     */
    public void recordSearch(String appKey, SearchRequest request, SearchResponse response,
                             long durationMs, boolean isError) {
        SearchEvent event = new SearchEvent();
        event.setTimestamp(System.currentTimeMillis());
        event.setAppKey(appKey);
        event.setQuery(request.getQuery());
        event.setResultCount((int) response.getTotal());
        event.setTook(durationMs);
        event.setPage(request.getPage());
        event.setPageSize(request.getPageSize());

        synchronized (recentSearches) {
            recentSearches.add(event);

            // Keep only last 1000 events in memory
            if (recentSearches.size() > 1000) {
                recentSearches.remove(0);
            }
        }

        // Update metrics
        if (metrics != null) {
            metrics.recordSearch(appKey, request.getQuery(), (int) response.getTotal(), isError);
            metrics.recordSearchDuration(durationMs, appKey);
            metrics.recordUniqueQuery();
        }

        log.debug("Recorded search event: appKey={}, query={}, results={}ms, took={}ms",
            appKey, request.getQuery(), response.getTotal(), durationMs);
    }

    /**
     * Get top search queries
     *
     * @param appKey the application key (null for all apps)
     * @param limit maximum number of queries to return
     * @return list of top queries with counts
     */
    public List<QueryStat> getTopQueries(String appKey, int limit) {
        Map<String, Integer> queryCounts = new HashMap<>();

        synchronized (recentSearches) {
            for (SearchEvent event : recentSearches) {
                if (appKey == null || appKey.equals(event.getAppKey())) {
                    queryCounts.merge(event.getQuery(), 1, Integer::sum);
                }
            }
        }

        return queryCounts.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(limit)
                .map(e -> new QueryStat(e.getKey(), e.getValue()))
                .toList();
    }

    /**
     * Get zero result searches
     *
     * @param appKey the application key (null for all apps)
     * @param limit maximum number of events to return
     * @return list of zero-result search events
     */
    public List<SearchEvent> getZeroResultSearches(String appKey, int limit) {
        synchronized (recentSearches) {
            return recentSearches.stream()
                    .filter(e -> appKey == null || appKey.equals(e.getAppKey()))
                    .filter(e -> e.getResultCount() == 0)
                    .sorted((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()))
                    .limit(limit)
                    .toList();
        }
    }

    /**
     * Get search statistics
     *
     * @param appKey the application key (null for all apps)
     * @return search statistics summary
     */
    public SearchStats getSearchStats(String appKey) {
        synchronized (recentSearches) {
            long total = recentSearches.stream()
                    .filter(e -> appKey == null || appKey.equals(e.getAppKey()))
                    .count();

            long zeroResults = recentSearches.stream()
                    .filter(e -> appKey == null || appKey.equals(e.getAppKey()))
                    .filter(e -> e.getResultCount() == 0)
                    .count();

            long sumDuration = recentSearches.stream()
                    .filter(e -> appKey == null || appKey.equals(e.getAppKey()))
                    .mapToLong(SearchEvent::getTook)
                    .sum();

            return new SearchStats(total, zeroResults,
                    total > 0 ? (double) zeroResults / total : 0,
                    total > 0 ? (double) sumDuration / total : 0);
        }
    }

    /**
     * Record a click event
     *
     * @param appKey the application key
     * @param resultId the ID of the clicked result
     * @param query the search query that led to the click
     */
    public void recordClick(String appKey, String resultId, String query) {
        if (metrics != null) {
            metrics.recordClick(appKey, resultId);
        }
        log.debug("Recorded click: appKey={}, resultId={}, query={}", appKey, resultId, query);
    }

    /**
     * Search event record
     */
    public static class SearchEvent {
        private long timestamp;
        private String appKey;
        private String query;
        private int resultCount;
        private long took;
        private int page;
        private int pageSize;

        // Getters and Setters
        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

        public String getAppKey() { return appKey; }
        public void setAppKey(String appKey) { this.appKey = appKey; }

        public String getQuery() { return query; }
        public void setQuery(String query) { this.query = query; }

        public int getResultCount() { return resultCount; }
        public void setResultCount(int resultCount) { this.resultCount = resultCount; }

        public long getTook() { return took; }
        public void setTook(long took) { this.took = took; }

        public int getPage() { return page; }
        public void setPage(int page) { this.page = page; }

        public int getPageSize() { return pageSize; }
        public void setPageSize(int pageSize) { this.pageSize = pageSize; }
    }

    /**
     * Query statistics
     */
    public static class QueryStat {
        private final String query;
        private final int count;

        public QueryStat(String query, int count) {
            this.query = query;
            this.count = count;
        }

        public String getQuery() { return query; }
        public int getCount() { return count; }
    }

    /**
     * Search statistics summary
     */
    public static class SearchStats {
        private final long totalSearches;
        private final long zeroResultSearches;
        private final double zeroResultRate;
        private final double avgDurationMs;

        public SearchStats(long totalSearches, long zeroResultSearches,
                          double zeroResultRate, double avgDurationMs) {
            this.totalSearches = totalSearches;
            this.zeroResultSearches = zeroResultSearches;
            this.zeroResultRate = zeroResultRate;
            this.avgDurationMs = avgDurationMs;
        }

        public long getTotalSearches() { return totalSearches; }
        public long getZeroResultSearches() { return zeroResultSearches; }
        public double getZeroResultRate() { return zeroResultRate; }
        public double getAvgDurationMs() { return avgDurationMs; }
    }
}
