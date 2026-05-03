package com.hanzi.coach.service;

import com.hanzi.coach.algorithm.dtw.DTWResult;
import com.hanzi.coach.algorithm.dtw.DynamicTimeWarping;
import com.hanzi.coach.algorithm.hmm.HMMResult;
import com.hanzi.coach.algorithm.hmm.HiddenMarkovModel;
import com.hanzi.coach.dto.WritingRequest;
import com.hanzi.coach.dto.WritingResponse;
import com.hanzi.coach.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StrokeRecognitionService {
    
    private final DynamicTimeWarping dtw;
    private final HiddenMarkovModel hmm;
    private final TemplateService templateService;
    private final ActiveLearningService activeLearningService;
    
    @Value("${algorithm.dtw.distance-threshold:50.0}")
    private double dtwThreshold;
    
    @Value("${algorithm.hmm.confidence-threshold:0.7}")
    private double hmmConfidenceThreshold;
    
    @Value("${algorithm.active-learning.low-confidence-threshold:0.4}")
    private double lowConfidenceThreshold;
    
    public WritingResponse recognize(WritingRequest request) {
        String character = request.getCharacter();
        log.info("开始识别汉字: {}, 用户笔画数: {}", character, request.getStrokes().size());
        
        CharacterTemplate template = templateService.getTemplate(character);
        if (template == null) {
            log.warn("未找到汉字模板: {}", character);
            return WritingResponse.builder()
                    .character(character)
                    .success(false)
                    .message("未找到该汉字的笔顺模板")
                    .build();
        }
        
        List<Stroke> userStrokes = convertToStrokes(request.getStrokes());
        List<StrokeDirection> userDirections = extractDirections(userStrokes);
        
        hmm.initializeWithTemplate(template.getStandardDirections());
        
        HMMResult hmmResult = hmm.evaluate(userDirections);
        log.debug("HMM评估结果: 置信度={}", hmmResult.getConfidence());
        
        List<WritingResponse.StrokeFeedback> feedbacks = analyzeStrokes(
                userStrokes, 
                template,
                userDirections
        );
        
        double overallConfidence = calculateOverallConfidence(feedbacks, hmmResult);
        boolean needsReview = overallConfidence < lowConfidenceThreshold;
        
        if (needsReview) {
            log.info("检测到低置信度样本，提交主动学习队列: 置信度={}", overallConfidence);
            activeLearningService.submitForReview(request, overallConfidence, feedbacks);
        }
        
        List<WritingResponse.DemonstrationPoint> demonstration = generateDemonstration(template);
        
        boolean allCorrect = feedbacks.stream()
                .allMatch(WritingResponse.StrokeFeedback::isCorrect);
        
        return WritingResponse.builder()
                .character(character)
                .success(true)
                .overallConfidence(overallConfidence)
                .needsReview(needsReview)
                .feedbacks(feedbacks)
                .standardOrder(template.getStandardDirections())
                .userOrder(userDirections)
                .demonstration(demonstration)
                .message(allCorrect ? "书写正确！" : "存在笔顺问题，请参考反馈")
                .build();
    }
    
    private List<Stroke> convertToStrokes(List<WritingRequest.StrokeData> strokeDataList) {
        List<Stroke> strokes = new ArrayList<>();
        
        for (int i = 0; i < strokeDataList.size(); i++) {
            WritingRequest.StrokeData data = strokeDataList.get(i);
            List<Point> points = new ArrayList<>();
            
            for (WritingRequest.PointData pd : data.getPoints()) {
                points.add(Point.builder()
                        .x(pd.getX())
                        .y(pd.getY())
                        .timestamp(pd.getTimestamp())
                        .pressure(pd.getPressure())
                        .isLiftPen(pd.isLiftPen())
                        .build());
            }
            
            Stroke stroke = Stroke.builder()
                    .strokeIndex(i)
                    .points(points)
                    .build();
            stroke.calculateFeatures();
            strokes.add(stroke);
        }
        
        return strokes;
    }
    
    private List<StrokeDirection> extractDirections(List<Stroke> strokes) {
        List<StrokeDirection> directions = new ArrayList<>();
        for (Stroke stroke : strokes) {
            directions.add(stroke.getDirection());
        }
        return directions;
    }
    
    private List<WritingResponse.StrokeFeedback> analyzeStrokes(
            List<Stroke> userStrokes,
            CharacterTemplate template,
            List<StrokeDirection> userDirections) {
        
        List<WritingResponse.StrokeFeedback> feedbacks = new ArrayList<>();
        List<StrokeDirection> standardDirections = template.getStandardDirections();
        List<List<Point>> templateStrokes = template.getTemplateStrokes();
        
        List<Integer> alignment = hmm.detectStrokeOrder(userDirections, standardDirections);
        log.debug("笔画对齐结果: {}", alignment);
        
        for (int i = 0; i < userStrokes.size(); i++) {
            Stroke userStroke = userStrokes.get(i);
            int templateIndex = (i < alignment.size()) ? alignment.get(i) : -1;
            
            WritingResponse.StrokeFeedback feedback = WritingResponse.StrokeFeedback.builder()
                    .strokeIndex(i)
                    .build();
            
            if (templateIndex < 0 || templateIndex >= standardDirections.size()) {
                feedback.setCorrect(false);
                feedback.setErrorType(WritingResponse.ErrorType.CONNECTED_STROKE);
                feedback.setSuggestion("检测到连笔，请分开书写");
                feedback.setConfidence(0.3);
                feedbacks.add(feedback);
                continue;
            }
            
            StrokeDirection expectedDir = standardDirections.get(templateIndex);
            StrokeDirection actualDir = userStroke.getDirection();
            
            feedback.setExpectedDirection(expectedDir);
            feedback.setActualDirection(actualDir);
            
            double directionSimilarity = expectedDir.similarityTo(actualDir);
            
            double shapeSimilarity = 0.5;
            if (templateIndex < templateStrokes.size()) {
                List<Point> templatePoints = templateStrokes.get(templateIndex);
                DTWResult dtwResult = dtw.compute(userStroke.getPoints(), templatePoints);
                shapeSimilarity = dtwResult.getSimilarity();
                log.debug("笔画 {} DTW相似度: {}", i, shapeSimilarity);
            }
            
            double combinedConfidence = (directionSimilarity * 0.6 + shapeSimilarity * 0.4);
            feedback.setSimilarityScore(combinedConfidence);
            feedback.setConfidence(combinedConfidence);
            
            if (templateIndex != i) {
                feedback.setCorrect(false);
                if (templateIndex < i) {
                    feedback.setErrorType(WritingResponse.ErrorType.REVERSED_STROKE);
                    feedback.setSuggestion(String.format("倒插笔：第%d笔应在第%d笔之前书写", templateIndex + 1, i + 1));
                } else {
                    feedback.setErrorType(WritingResponse.ErrorType.STROKE_ORDER_ERROR);
                    feedback.setSuggestion(String.format("笔顺错误：第%d笔应在第%d笔之后书写", i + 1, templateIndex + 1));
                }
            } else if (directionSimilarity < 0.5) {
                feedback.setCorrect(false);
                feedback.setErrorType(WritingResponse.ErrorType.DIRECTION_ERROR);
                feedback.setSuggestion(String.format("笔向错误：标准方向为%s，您的方向为%s", 
                        expectedDir.getDescription(), actualDir.getDescription()));
            } else if (combinedConfidence < 0.6) {
                feedback.setCorrect(false);
                feedback.setErrorType(WritingResponse.ErrorType.POSITION_ERROR);
                feedback.setSuggestion("笔画位置或形状有偏差，请参考示范");
            } else {
                feedback.setCorrect(true);
                feedback.setErrorType(WritingResponse.ErrorType.CORRECT);
                feedback.setSuggestion("书写正确！");
            }
            
            feedbacks.add(feedback);
        }
        
        if (userStrokes.size() < standardDirections.size()) {
            for (int i = userStrokes.size(); i < standardDirections.size(); i++) {
                WritingResponse.StrokeFeedback feedback = WritingResponse.StrokeFeedback.builder()
                        .strokeIndex(i)
                        .correct(false)
                        .errorType(WritingResponse.ErrorType.STROKE_ORDER_ERROR)
                        .expectedDirection(standardDirections.get(i))
                        .confidence(0.0)
                        .suggestion(String.format("缺少第%d笔", i + 1))
                        .build();
                feedbacks.add(feedback);
            }
        }
        
        return feedbacks;
    }
    
    private double calculateOverallConfidence(List<WritingResponse.StrokeFeedback> feedbacks, HMMResult hmmResult) {
        if (feedbacks.isEmpty()) {
            return 0.0;
        }
        
        double avgStrokeConfidence = feedbacks.stream()
                .mapToDouble(WritingResponse.StrokeFeedback::getConfidence)
                .average()
                .orElse(0.0);
        
        long correctCount = feedbacks.stream()
                .filter(WritingResponse.StrokeFeedback::isCorrect)
                .count();
        
        double correctRatio = (double) correctCount / feedbacks.size();
        
        return avgStrokeConfidence * 0.4 + correctRatio * 0.4 + hmmResult.getConfidence() * 0.2;
    }
    
    private List<WritingResponse.DemonstrationPoint> generateDemonstration(CharacterTemplate template) {
        List<WritingResponse.DemonstrationPoint> demonstration = new ArrayList<>();
        List<List<Point>> templateStrokes = template.getTemplateStrokes();
        
        double timestamp = 0;
        for (int strokeIdx = 0; strokeIdx < templateStrokes.size(); strokeIdx++) {
            List<Point> points = templateStrokes.get(strokeIdx);
            
            for (Point point : points) {
                demonstration.add(WritingResponse.DemonstrationPoint.builder()
                        .x(point.getX())
                        .y(point.getY())
                        .strokeIndex(strokeIdx)
                        .timestamp(timestamp)
                        .build());
                timestamp += 0.05;
            }
            timestamp += 0.2;
        }
        
        return demonstration;
    }
}
