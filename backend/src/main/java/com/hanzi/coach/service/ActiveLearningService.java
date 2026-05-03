package com.hanzi.coach.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hanzi.coach.dto.WritingRequest;
import com.hanzi.coach.dto.WritingResponse;
import com.hanzi.coach.model.LowConfidenceSample;
import com.hanzi.coach.model.LowConfidenceSample.SampleStatus;
import com.hanzi.coach.repository.LowConfidenceSampleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ActiveLearningService {
    
    private final LowConfidenceSampleRepository sampleRepository;
    private final ObjectMapper objectMapper;
    
    @Value("${algorithm.active-learning.batch-size:50}")
    private int batchSize;
    
    public void submitForReview(WritingRequest request, double confidence, List<WritingResponse.StrokeFeedback> feedbacks) {
        try {
            String strokeData = objectMapper.writeValueAsString(request.getStrokes());
            String feedbackSummary = buildFeedbackSummary(feedbacks);
            
            LowConfidenceSample sample = LowConfidenceSample.builder()
                    .character(request.getCharacter())
                    .confidence(confidence)
                    .strokeData(strokeData)
                    .feedbackSummary(feedbackSummary)
                    .status(SampleStatus.PENDING)
                    .userId(request.getUserId())
                    .deviceId(request.getDeviceId())
                    .build();
            
            sampleRepository.save(sample);
            log.info("已提交低置信度样本: 汉字={}, 置信度={}, 样本ID={}", 
                    request.getCharacter(), confidence, sample.getId());
            
        } catch (JsonProcessingException e) {
            log.error("序列化样本数据失败", e);
        }
    }
    
    public List<LowConfidenceSample> getPendingSamples() {
        return sampleRepository.findByStatusOrderByConfidenceAsc(SampleStatus.PENDING);
    }
    
    public List<LowConfidenceSample> getPendingSamplesByCharacter(String character) {
        return sampleRepository.findByStatusAndCharacter(SampleStatus.PENDING, character);
    }
    
    public LowConfidenceSample reviewSample(Long sampleId, String reviewer, ReviewDecision decision) {
        return sampleRepository.findById(sampleId)
                .map(sample -> {
                    sample.setReviewedBy(reviewer);
                    sample.setReviewedAt(LocalDateTime.now());
                    
                    if (decision.isAccept()) {
                        sample.setStatus(SampleStatus.REVIEWED);
                        sample.setTeacherComment(decision.getComment());
                        if (decision.getCorrectedStrokeOrder() != null) {
                            sample.setCorrectedStrokeOrder(decision.getCorrectedStrokeOrder());
                        }
                        if (decision.getCorrectedStrokeData() != null) {
                            sample.setCorrectedStrokeData(decision.getCorrectedStrokeData());
                        }
                        log.info("样本 {} 已审核通过，审核人: {}", sampleId, reviewer);
                    } else {
                        sample.setStatus(SampleStatus.REJECTED);
                        sample.setTeacherComment(decision.getComment());
                        log.info("样本 {} 已被拒绝，审核人: {}", sampleId, reviewer);
                    }
                    
                    return sampleRepository.save(sample);
                })
                .orElseThrow(() -> new RuntimeException("样本不存在: " + sampleId));
    }
    
    public List<LowConfidenceSample> getReadyForTraining() {
        List<LowConfidenceSample> samples = sampleRepository.findReadyForTraining();
        return samples.stream()
                .limit(batchSize)
                .collect(Collectors.toList());
    }
    
    public void markAsUsedForTraining(List<Long> sampleIds) {
        for (Long id : sampleIds) {
            sampleRepository.findById(id).ifPresent(sample -> {
                sample.setUsedForTraining(true);
                sample.setUsedAt(LocalDateTime.now());
                sample.setStatus(SampleStatus.USED_FOR_TRAINING);
                sampleRepository.save(sample);
            });
        }
        log.info("已标记 {} 个样本为已用于训练", sampleIds.size());
    }
    
    public long getPendingCount() {
        return sampleRepository.countByStatus(SampleStatus.PENDING);
    }
    
    public long getReviewedCount() {
        return sampleRepository.countByStatus(SampleStatus.REVIEWED);
    }
    
    public long getRejectedCount() {
        return sampleRepository.countByStatus(SampleStatus.REJECTED);
    }
    
    private String buildFeedbackSummary(List<WritingResponse.StrokeFeedback> feedbacks) {
        StringBuilder sb = new StringBuilder();
        for (WritingResponse.StrokeFeedback feedback : feedbacks) {
            sb.append(String.format("笔%d: %s (置信度:%.2f); ", 
                    feedback.getStrokeIndex() + 1, 
                    feedback.getErrorType().getDescription(),
                    feedback.getConfidence()));
        }
        return sb.toString();
    }
    
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ReviewDecision {
        private boolean accept;
        private String comment;
        private String correctedStrokeOrder;
        private String correctedStrokeData;
    }
}
