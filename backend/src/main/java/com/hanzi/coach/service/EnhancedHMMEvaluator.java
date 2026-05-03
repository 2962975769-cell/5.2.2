package com.hanzi.coach.service;

import com.hanzi.coach.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EnhancedHMMEvaluator {
    
    private static final double DIRECTION_WEIGHT = 0.40;
    private static final double POSITION_WEIGHT = 0.30;
    private static final double CURVATURE_WEIGHT = 0.15;
    private static final double SHAPE_WEIGHT = 0.15;
    
    private static final double DIRECTION_THRESHOLD = 0.5;
    private static final double POSITION_THRESHOLD = 0.6;
    private static final double COMBINED_THRESHOLD = 0.55;
    
    public EnhancedEvaluationResult evaluate(
            List<Stroke> userStrokes,
            List<StrokeDirection> templateDirections,
            List<StrokeFeatureVector> templateFeatures,
            double canvasWidth,
            double canvasHeight) {
        
        log.debug("开始增强HMM评估，用户笔画数: {}, 模板笔画数: {}", 
                userStrokes.size(), templateDirections.size());
        
        List<StrokeFeatureVector> userFeatures = extractUserFeatures(userStrokes, canvasWidth, canvasHeight);
        List<StrokeDirection> userDirections = extractUserDirections(userStrokes);
        
        StrokeAlignmentResult alignmentResult = performAlignment(
                userStrokes, userDirections, userFeatures,
                templateDirections, templateFeatures
        );
        
        double overallConfidence = calculateOverallConfidence(alignmentResult);
        
        return EnhancedEvaluationResult.builder()
                .alignmentResult(alignmentResult)
                .userFeatures(userFeatures)
                .overallConfidence(overallConfidence)
                .build();
    }
    
    private List<StrokeFeatureVector> extractUserFeatures(
            List<Stroke> userStrokes,
            double canvasWidth,
            double canvasHeight) {
        
        List<StrokeFeatureVector> features = new ArrayList<>();
        
        for (Stroke stroke : userStrokes) {
            if (stroke.getFeatures() == null) {
                stroke.calculateAllFeatures(canvasWidth, canvasHeight);
            }
            features.add(stroke.getFeatures());
        }
        
        return features;
    }
    
    private List<StrokeDirection> extractUserDirections(List<Stroke> userStrokes) {
        List<StrokeDirection> directions = new ArrayList<>();
        for (Stroke stroke : userStrokes) {
            directions.add(stroke.getDirection() != null ? stroke.getDirection() : StrokeDirection.UNKNOWN);
        }
        return directions;
    }
    
    private StrokeAlignmentResult performAlignment(
            List<Stroke> userStrokes,
            List<StrokeDirection> userDirections,
            List<StrokeFeatureVector> userFeatures,
            List<StrokeDirection> templateDirections,
            List<StrokeFeatureVector> templateFeatures) {
        
        int numUser = userStrokes.size();
        int numTemplate = templateDirections.size();
        
        List<StrokeAlignmentResult.StrokeAlignmentItem> items = new ArrayList<>();
        List<Integer> userToTemplateMapping = new ArrayList<>();
        List<Integer> templateToUserMapping = new ArrayList<>();
        List<Integer> missingStrokes = new ArrayList<>();
        List<Integer> extraStrokes = new ArrayList<>();
        
        double[][] costMatrix = buildCostMatrix(
                userDirections, userFeatures,
                templateDirections, templateFeatures
        );
        
        int[][] alignment = computeOptimalAlignment(costMatrix, numUser, numTemplate);
        
        boolean[] templateMatched = new boolean[numTemplate];
        boolean overallCorrect = true;
        
        for (int i = 0; i < numUser; i++) {
            int matchedTemplate = -1;
            double bestScore = Double.NEGATIVE_INFINITY;
            
            for (int j = 0; j < numTemplate; j++) {
                if (templateMatched[j]) continue;
                
                double similarity = 1.0 - costMatrix[i][j];
                if (similarity > bestScore) {
                    bestScore = similarity;
                    matchedTemplate = j;
                }
            }
            
            if (matchedTemplate >= 0 && bestScore > 0.3) {
                templateMatched[matchedTemplate] = true;
                userToTemplateMapping.add(matchedTemplate);
                
                StrokeAlignmentResult.StrokeAlignmentItem item = createAlignmentItem(
                        i, matchedTemplate,
                        userStrokes.get(i), userDirections.get(i), 
                        userFeatures.get(i),
                        templateDirections.get(matchedTemplate),
                        templateFeatures != null && matchedTemplate < templateFeatures.size() 
                                ? templateFeatures.get(matchedTemplate) : null
                );
                
                if (!item.isCorrect()) {
                    overallCorrect = false;
                }
                
                items.add(item);
            } else {
                userToTemplateMapping.add(-1);
                extraStrokes.add(i);
                overallCorrect = false;
                
                StrokeAlignmentResult.StrokeAlignmentItem item = StrokeAlignmentResult.StrokeAlignmentItem.builder()
                        .userStrokeIndex(i)
                        .templateStrokeIndex(-1)
                        .correct(false)
                        .errorType(StrokeAlignmentResult.AlignmentErrorType.EXTRA_STROKE)
                        .userDirection(userDirections.get(i))
                        .detailedSuggestion(String.format("第%d笔为多余笔画，请检查是否多写了", i + 1))
                        .highlightInstruction(String.format("highlights=stroke%d;type=extra", i))
                        .build();
                items.add(item);
            }
        }
        
        for (int j = 0; j < numTemplate; j++) {
            if (!templateMatched[j]) {
                missingStrokes.add(j);
                overallCorrect = false;
                
                if (j >= items.size()) {
                    StrokeAlignmentResult.StrokeAlignmentItem item = StrokeAlignmentResult.StrokeAlignmentItem.builder()
                            .userStrokeIndex(-1)
                            .templateStrokeIndex(j)
                            .correct(false)
                            .errorType(StrokeAlignmentResult.AlignmentErrorType.MISSING_STROKE)
                            .expectedDirection(templateDirections.get(j))
                            .detailedSuggestion(String.format("缺少第%d笔，标准方向为%s", 
                                    j + 1, templateDirections.get(j).getDescription()))
                            .highlightInstruction(String.format("highlights=template%d;type=missing", j))
                            .build();
                    items.add(item);
                }
            }
        }
        
        double overallSimilarity = calculateOverallSimilarity(items);
        
        return StrokeAlignmentResult.builder()
                .overallCorrect(overallCorrect)
                .items(items)
                .userToTemplateMapping(userToTemplateMapping)
                .templateToUserMapping(buildReverseMapping(userToTemplateMapping, numTemplate))
                .missingStrokeIndices(missingStrokes)
                .extraStrokeIndices(extraStrokes)
                .overallSimilarity(overallSimilarity)
                .overallErrorDescription(generateOverallErrorDescription(items, missingStrokes, extraStrokes))
                .build();
    }
    
    private double[][] buildCostMatrix(
            List<StrokeDirection> userDirections,
            List<StrokeFeatureVector> userFeatures,
            List<StrokeDirection> templateDirections,
            List<StrokeFeatureVector> templateFeatures) {
        
        int numUser = userDirections.size();
        int numTemplate = templateDirections.size();
        
        double[][] costMatrix = new double[numUser][numTemplate];
        
        for (int i = 0; i < numUser; i++) {
            for (int j = 0; j < numTemplate; j++) {
                StrokeDirection userDir = userDirections.get(i);
                StrokeDirection templateDir = templateDirections.get(j);
                
                double directionSimilarity = userDir.similarityTo(templateDir);
                
                double positionSimilarity = 0.5;
                double curvatureSimilarity = 0.5;
                
                if (userFeatures != null && i < userFeatures.size() &&
                    templateFeatures != null && j < templateFeatures.size()) {
                    
                    StrokeFeatureVector userFeat = userFeatures.get(i);
                    StrokeFeatureVector templateFeat = templateFeatures.get(j);
                    
                    positionSimilarity = calculatePositionSimilarity(userFeat, templateFeat);
                    curvatureSimilarity = calculateCurvatureSimilarity(userFeat, templateFeat);
                }
                
                double combinedSimilarity = 
                        directionSimilarity * DIRECTION_WEIGHT +
                        positionSimilarity * POSITION_WEIGHT +
                        curvatureSimilarity * CURVATURE_WEIGHT +
                        SHAPE_WEIGHT * 0.5;
                
                costMatrix[i][j] = 1.0 - combinedSimilarity;
            }
        }
        
        return costMatrix;
    }
    
    private int[][] computeOptimalAlignment(double[][] costMatrix, int numUser, int numTemplate) {
        double[][] dp = new double[numUser + 1][numTemplate + 1];
        int[][] backtrack = new int[numUser + 1][numTemplate + 1];
        
        for (int i = 0; i <= numUser; i++) {
            dp[i][0] = i * 0.5;
            backtrack[i][0] = 1;
        }
        for (int j = 0; j <= numTemplate; j++) {
            dp[0][j] = j * 0.5;
            backtrack[0][j] = 2;
        }
        
        for (int i = 1; i <= numUser; i++) {
            for (int j = 1; j <= numTemplate; j++) {
                double costMatch = dp[i - 1][j - 1] + costMatrix[i - 1][j - 1];
                double costSkipUser = dp[i - 1][j] + 0.5;
                double costSkipTemplate = dp[i][j - 1] + 0.5;
                
                if (costMatch <= costSkipUser && costMatch <= costSkipTemplate) {
                    dp[i][j] = costMatch;
                    backtrack[i][j] = 0;
                } else if (costSkipUser <= costSkipTemplate) {
                    dp[i][j] = costSkipUser;
                    backtrack[i][j] = 1;
                } else {
                    dp[i][j] = costSkipTemplate;
                    backtrack[i][j] = 2;
                }
            }
        }
        
        return backtrack;
    }
    
    private StrokeAlignmentResult.StrokeAlignmentItem createAlignmentItem(
            int userIndex,
            int templateIndex,
            Stroke userStroke,
            StrokeDirection userDirection,
            StrokeFeatureVector userFeatures,
            StrokeDirection templateDirection,
            StrokeFeatureVector templateFeatures) {
        
        double directionSimilarity = userDirection.similarityTo(templateDirection);
        
        double positionSimilarity = 0.5;
        double curvatureSimilarity = 0.5;
        double shapeSimilarity = 0.5;
        
        if (userFeatures != null && templateFeatures != null) {
            positionSimilarity = calculatePositionSimilarity(userFeatures, templateFeatures);
            curvatureSimilarity = calculateCurvatureSimilarity(userFeatures, templateFeatures);
            shapeSimilarity = userFeatures.similarityTo(templateFeatures);
        }
        
        double combinedSimilarity = 
                directionSimilarity * DIRECTION_WEIGHT +
                positionSimilarity * POSITION_WEIGHT +
                curvatureSimilarity * CURVATURE_WEIGHT +
                shapeSimilarity * SHAPE_WEIGHT;
        
        boolean correct = combinedSimilarity >= COMBINED_THRESHOLD;
        StrokeAlignmentResult.AlignmentErrorType errorType = determineErrorType(
                userIndex, templateIndex,
                directionSimilarity, positionSimilarity, combinedSimilarity,
                userDirection, templateDirection
        );
        
        String suggestion = generateSuggestion(
                errorType, userIndex, templateIndex,
                userDirection, templateDirection,
                directionSimilarity, positionSimilarity
        );
        
        String highlightInstruction = generateHighlightInstruction(
                errorType, userIndex, templateIndex
        );
        
        return StrokeAlignmentResult.StrokeAlignmentItem.builder()
                .userStrokeIndex(userIndex)
                .templateStrokeIndex(templateIndex)
                .correct(correct)
                .errorType(errorType)
                .userDirection(userDirection)
                .expectedDirection(templateDirection)
                .directionSimilarity(directionSimilarity)
                .positionSimilarity(positionSimilarity)
                .shapeSimilarity(shapeSimilarity)
                .combinedSimilarity(combinedSimilarity)
                .detailedSuggestion(suggestion)
                .highlightInstruction(highlightInstruction)
                .build();
    }
    
    private double calculatePositionSimilarity(StrokeFeatureVector user, StrokeFeatureVector template) {
        if (user == null || template == null) return 0.5;
        
        double dxSimilarity = 1.0 - Math.abs(user.getNormalizedDx() - template.getNormalizedDx());
        double dySimilarity = 1.0 - Math.abs(user.getNormalizedDy() - template.getNormalizedDy());
        
        double centroidSimilarity = 1.0 - Math.sqrt(
                Math.pow(user.getCentroidX() - template.getCentroidX(), 2) +
                Math.pow(user.getCentroidY() - template.getCentroidY(), 2)
        ) / Math.sqrt(2);
        
        double startSimilarity = 1.0 - Math.sqrt(
                Math.pow(user.getNormalizedStartX() - template.getNormalizedStartX(), 2) +
                Math.pow(user.getNormalizedStartY() - template.getNormalizedStartY(), 2)
        ) / Math.sqrt(2);
        
        return (dxSimilarity + dySimilarity + centroidSimilarity + startSimilarity) / 4.0;
    }
    
    private double calculateCurvatureSimilarity(StrokeFeatureVector user, StrokeFeatureVector template) {
        if (user == null || template == null) return 0.5;
        
        double meanSimilarity = 1.0 - Math.abs(user.getCurvatureMean() - template.getCurvatureMean());
        double stdSimilarity = 1.0 - Math.abs(user.getCurvatureStd() - template.getCurvatureStd());
        double maxSimilarity = 1.0 - Math.abs(user.getCurvatureMax() - template.getCurvatureMax());
        
        return (meanSimilarity * 0.5 + stdSimilarity * 0.3 + maxSimilarity * 0.2);
    }
    
    private StrokeAlignmentResult.AlignmentErrorType determineErrorType(
            int userIndex,
            int templateIndex,
            double directionSimilarity,
            double positionSimilarity,
            double combinedSimilarity,
            StrokeDirection userDirection,
            StrokeDirection templateDirection) {
        
        if (combinedSimilarity >= COMBINED_THRESHOLD) {
            return StrokeAlignmentResult.AlignmentErrorType.CORRECT;
        }
        
        if (templateIndex < userIndex) {
            return StrokeAlignmentResult.AlignmentErrorType.REVERSED_STROKE;
        }
        
        if (templateIndex > userIndex) {
            return StrokeAlignmentResult.AlignmentErrorType.STROKE_ORDER_ERROR;
        }
        
        if (directionSimilarity < DIRECTION_THRESHOLD) {
            return StrokeAlignmentResult.AlignmentErrorType.DIRECTION_ERROR;
        }
        
        if (positionSimilarity < POSITION_THRESHOLD) {
            return StrokeAlignmentResult.AlignmentErrorType.POSITION_ERROR;
        }
        
        return StrokeAlignmentResult.AlignmentErrorType.POSITION_ERROR;
    }
    
    private String generateSuggestion(
            StrokeAlignmentResult.AlignmentErrorType errorType,
            int userIndex,
            int templateIndex,
            StrokeDirection userDirection,
            StrokeDirection templateDirection,
            double directionSimilarity,
            double positionSimilarity) {
        
        int userStrokeNum = userIndex + 1;
        int templateStrokeNum = templateIndex + 1;
        
        return switch (errorType) {
            case CORRECT -> String.format("第%d笔书写正确！", userStrokeNum);
            
            case REVERSED_STROKE -> String.format(
                    "【倒插笔】第%d笔（%s）应在第%d笔（%s）之前书写。" +
                    "请按照标准笔顺：先写第%d笔，再写第%d笔。",
                    templateStrokeNum, templateDirection.getDescription(),
                    userStrokeNum, userDirection.getDescription(),
                    templateStrokeNum, userStrokeNum
            );
            
            case STROKE_ORDER_ERROR -> String.format(
                    "【笔顺错误】第%d笔（%s）应在第%d笔（%s）之后书写。" +
                    "当前提前写了第%d笔，请调整书写顺序。",
                    userStrokeNum, userDirection.getDescription(),
                    templateStrokeNum, templateDirection.getDescription(),
                    userStrokeNum
            );
            
            case DIRECTION_ERROR -> String.format(
                    "【笔向错误】第%d笔方向不正确。" +
                    "标准方向：%s（方向相似度：%.0f%%），您的方向：%s。" +
                    "建议：注意观察笔画的起始位置和运笔方向。",
                    userStrokeNum,
                    templateDirection.getDescription(),
                    directionSimilarity * 100,
                    userDirection.getDescription()
            );
            
            case POSITION_ERROR -> String.format(
                    "【位置偏差】第%d笔位置或形状有偏差（位置相似度：%.0f%%）。" +
                    "建议：观察田字格中笔画的位置，注意起笔、行笔、收笔的位置。",
                    userStrokeNum,
                    positionSimilarity * 100
            );
            
            case MISSING_STROKE -> String.format(
                    "【缺少笔画】缺少第%d笔（标准方向：%s）。" +
                    "请补充书写该笔画。",
                    templateStrokeNum,
                    templateDirection.getDescription()
            );
            
            case EXTRA_STROKE -> String.format(
                    "【多余笔画】第%d笔为多余笔画（实际方向：%s）。" +
                    "该汉字没有此笔画，请检查是否多写了。",
                    userStrokeNum,
                    userDirection.getDescription()
            );
            
            case CONNECTED_STROKE -> String.format(
                    "【连笔异常】第%d笔检测到连笔。" +
                    "建议：一笔一笔分开书写，不要连写。",
                    userStrokeNum
            );
            
            default -> String.format("第%d笔存在问题，请参考示范。", userStrokeNum);
        };
    }
    
    private String generateHighlightInstruction(
            StrokeAlignmentResult.AlignmentErrorType errorType,
            int userIndex,
            int templateIndex) {
        
        return switch (errorType) {
            case CORRECT -> String.format("type=correct;stroke=%d", userIndex);
            case REVERSED_STROKE -> String.format("type=reversed;userStroke=%d;templateStroke=%d", userIndex, templateIndex);
            case STROKE_ORDER_ERROR -> String.format("type=order_error;userStroke=%d;expectedStroke=%d", userIndex, templateIndex);
            case DIRECTION_ERROR -> String.format("type=direction_error;stroke=%d", userIndex);
            case POSITION_ERROR -> String.format("type=position_error;stroke=%d", userIndex);
            case MISSING_STROKE -> String.format("type=missing;templateStroke=%d", templateIndex);
            case EXTRA_STROKE -> String.format("type=extra;stroke=%d", userIndex);
            default -> String.format("type=unknown;stroke=%d", userIndex);
        };
    }
    
    private List<Integer> buildReverseMapping(List<Integer> userToTemplate, int numTemplate) {
        List<Integer> reverse = new ArrayList<>();
        for (int i = 0; i < numTemplate; i++) {
            reverse.add(-1);
        }
        for (int i = 0; i < userToTemplate.size(); i++) {
            int templateIdx = userToTemplate.get(i);
            if (templateIdx >= 0 && templateIdx < numTemplate) {
                reverse.set(templateIdx, i);
            }
        }
        return reverse;
    }
    
    private double calculateOverallSimilarity(List<StrokeAlignmentResult.StrokeAlignmentItem> items) {
        if (items == null || items.isEmpty()) {
            return 0.0;
        }
        
        double sum = 0.0;
        int count = 0;
        
        for (StrokeAlignmentResult.StrokeAlignmentItem item : items) {
            if (item.getTemplateStrokeIndex() >= 0) {
                sum += item.getCombinedSimilarity();
                count++;
            }
        }
        
        return count > 0 ? sum / count : 0.0;
    }
    
    private double calculateOverallConfidence(StrokeAlignmentResult result) {
        if (result == null || result.getItems() == null) {
            return 0.0;
        }
        
        long correctCount = result.getItems().stream()
                .filter(StrokeAlignmentResult.StrokeAlignmentItem::isCorrect)
                .count();
        
        double correctRatio = (double) correctCount / result.getItems().size();
        double similarity = result.getOverallSimilarity();
        
        boolean hasMissing = result.hasMissingStrokes();
        boolean hasExtra = result.hasExtraStrokes();
        boolean hasOrderError = result.hasOrderErrors();
        
        double penalty = 0.0;
        if (hasMissing) penalty += 0.2;
        if (hasExtra) penalty += 0.15;
        if (hasOrderError) penalty += 0.1;
        
        double confidence = correctRatio * 0.5 + similarity * 0.5 - penalty;
        confidence = Math.max(0.0, Math.min(1.0, confidence));
        
        log.debug("整体置信度计算: 正确率={}, 相似度={}, 惩罚={}, 最终={}", 
                correctRatio, similarity, penalty, confidence);
        
        return confidence;
    }
    
    private String generateOverallErrorDescription(
            List<StrokeAlignmentResult.StrokeAlignmentItem> items,
            List<Integer> missingStrokes,
            List<Integer> extraStrokes) {
        
        StringBuilder sb = new StringBuilder();
        
        if (!missingStrokes.isEmpty()) {
            sb.append("缺少笔画: ");
            for (int i = 0; i < missingStrokes.size(); i++) {
                if (i > 0) sb.append("、");
                sb.append("第").append(missingStrokes.get(i) + 1).append("笔");
            }
            sb.append("；");
        }
        
        if (!extraStrokes.isEmpty()) {
            sb.append("多余笔画: ");
            for (int i = 0; i < extraStrokes.size(); i++) {
                if (i > 0) sb.append("、");
                sb.append("第").append(extraStrokes.get(i) + 1).append("笔");
            }
            sb.append("；");
        }
        
        List<StrokeAlignmentResult.StrokeAlignmentItem> orderErrors = new ArrayList<>();
        List<StrokeAlignmentResult.StrokeAlignmentItem> directionErrors = new ArrayList<>();
        List<StrokeAlignmentResult.StrokeAlignmentItem> positionErrors = new ArrayList<>();
        
        for (StrokeAlignmentResult.StrokeAlignmentItem item : items) {
            if (item.isReversedStroke()) {
                orderErrors.add(item);
            } else if (item.isStrokeOrderError()) {
                orderErrors.add(item);
            } else if (item.isDirectionError()) {
                directionErrors.add(item);
            } else if (item.isPositionError()) {
                positionErrors.add(item);
            }
        }
        
        if (!orderErrors.isEmpty()) {
            sb.append("笔顺问题 ").append(orderErrors.size()).append("处；");
        }
        if (!directionErrors.isEmpty()) {
            sb.append("笔向问题 ").append(directionErrors.size()).append("处；");
        }
        if (!positionErrors.isEmpty()) {
            sb.append("位置问题 ").append(positionErrors.size()).append("处；");
        }
        
        if (sb.length() == 0) {
            sb.append("书写正确");
        }
        
        return sb.toString();
    }
}
