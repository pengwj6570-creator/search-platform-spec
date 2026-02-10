package com.search.query.personal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for managing user profiles for personalization
 *
 * Collects user interaction history to build preference vectors.
 * In production, this would use a database for persistence.
 */
@Service
public class UserProfileService {

    private static final Logger log = LoggerFactory.getLogger(UserProfileService.class);

    // In-memory user profile storage (in production, use database)
    private final Map<String, UserProfile> userProfiles = new ConcurrentHashMap<>();

    /**
     * Record user click interaction
     *
     * @param userId the user identifier
     * @param itemId the ID of the clicked item
     * @param appKey the application key
     */
    public void recordClick(String userId, String itemId, String appKey) {
        if (userId == null || userId.isEmpty()) {
            return;
        }

        UserProfile profile = userProfiles.computeIfAbsent(userId, k -> new UserProfile(userId));

        profile.getClickHistory().add(new ClickEvent(
            System.currentTimeMillis(),
            appKey,
            itemId
        ));

        // Keep only last 100 clicks per user
        if (profile.getClickHistory().size() > 100) {
            profile.getClickHistory().remove(0);
        }

        log.debug("Recorded click: user={}, item={}, appKey={}", userId, itemId, appKey);
    }

    /**
     * Get user profile
     *
     * @param userId the user identifier
     * @return the user profile or null if not found
     */
    public UserProfile getUserProfile(String userId) {
        if (userId == null || userId.isEmpty()) {
            return null;
        }
        return userProfiles.get(userId);
    }

    /**
     * Calculate personalization score for an item
     *
     * Higher score indicates stronger personalization match.
     * This is a simplified implementation - production would use
     * more sophisticated algorithms.
     *
     * @param userId the user identifier
     * @param itemId the item identifier
     * @param categories optional item categories
     * @return personalization score (0.0 to 1.0)
     */
    public double getPersonalizationScore(String userId, String itemId, List<String> categories) {
        UserProfile profile = userProfiles.get(userId);
        if (profile == null || profile.getClickHistory().isEmpty()) {
            return 0.0;
        }

        // Check if user has interacted with this item before
        boolean hasInteracted = profile.getClickHistory().stream()
                .anyMatch(click -> itemId.equals(click.getItemId()));

        if (hasInteracted) {
            return 1.0; // Maximum personalization for previously interacted items
        }

        // Simple scoring based on activity level
        // More active users get higher personalization scores
        double activityScore = Math.min(1.0, profile.getClickHistory().size() / 50.0);

        // If categories provided, check category preference (simplified)
        if (categories != null && !categories.isEmpty()) {
            // In real implementation, would match item categories
            // with user's category preferences
            return activityScore * 0.5;
        }

        return activityScore * 0.3;
    }

    /**
     * Get recently clicked items for a user
     *
     * @param userId the user identifier
     * @param limit maximum number of items to return
     * @return list of recently clicked item IDs
     */
    public List<String> getRecentClicks(String userId, int limit) {
        UserProfile profile = userProfiles.get(userId);
        if (profile == null || profile.getClickHistory().isEmpty()) {
            return List.of();
        }

        return profile.getClickHistory().stream()
                .sorted((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()))
                .limit(limit)
                .map(ClickEvent::getItemId)
                .toList();
    }

    /**
     * Clear user profile
     *
     * @param userId the user identifier
     */
    public void clearProfile(String userId) {
        userProfiles.remove(userId);
        log.debug("Cleared profile for user: {}", userId);
    }

    /**
     * User profile model
     */
    public static class UserProfile {
        private final String userId;
        private final List<ClickEvent> clickHistory = new ArrayList<>();
        private Map<String, Double> categoryPreferences = new HashMap<>();

        public UserProfile(String userId) {
            this.userId = userId;
        }

        public String getUserId() {
            return userId;
        }

        public List<ClickEvent> getClickHistory() {
            return clickHistory;
        }

        public Map<String, Double> getCategoryPreferences() {
            return categoryPreferences;
        }

        public void setCategoryPreferences(Map<String, Double> categoryPreferences) {
            this.categoryPreferences = categoryPreferences;
        }
    }

    /**
     * Click event record
     */
    public static class ClickEvent {
        private final long timestamp;
        private final String appKey;
        private final String itemId;

        public ClickEvent(long timestamp, String appKey, String itemId) {
            this.timestamp = timestamp;
            this.appKey = appKey;
            this.itemId = itemId;
        }

        public long getTimestamp() {
            return timestamp;
        }

        public String getAppKey() {
            return appKey;
        }

        public String getItemId() {
            return itemId;
        }
    }
}
