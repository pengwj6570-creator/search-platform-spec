package com.search.query.abtest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for A/B test experiments
 *
 * Provides endpoints for:
 * - Listing active experiments
 * - Creating/updating experiments
 * - Deleting experiments
 */
@RestController
@RequestMapping("/api/v1/experiments")
public class ExperimentController {

    private static final Logger log = LoggerFactory.getLogger(ExperimentController.class);

    private final ExperimentService experimentService;

    public ExperimentController(ExperimentService experimentService) {
        this.experimentService = experimentService;
    }

    /**
     * List all active experiments
     *
     * GET /api/v1/experiments
     *
     * @return response with experiments list
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> listExperiments() {
        Map<String, Object> response = new HashMap<>();
        response.put("experiments", experimentService.getActiveExperiments());
        response.put("total", experimentService.getActiveExperiments().size());
        return ResponseEntity.ok(response);
    }

    /**
     * Get experiment by ID
     *
     * GET /api/v1/experiments/{id}
     *
     * @param id the experiment ID
     * @return the experiment configuration or 404
     */
    @GetMapping("/{id}")
    public ResponseEntity<ExperimentConfig> getExperiment(@PathVariable String id) {
        ExperimentConfig experiment = experimentService.getExperiment(id);
        if (experiment == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(experiment);
    }

    /**
     * Create or update experiment
     *
     * PUT /api/v1/experiments
     *
     * @param config the experiment configuration
     * @return the saved experiment
     */
    @PutMapping
    public ResponseEntity<ExperimentConfig> saveExperiment(@RequestBody ExperimentConfig config) {
        ExperimentConfig saved = experimentService.saveExperiment(config);
        log.info("Experiment saved: id={}, name={}", saved.getId(), saved.getName());
        return ResponseEntity.ok(saved);
    }

    /**
     * Delete experiment
     *
     * DELETE /api/v1/experiments/{id}
     *
     * @param id the experiment ID
     * @return 204 on success
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteExperiment(@PathVariable String id) {
        experimentService.deleteExperiment(id);
        log.info("Experiment deleted: id={}", id);
        return ResponseEntity.noContent().build();
    }
}
