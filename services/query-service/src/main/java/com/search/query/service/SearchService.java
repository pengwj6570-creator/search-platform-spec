package com.search.query.service;

import com.search.query.abtest.ExperimentConfig;
import com.search.query.abtest.ExperimentService;
import com.search.query.analytics.SearchAnalytics;
import com.search.query.cache.SearchCacheService;
import com.search.query.model.SearchRequest;
import com.search.query.model.SearchResponse;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.query_dsl.Query;
import org.opensearch.client.opensearch.core.search.Hit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Search service for executing queries against OpenSearch
 *
 * Supports:
 * - Full-text search with fuzzy matching for spell tolerance
 * - Multi-field search with field boosting
 * - Result caching for improved performance
 * - Sorting and pagination
 * - Spell check suggestions
 */
@Service
public class SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchService.class);

    private final OpenSearchClient client;
    private final String indexPrefix;

    @Autowired(required = false)
    private SearchCacheService cacheService;

    @Autowired(required = false)
    private SpellCheckService spellCheckService;

    @Autowired(required = false)
    private ExperimentService experimentService;

    @Autowired(required = false)
    private SearchAnalytics analytics;

    public SearchService(OpenSearchClient client) {
        this.client = client;
        this.indexPrefix = "search";
    }

    /**
     * Execute a search query
     *
     * @param request the search request
     * @return search response with results
     */
    public SearchResponse search(SearchRequest request) {
        long startTime = System.currentTimeMillis();

        // Try cache first
        if (cacheService != null) {
            SearchResponse cached = cacheService.get(request);
            if (cached != null) {
                cached.setTook(System.currentTimeMillis() - startTime);
                log.debug("Cache hit for query: {}", request.getQuery());
                return cached;
            }
        }

        try {
            String indexName = getIndexName(request.getAppKey());

            // Check for A/B test experiment
            String variantName = null;
            Map<String, Object> variantConfig = Map.of();
            if (request.getExperimentId() != null && experimentService != null) {
                ExperimentConfig experiment = experimentService.getExperiment(request.getExperimentId());
                if (experiment != null) {
                    // Generate user ID from request (in real scenario, from authentication)
                    String userId = getUserIdFromRequest(request);
                    variantName = experimentService.assignVariant(userId, experiment);
                    if (variantName != null) {
                        variantConfig = experimentService.getVariantConfig(variantName, experiment);
                        log.debug("A/B test: experiment={}, variant={}, user={}",
                            request.getExperimentId(), variantName, userId);
                    }
                }
            }

            // Build the OpenSearch query
            org.opensearch.client.opensearch.core.SearchRequest.Builder searchBuilder =
                    new org.opensearch.client.opensearch.core.SearchRequest.Builder()
                    .index(indexName)
                    .from((request.getPage() - 1) * request.getPageSize())
                    .size(request.getPageSize());

            // Build query based on request with fuzziness for spell tolerance
            Query query = buildQuery(request);
            searchBuilder.query(query);

            // Add sorting if specified
            if (request.getSort() != null && request.getSort().getField() != null) {
                String order = request.getSort().getOrder();
                boolean desc = "desc".equalsIgnoreCase(order);
                searchBuilder.sort(s -> s
                        .field(f -> f
                                .field(request.getSort().getField())
                                .order(desc ? org.opensearch.client.opensearch._types.SortOrder.Desc :
                                              org.opensearch.client.opensearch._types.SortOrder.Asc)
                        )
                );
            }

            org.opensearch.client.opensearch.core.SearchResponse<Map> response = client.search(
                    searchBuilder.build(),
                    Map.class
            );

            // Build response
            SearchResponse result = new SearchResponse();
            result.setTotal(response.hits().total().value());
            result.setPage(request.getPage());
            result.setPageSize(request.getPageSize());
            result.setTook(System.currentTimeMillis() - startTime);
            result.setHits(response.hits().hits().stream()
                    .map(this::convertHit)
                    .collect(Collectors.toList()));

            log.info("Search completed: appKey={}, query={}, total={}, took={}ms",
                    request.getAppKey(), request.getQuery(), result.getTotal(), result.getTook());

            // Add spell check suggestions if available
            if (spellCheckService != null && spellCheckService.isEnabled()) {
                List<SearchResponse.Suggestion> suggestions = spellCheckService.getSuggestions(
                    request.getAppKey(), request.getQuery());

                if (!suggestions.isEmpty()) {
                    result.setSuggestions(suggestions);
                }

                // Set did you mean if results are low
                String didYouMean = spellCheckService.getDidYouMean(
                    request.getAppKey(), request.getQuery(), (int) result.getTotal());

                if (didYouMean != null) {
                    result.setDidYouMean(didYouMean);
                }
            }

            // Cache the result
            if (cacheService != null) {
                cacheService.put(request, result);
            }

            // Record analytics
            if (analytics != null) {
                analytics.recordSearch(request.getAppKey(), request, result, result.getTook(), false);
            }

            return result;

        } catch (Exception e) {
            log.error("Search failed: appKey={}, query={}", request.getAppKey(), request.getQuery(), e);

            // Record error in analytics
            if (analytics != null) {
                SearchResponse errorResult = new SearchResponse();
                errorResult.setTotal(0);
                analytics.recordSearch(request.getAppKey(), request, errorResult, 0, true);
            }

            throw new RuntimeException("Search failed", e);
        }
    }

    /**
     * Build the query DSL from search request
     *
     * Uses multi_match with fuzziness for spell-tolerant search
     */
    private Query buildQuery(SearchRequest request) {

        if (request.getQuery() == null || request.getQuery().isEmpty()) {
            return Query.of(q -> q.matchAll(m -> m));
        }

        // Use multi_match with fuzziness for spell-tolerant search
        // fuzziness="AUTO" allows for typos (1-2 character edits depending on word length)
        // prefixLength=2 requires first 2 characters to match exactly
        return Query.of(q -> q
                .multiMatch(m -> m
                        .fields("title^2", "description", "content")
                        .query(request.getQuery())
                        .fuzziness("AUTO")
                        .prefixLength(2)
                )
        );
    }

    /**
     * Convert OpenSearch hit to SearchResponse hit
     */
    private SearchResponse.Hit convertHit(Hit<Map> osHit) {
        SearchResponse.Hit hit = new SearchResponse.Hit();
        hit.setId(osHit.id());
        hit.setScore(osHit.score() != null ? osHit.score().floatValue() : 0.0f);
        hit.setSource(osHit.source() != null ? osHit.source() : new HashMap<>());
        return hit;
    }

    /**
     * Get index name for app key
     */
    private String getIndexName(String appKey) {
        if (appKey == null || appKey.isEmpty()) {
            return indexPrefix + "_default";
        }
        return indexPrefix + "_" + appKey.toLowerCase();
    }

    /**
     * Get user ID from request for A/B testing
     *
     * In production, this would come from authentication context.
     * For now, use userId from request or generate one from appKey.
     */
    private String getUserIdFromRequest(SearchRequest request) {
        if (request.getUserId() != null && !request.getUserId().isEmpty()) {
            return request.getUserId();
        }
        // Fallback to a generated ID based on appKey
        // In production, this should come from authentication
        return "user_" + (request.getAppKey() != null ? request.getAppKey() : "default");
    }
}
