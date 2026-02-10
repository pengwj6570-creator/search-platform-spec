package com.search.query.analytics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Metrics for search analytics
 *
 * Tracks search events for analytics dashboard.
 * Uses Prometheus for metrics exposition.
 */
@Component
public class AnalyticsMetrics {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsMetrics.class);

    // Counters
    private final Counter searchRequestsTotal;
    private final Counter zeroResultSearches;
    private final Counter searchErrors;
    private final Counter searchClicks;

    // Timers
    private final Timer searchTimer;

    // Gauges
    private final AtomicLong uniqueQueries = new AtomicLong(0);

    public AnalyticsMetrics(MeterRegistry meterRegistry) {
        // Initialize counters
        this.searchRequestsTotal = Counter.builder("search_requests_total")
                .description("Total number of search requests")
                .tag("type", "analytics")
                .register(meterRegistry);

        this.zeroResultSearches = Counter.builder("search_zero_results_total")
                .description("Number of searches returning zero results")
                .tag("type", "analytics")
                .register(meterRegistry);

        this.searchErrors = Counter.builder("search_errors_total")
                .description("Total number of search errors")
                .tag("type", "analytics")
                .register(meterRegistry);

        this.searchClicks = Counter.builder("search_clicks_total")
                .description("Total number of search result clicks")
                .tag("type", "analytics")
                .register(meterRegistry);

        // Initialize timer
        this.searchTimer = Timer.builder("search_duration_seconds")
                .description("Time taken to execute searches")
                .tag("type", "analytics")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry);

        log.info("Search analytics metrics initialized");
    }

    /**
     * Record a search request
     *
     * @param appKey the application key
     * @param query the search query
     * @param resultCount number of results returned
     * @param isError whether the search resulted in an error
     */
    public void recordSearch(String appKey, String query, int resultCount, boolean isError) {
        searchRequestsTotal.increment();

        if (resultCount == 0 && !isError) {
            zeroResultSearches.increment();
        }

        if (isError) {
            searchErrors.increment();
        }
    }

    /**
     * Record search duration
     *
     * @param durationMs duration in milliseconds
     * @param appKey the application key
     */
    public void recordSearchDuration(long durationMs, String appKey) {
        searchTimer.record(java.util.concurrent.TimeUnit.MILLISECONDS.toNanos(durationMs),
                java.util.concurrent.TimeUnit.NANOSECONDS);
    }

    /**
     * Record unique query
     */
    public void recordUniqueQuery() {
        uniqueQueries.incrementAndGet();
    }

    /**
     * Get current unique query count
     */
    public long getUniqueQueries() {
        return uniqueQueries.get();
    }

    /**
     * Record click event (for conversion tracking)
     *
     * @param appKey the application key
     * @param resultId the ID of the clicked result
     */
    public void recordClick(String appKey, String resultId) {
        searchClicks.increment();
    }
}
