package com.hanzi.coach.controller;

import com.hanzi.coach.model.LowConfidenceSample;
import com.hanzi.coach.service.ActiveLearningService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/teacher")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class TeacherController {
    
    private final ActiveLearningService activeLearningService;
    
    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        Map<String, Object> dashboard = new HashMap<>();
        
        dashboard.put("pendingCount", activeLearningService.getPendingCount());
        dashboard.put("reviewedCount", activeLearningService.getReviewedCount());
        dashboard.put("rejectedCount", activeLearningService.getRejectedCount());
        
        List<LowConfidenceSample> pendingSamples = activeLearningService.getPendingSamples();
        if (!pendingSamples.isEmpty()) {
            dashboard.put("lowestConfidence", pendingSamples.get(0).getConfidence());
            dashboard.put("sampleCharacter", pendingSamples.get(0).getCharacter());
        }
        
        return ResponseEntity.ok(dashboard);
    }
    
    @GetMapping("/samples/pending")
    public ResponseEntity<List<LowConfidenceSample>> getPendingSamples(
            @RequestParam(required = false) String character) {
        
        List<LowConfidenceSample> samples;
        if (character != null && !character.isEmpty()) {
            samples = activeLearningService.getPendingSamplesByCharacter(character);
        } else {
            samples = activeLearningService.getPendingSamples();
        }
        
        return ResponseEntity.ok(samples);
    }
    
    @PostMapping("/samples/{id}/review")
    public ResponseEntity<LowConfidenceSample> reviewSample(
            @PathVariable Long id,
            @RequestBody ReviewRequest request) {
        
        log.info("审核样本 {}: accept={}, reviewer={}", 
                id, request.isAccept(), request.getReviewer());
        
        ActiveLearningService.ReviewDecision decision = ActiveLearningService.ReviewDecision.builder()
                .accept(request.isAccept())
                .comment(request.getComment())
                .correctedStrokeOrder(request.getCorrectedStrokeOrder())
                .correctedStrokeData(request.getCorrectedStrokeData())
                .build();
        
        try {
            LowConfidenceSample sample = activeLearningService.reviewSample(id, request.getReviewer(), decision);
            return ResponseEntity.ok(sample);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    @GetMapping("/samples/ready-for-training")
    public ResponseEntity<List<LowConfidenceSample>> getReadyForTraining() {
        List<LowConfidenceSample> samples = activeLearningService.getReadyForTraining();
        return ResponseEntity.ok(samples);
    }
    
    @PostMapping("/samples/mark-used")
    public ResponseEntity<Map<String, String>> markAsUsedForTraining(
            @RequestBody List<Long> sampleIds) {
        
        activeLearningService.markAsUsedForTraining(sampleIds);
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "已标记 " + sampleIds.size() + " 个样本为已用于训练");
        response.put("count", String.valueOf(sampleIds.size()));
        
        return ResponseEntity.ok(response);
    }
    
    @lombok.Data
    public static class ReviewRequest {
        private boolean accept;
        private String reviewer;
        private String comment;
        private String correctedStrokeOrder;
        private String correctedStrokeData;
    }
}
