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
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StrokeRecognitionService {
    
    private final DynamicTimeWarping dtw;
    private final HiddenMarkovModel hmm;
    private final TemplateService templateService;
    private final ActiveLearningService activeLearningService;
    private final EnhancedHMMEvaluator enhancedEvaluator;
    
    @Value("${algorithm.dtw.distance-threshold:50.0}")
    private double dtwThreshold;
    
    @Value("${algorithm.hmm.confidence-threshold:0.7}")
    private double hmmConfidenceThreshold;
    
    @Value("${algorithm.active-learning.low-confidence-threshold:0.4}")
    private double lowConfidenceThreshold;
    
    private static final double DEFAULT_CANVAS_SIZE = 300.0;
    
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
        
        List<Stroke> userStrokes = convertToStrokesWithFullFeatures(request.getStrokes());
        List<StrokeDirection> userDirections = extractDirections(userStrokes);
        
        List<StrokeFeatureVector> templateFeatures = extractTemplateFeatures(template);
        
        EnhancedEvaluationResult enhancedResult = enhancedEvaluator.evaluate(
                userStrokes,
                template.getStandardDirections(),
                templateFeatures,
                DEFAULT_CANVAS_SIZE,
                DEFAULT_CANVAS_SIZE
        );
        
        hmm.initializeWithTemplate(template.getStandardDirections());
        HMMResult hmmResult = hmm.evaluate(userDirections);
        
        List<WritingResponse.StrokeFeedback> basicFeedbacks = analyzeStrokes(
                userStrokes, template, userDirections
        );
        
        List<WritingResponse.EnhancedStrokeFeedback> enhancedFeedbacks = 
                convertToEnhancedFeedbacks(enhancedResult, template);
        
        WritingResponse.HighlightSummary highlightSummary = 
                buildHighlightSummary(enhancedResult);
        
        double overallConfidence = enhancedResult.getOverallConfidence();
        boolean needsReview = overallConfidence < lowConfidenceThreshold;
        
        if (needsReview) {
            log.info("检测到低置信度样本，提交主动学习队列: 置信度={}", overallConfidence);
            activeLearningService.submitForReview(request, overallConfidence, basicFeedbacks);
        }
        
        List<WritingResponse.DemonstrationPoint> demonstration = generateDemonstration(template);
        WritingResponse.DemonstrationData demonstrationData = generateDemonstrationData(template);
        
        String overallErrorDescription = enhancedResult.getAlignmentResult() != null 
                ? enhancedResult.getAlignmentResult().getOverallErrorDescription() 
                : null;
        
        boolean allCorrect = !needsReview && 
                (enhancedResult.getAlignmentResult() == null || 
                 enhancedResult.getAlignmentResult().isOverallCorrect());
        
        return WritingResponse.builder()
                .character(character)
                .success(true)
                .overallConfidence(overallConfidence)
                .needsReview(needsReview)
                .feedbacks(basicFeedbacks)
                .enhancedFeedbacks(enhancedFeedbacks)
                .standardOrder(template.getStandardDirections())
                .userOrder(userDirections)
                .demonstration(demonstration)
                .demonstrationData(demonstrationData)
                .message(allCorrect ? "书写正确！" : "存在笔顺问题，请参考反馈")
                .overallErrorDescription(overallErrorDescription)
                .highlightSummary(highlightSummary)
                .build();
    }
    
    public WritingResponse.DemonstrationData getDemonstrationData(String character) {
        CharacterTemplate template = templateService.getTemplate(character);
        if (template == null) {
            return null;
        }
        return generateDemonstrationData(template);
    }
    
    private List<Stroke> convertToStrokesWithFullFeatures(List<WritingRequest.StrokeData> strokeDataList) {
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
            stroke.calculateAllFeatures(DEFAULT_CANVAS_SIZE, DEFAULT_CANVAS_SIZE);
            strokes.add(stroke);
        }
        
        return strokes;
    }
    
    private List<StrokeFeatureVector> extractTemplateFeatures(CharacterTemplate template) {
        List<StrokeFeatureVector> features = new ArrayList<>();
        List<List<Point>> templateStrokes = template.getTemplateStrokes();
        List<StrokeDirection> directions = template.getStandardDirections();
        
        for (int i = 0; i < directions.size(); i++) {
            List<Point> points = i < templateStrokes.size() ? templateStrokes.get(i) : new ArrayList<>();
            
            Stroke stroke = Stroke.builder()
                    .strokeIndex(i)
                    .points(points)
                    .build();
            stroke.calculateAllFeatures(DEFAULT_CANVAS_SIZE, DEFAULT_CANVAS_SIZE);
            
            if (stroke.getFeatures() == null) {
                StrokeFeatureVector feature = StrokeFeatureVector.builder()
                        .direction(directions.get(i))
                        .directionAngle(0.0)
                        .normalizedDx(0.0)
                        .normalizedDy(0.0)
                        .normalizedStartX(0.5)
                        .normalizedStartY(0.5)
                        .normalizedEndX(0.5)
                        .normalizedEndY(0.5)
                        .centroidX(0.5)
                        .centroidY(0.5)
                        .strokeLength(0.0)
                        .curvatureMean(0.0)
                        .curvatureStd(0.0)
                        .curvatureMax(0.0)
                        .speedMean(0.0)
                        .speedStd(0.0)
                        .aspectRatio(1.0)
                        .build();
                features.add(feature);
            } else {
                features.add(stroke.getFeatures());
            }
        }
        
        return features;
    }
    
    private List<StrokeDirection> extractDirections(List<Stroke> strokes) {
        List<StrokeDirection> directions = new ArrayList<>();
        for (Stroke stroke : strokes) {
            directions.add(stroke.getDirection() != null ? stroke.getDirection() : StrokeDirection.UNKNOWN);
        }
        return directions;
    }
    
    private List<WritingResponse.EnhancedStrokeFeedback> convertToEnhancedFeedbacks(
            EnhancedEvaluationResult result,
            CharacterTemplate template) {
        
        List<WritingResponse.EnhancedStrokeFeedback> feedbacks = new ArrayList<>();
        
        if (result == null || result.getAlignmentResult() == null) {
            return feedbacks;
        }
        
        StrokeAlignmentResult alignmentResult = result.getAlignmentResult();
        List<StrokeAlignmentResult.StrokeAlignmentItem> items = alignmentResult.getItems();
        
        if (items == null) {
            return feedbacks;
        }
        
        for (int i = 0; i < items.size(); i++) {
            StrokeAlignmentResult.StrokeAlignmentItem item = items.get(i);
            
            WritingResponse.HighlightData highlightData = null;
            if (item.getHighlightInstruction() != null) {
                EnhancedEvaluationResult.HighlightData hd = 
                        EnhancedEvaluationResult.HighlightData.fromInstruction(item.getHighlightInstruction());
                if (hd != null) {
                    highlightData = WritingResponse.HighlightData.builder()
                            .type(hd.getType())
                            .userStrokeIndex(hd.getUserStrokeIndex())
                            .templateStrokeIndex(hd.getTemplateStrokeIndex())
                            .color(hd.getColor())
                            .animation(hd.getAnimation())
                            .displayText(hd.getDisplayText())
                            .displayOrder(i)
                            .build();
                }
            }
            
            String errorType = item.getErrorType() != null ? item.getErrorType().name() : "UNKNOWN";
            String errorDisplayName = item.getErrorType() != null ? item.getErrorType().getDisplayName() : "未知";
            String errorDescription = item.getErrorType() != null ? item.getErrorType().getDescription() : "";
            
            WritingResponse.EnhancedStrokeFeedback feedback = WritingResponse.EnhancedStrokeFeedback.builder()
                    .userStrokeIndex(item.getUserStrokeIndex())
                    .templateStrokeIndex(item.getTemplateStrokeIndex())
                    .correct(item.isCorrect())
                    .errorType(errorType)
                    .errorDisplayName(errorDisplayName)
                    .errorDescription(errorDescription)
                    .userDirection(item.getUserDirection() != null ? item.getUserDirection().getDescription() : "未知")
                    .expectedDirection(item.getExpectedDirection() != null ? item.getExpectedDirection().getDescription() : "未知")
                    .directionSimilarity(item.getDirectionSimilarity())
                    .positionSimilarity(item.getPositionSimilarity())
                    .shapeSimilarity(item.getShapeSimilarity())
                    .combinedSimilarity(item.getCombinedSimilarity())
                    .detailedSuggestion(item.getDetailedSuggestion())
                    .strokeNumber(buildStrokeNumber(item))
                    .confidenceLabel(buildConfidenceLabel(item.getCombinedSimilarity()))
                    .confidenceColor(buildConfidenceColor(item.getCombinedSimilarity()))
                    .highlightData(highlightData)
                    .build();
            
            feedbacks.add(feedback);
        }
        
        return feedbacks;
    }
    
    private String buildStrokeNumber(StrokeAlignmentResult.StrokeAlignmentItem item) {
        if (item.getUserStrokeIndex() >= 0) {
            return "第" + (item.getUserStrokeIndex() + 1) + "笔";
        }
        if (item.getTemplateStrokeIndex() >= 0) {
            return "第" + (item.getTemplateStrokeIndex() + 1) + "笔（缺失）";
        }
        return "未知笔画";
    }
    
    private String buildConfidenceLabel(double similarity) {
        if (similarity >= 0.8) return "优秀";
        if (similarity >= 0.6) return "良好";
        if (similarity >= 0.4) return "及格";
        return "需要改进";
    }
    
    private String buildConfidenceColor(double similarity) {
        if (similarity >= 0.8) return "#4CD964";
        if (similarity >= 0.6) return "#FF9500";
        if (similarity >= 0.4) return "#FF9500";
        return "#FF3B30";
    }
    
    private WritingResponse.HighlightSummary buildHighlightSummary(EnhancedEvaluationResult result) {
        if (result == null || result.getAlignmentResult() == null) {
            return null;
        }
        
        StrokeAlignmentResult alignment = result.getAlignmentResult();
        
        List<WritingResponse.HighlightData> allHighlights = new ArrayList<>();
        List<WritingResponse.HighlightData> correctHighlights = new ArrayList<>();
        List<WritingResponse.HighlightData> errorHighlights = new ArrayList<>();
        List<WritingResponse.HighlightData> missingHighlights = new ArrayList<>();
        List<WritingResponse.HighlightData> extraHighlights = new ArrayList<>();
        
        if (alignment.getItems() != null) {
            for (int i = 0; i < alignment.getItems().size(); i++) {
                StrokeAlignmentResult.StrokeAlignmentItem item = alignment.getItems().get(i);
                
                if (item.getHighlightInstruction() != null) {
                    EnhancedEvaluationResult.HighlightData hd = 
                            EnhancedEvaluationResult.HighlightData.fromInstruction(item.getHighlightInstruction());
                    
                    if (hd != null) {
                        WritingResponse.HighlightData highlight = WritingResponse.HighlightData.builder()
                                .type(hd.getType())
                                .userStrokeIndex(hd.getUserStrokeIndex())
                                .templateStrokeIndex(hd.getTemplateStrokeIndex())
                                .color(hd.getColor())
                                .animation(hd.getAnimation())
                                .displayText(hd.getDisplayText())
                                .displayOrder(i)
                                .build();
                        
                        allHighlights.add(highlight);
                        
                        if (item.isCorrect()) {
                            correctHighlights.add(highlight);
                        } else {
                            errorHighlights.add(highlight);
                        }
                        
                        if (item.getErrorType() == StrokeAlignmentResult.AlignmentErrorType.MISSING_STROKE) {
                            missingHighlights.add(highlight);
                        } else if (item.getErrorType() == StrokeAlignmentResult.AlignmentErrorType.EXTRA_STROKE) {
                            extraHighlights.add(highlight);
                        }
                    }
                }
            }
        }
        
        return WritingResponse.HighlightSummary.builder()
                .allHighlights(allHighlights)
                .correctHighlights(correctHighlights)
                .errorHighlights(errorHighlights)
                .missingHighlights(missingHighlights)
                .extraHighlights(extraHighlights)
                .hasOrderErrors(alignment.hasOrderErrors())
                .hasDirectionErrors(alignment.hasDirectionErrors())
                .hasPositionErrors(alignment.getItems() != null && alignment.getItems().stream()
                        .anyMatch(item -> item.getErrorType() == StrokeAlignmentResult.AlignmentErrorType.POSITION_ERROR))
                .hasMissingStrokes(alignment.hasMissingStrokes())
                .hasExtraStrokes(alignment.hasExtraStrokes())
                .build();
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
                        .errorType(WritingResponse.ErrorType.MISSING_STROKE)
                        .expectedDirection(standardDirections.get(i))
                        .confidence(0.0)
                        .suggestion(String.format("缺少第%d笔", i + 1))
                        .build();
                feedbacks.add(feedback);
            }
        }
        
        return feedbacks;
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
    
    private WritingResponse.DemonstrationData generateDemonstrationData(CharacterTemplate template) {
        List<WritingResponse.DemonstrationData.StrokePath> strokes = new ArrayList<>();
        List<List<Point>> templateStrokes = template.getTemplateStrokes();
        List<StrokeDirection> directions = template.getStandardDirections();
        
        double baseTimestamp = 0;
        
        for (int i = 0; i < templateStrokes.size(); i++) {
            List<Point> points = templateStrokes.get(i);
            
            List<WritingResponse.DemonstrationData.PointData> pointDataList = new ArrayList<>();
            double strokeTimestamp = baseTimestamp;
            
            for (Point point : points) {
                pointDataList.add(WritingResponse.DemonstrationData.PointData.builder()
                        .x(point.getX())
                        .y(point.getY())
                        .timestamp(strokeTimestamp)
                        .build());
                strokeTimestamp += 0.05;
            }
            
            WritingResponse.DemonstrationData.StrokePath strokePath = WritingResponse.DemonstrationData.StrokePath.builder()
                    .strokeIndex(i)
                    .points(pointDataList)
                    .direction(i < directions.size() ? directions.get(i).getDescription() : "未知")
                    .duration(strokeTimestamp - baseTimestamp)
                    .build();
            
            strokes.add(strokePath);
            baseTimestamp = strokeTimestamp + 0.2;
        }
        
        return WritingResponse.DemonstrationData.builder()
                .strokes(strokes)
                .totalStrokes(template.getTotalStrokes())
                .character(template.getCharacter())
                .build();
    }
}
