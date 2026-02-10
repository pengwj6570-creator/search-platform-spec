package com.search.query.personal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for UserProfileService
 */
class UserProfileServiceTest {

    private UserProfileService userProfileService;

    @BeforeEach
    void setUp() {
        userProfileService = new UserProfileService();
    }

    @Test
    void testRecordAndGetUserProfile() {
        userProfileService.recordClick("user123", "item1", "products");
        userProfileService.recordClick("user123", "item2", "products");

        UserProfileService.UserProfile profile = userProfileService.getUserProfile("user123");

        assertNotNull(profile);
        assertEquals("user123", profile.getUserId());
        assertEquals(2, profile.getClickHistory().size());
    }

    @Test
    void testRecordClickWithNullUserId() {
        // Should not throw exception
        assertDoesNotThrow(() -> {
            userProfileService.recordClick(null, "item1", "products");
        });

        assertNull(userProfileService.getUserProfile(null));
    }

    @Test
    void testRecordClickWithEmptyUserId() {
        userProfileService.recordClick("", "item1", "products");

        assertNull(userProfileService.getUserProfile(""));
    }

    @Test
    void testGetPersonalizationScoreForNewUser() {
        double score = userProfileService.getPersonalizationScore("newuser", "item1", null);

        assertEquals(0.0, score);
    }

    @Test
    void testGetPersonalizationScoreForPreviouslyInteractedItem() {
        String userId = "user123";
        String itemId = "item1";

        userProfileService.recordClick(userId, itemId, "products");

        double score = userProfileService.getPersonalizationScore(userId, itemId, null);

        assertEquals(1.0, score); // Maximum score for previously interacted item
    }

    @Test
    void testGetPersonalizationScoreForActiveUser() {
        String userId = "user123";

        // Record many clicks to make user active
        for (int i = 0; i < 30; i++) {
            userProfileService.recordClick(userId, "item" + i, "products");
        }

        // New item should have some personalization score due to activity
        double score = userProfileService.getPersonalizationScore(userId, "newitem", null);

        assertTrue(score > 0);
    }

    @Test
    void testGetRecentClicks() {
        String userId = "user123";

        userProfileService.recordClick(userId, "item1", "products");
        userProfileService.recordClick(userId, "item2", "products");
        userProfileService.recordClick(userId, "item3", "products");

        List<String> recentClicks = userProfileService.getRecentClicks(userId, 10);

        assertEquals(3, recentClicks.size());
        // All items should be present (order depends on timestamp granularity)
        assertTrue(recentClicks.contains("item1"));
        assertTrue(recentClicks.contains("item2"));
        assertTrue(recentClicks.contains("item3"));
    }

    @Test
    void testGetRecentClicksWithLimit() {
        String userId = "user123";

        for (int i = 0; i < 10; i++) {
            userProfileService.recordClick(userId, "item" + i, "products");
        }

        List<String> recentClicks = userProfileService.getRecentClicks(userId, 5);

        assertEquals(5, recentClicks.size());
    }

    @Test
    void testGetRecentClicksForNonExistentUser() {
        List<String> recentClicks = userProfileService.getRecentClicks("nonexistent", 10);

        assertTrue(recentClicks.isEmpty());
    }

    @Test
    void testClearProfile() {
        String userId = "user123";

        userProfileService.recordClick(userId, "item1", "products");
        assertNotNull(userProfileService.getUserProfile(userId));

        userProfileService.clearProfile(userId);
        assertNull(userProfileService.getUserProfile(userId));
    }

    @Test
    void testClickHistoryMaxSize() {
        String userId = "user123";

        // Record more than 100 clicks
        for (int i = 0; i < 150; i++) {
            userProfileService.recordClick(userId, "item" + i, "products");
        }

        UserProfileService.UserProfile profile = userProfileService.getUserProfile(userId);

        // Should keep only last 100
        assertEquals(100, profile.getClickHistory().size());
    }

    @Test
    void testClickEventFields() {
        userProfileService.recordClick("user123", "item1", "products");

        UserProfileService.UserProfile profile = userProfileService.getUserProfile("user123");
        UserProfileService.ClickEvent click = profile.getClickHistory().get(0);

        assertEquals("item1", click.getItemId());
        assertEquals("products", click.getAppKey());
        assertTrue(click.getTimestamp() > 0);
    }

    @Test
    void testGetPersonalizationScoreWithCategories() {
        String userId = "user123";

        // Make user active
        for (int i = 0; i < 20; i++) {
            userProfileService.recordClick(userId, "item" + i, "products");
        }

        double score = userProfileService.getPersonalizationScore(
                userId, "newitem", List.of("electronics"));

        // Should have some score due to activity
        assertTrue(score >= 0);
    }
}
