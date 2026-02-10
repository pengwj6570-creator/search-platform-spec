package com.search.admin.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SynonymController
 */
class SynonymControllerTest {

    private SynonymController controller;
    private Path testSynonymDir;

    @BeforeEach
    void setUp() throws IOException {
        // Create temp directory for test
        testSynonymDir = Files.createTempDirectory("synonym-test-");
        System.setProperty("synonym.dir", testSynonymDir.toString());

        controller = new SynonymController();
    }

    @AfterEach
    void tearDown() throws IOException {
        // Clean up test directory
        if (Files.exists(testSynonymDir)) {
            Files.walk(testSynonymDir)
                .sorted((a, b) -> b.compareTo(a))
                .forEach(path -> {
                    try {
                        Files.delete(path);
                    } catch (IOException e) {
                        // Ignore
                    }
                });
        }
    }

    @Test
    void testListSynonymsWhenEmpty() {
        ResponseEntity<Map<String, Object>> response = controller.listSynonyms();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals(0, body.get("total"));
        assertNotNull(body.get("items"));
    }

    @Test
    void testCreateSynonymSet() {
        Map<String, List<String>> request = Map.of(
            "entries", List.of("手机,移动电话", "笔记本,笔记本电脑")
        );

        ResponseEntity<Map<String, Object>> response = controller.saveSynonymSet("products", request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals("products", body.get("name"));
        assertEquals(2, body.get("count"));

        // Verify file was created
        assertTrue(Files.exists(testSynonymDir.resolve("products.txt")));
    }

    @Test
    void testCreateSynonymSetWithEmptyEntries() {
        Map<String, List<String>> request = Map.of(
            "entries", List.of("手机,移动电话", "", "  ", "笔记本,笔记本电脑")
        );

        ResponseEntity<Map<String, Object>> response = controller.saveSynonymSet("test", request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        // count returns input size (4), empty entries are filtered when written to file
        assertEquals(4, response.getBody().get("count"));
    }

    @Test
    void testCreateSynonymSetWithNullEntries() {
        Map<String, List<String>> request = Map.of("entries", List.of());

        ResponseEntity<Map<String, Object>> response = controller.saveSynonymSet("test", request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void testGetSynonymSet() {
        // First create a synonym set
        Map<String, List<String>> request = Map.of(
            "entries", List.of("手机,移动电话", "电脑,计算机")
        );
        controller.saveSynonymSet("tech", request);

        // Then retrieve it
        ResponseEntity<Map<String, Object>> response = controller.getSynonymSet("tech");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals("tech", body.get("name"));
        assertEquals(2, body.get("count"));

        @SuppressWarnings("unchecked")
        List<String> entries = (List<String>) body.get("entries");
        assertTrue(entries.contains("手机,移动电话"));
        assertTrue(entries.contains("电脑,计算机"));
    }

    @Test
    void testGetNonExistentSynonymSet() {
        ResponseEntity<Map<String, Object>> response = controller.getSynonymSet("nonexistent");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void testDeleteSynonymSet() {
        // First create a synonym set
        Map<String, List<String>> request = Map.of("entries", List.of("test,example"));
        controller.saveSynonymSet("temp", request);

        // Then delete it
        ResponseEntity<Map<String, Object>> response = controller.deleteSynonymSet("temp");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertFalse(Files.exists(testSynonymDir.resolve("temp.txt")));
    }

    @Test
    void testDeleteNonExistentSynonymSet() {
        ResponseEntity<Map<String, Object>> response = controller.deleteSynonymSet("nonexistent");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void testGetSynonymPath() {
        Map<String, List<String>> request = Map.of("entries", List.of("a,b"));
        controller.saveSynonymSet("test", request);

        ResponseEntity<Map<String, String>> response = controller.getSynonymPath("test");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, String> body = response.getBody();
        assertNotNull(body);
        assertEquals("test", body.get("name"));
        assertTrue(body.get("path").contains("test.txt"));
    }

    @Test
    void testGetStats() {
        // Create multiple synonym sets
        controller.saveSynonymSet("set1", Map.of("entries", List.of("a,b", "c,d")));
        controller.saveSynonymSet("set2", Map.of("entries", List.of("x,y")));

        ResponseEntity<Map<String, Object>> response = controller.getStats();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals(2, ((Number) body.get("totalSets")).intValue());
        assertEquals(3, ((Number) body.get("totalEntries")).intValue());
    }

    @Test
    void testListSynonymsAfterCreatingMultiple() {
        controller.saveSynonymSet("products", Map.of("entries", List.of("a,b")));
        controller.saveSynonymSet("categories", Map.of("entries", List.of("x,y")));

        ResponseEntity<Map<String, Object>> response = controller.listSynonyms();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(2, response.getBody().get("total"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) response.getBody().get("items");
        assertEquals(2, items.size());
    }
}
