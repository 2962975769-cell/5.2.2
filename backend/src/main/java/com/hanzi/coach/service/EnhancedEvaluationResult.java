package com.hanzi.coach.service;

import com.hanzi.coach.model.StrokeAlignmentResult;
import com.hanzi.coach.model.StrokeFeatureVector;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnhancedEvaluationResult {
    
    private StrokeAlignmentResult alignmentResult;
    
    private List<StrokeFeatureVector> userFeatures;
    
    private double overallConfidence;
    
    private List<DetailedFeedback> detailedFeedbacks;
    
    public boolean hasOrderErrors() {
        return alignmentResult != null && alignmentResult.hasOrderErrors();
    }
    
    public boolean hasDirectionErrors() {
        return alignmentResult != null && alignmentResult.hasDirectionErrors();
    }
    
    public boolean hasMissingStrokes() {
        return alignmentResult != null && alignmentResult.hasMissingStrokes();
    }
    
    public boolean hasExtraStrokes() {
        return alignmentResult != null && alignmentResult.hasExtraStrokes();
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DetailedFeedback {
        
        private int userStrokeIndex;
        
        private int templateStrokeIndex;
        
        private boolean correct;
        
        private String errorType;
        
        private String errorDisplayName;
        
        private String userDirection;
        
        private String expectedDirection;
        
        private double directionSimilarity;
        
        private double positionSimilarity;
        
        private double shapeSimilarity;
        
        private double combinedSimilarity;
        
        private String detailedSuggestion;
        
        private String highlightInstruction;
        
        private HighlightData highlightData;
        
        public String getStrokeNumber() {
            if (userStrokeIndex >= 0) {
                return "第" + (userStrokeIndex + 1) + "笔";
            }
            if (templateStrokeIndex >= 0) {
                return "第" + (templateStrokeIndex + 1) + "笔（缺失）";
            }
            return "未知笔画";
        }
        
        public String getConfidenceLabel() {
            if (combinedSimilarity >= 0.8) return "优秀";
            if (combinedSimilarity >= 0.6) return "良好";
            if (combinedSimilarity >= 0.4) return "及格";
            return "需要改进";
        }
        
        public String getConfidenceColor() {
            if (combinedSimilarity >= 0.8) return "#4CD964";
            if (combinedSimilarity >= 0.6) return "#FF9500";
            if (combinedSimilarity >= 0.4) return "#FF9500";
            return "#FF3B30";
        }
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HighlightData {
        
        private String type;
        
        private int userStrokeIndex;
        
        private int templateStrokeIndex;
        
        private String color;
        
        private String borderStyle;
        
        private String animation;
        
        private String displayText;
        
        public static HighlightData fromInstruction(String instruction) {
            if (instruction == null || instruction.isEmpty()) {
                return null;
            }
            
            HighlightData.HighlightDataBuilder builder = HighlightData.builder();
            String[] parts = instruction.split(";");
            
            for (String part : parts) {
                String[] keyValue = part.split("=");
                if (keyValue.length == 2) {
                    String key = keyValue[0].trim();
                    String value = keyValue[1].trim();
                    
                    switch (key) {
                        case "type":
                            builder.type(value);
                            builder.displayText(getDisplayText(value));
                            builder.color(getHighlightColor(value));
                            builder.animation(getAnimation(value));
                            break;
                        case "stroke":
                        case "userStroke":
                            builder.userStrokeIndex(Integer.parseInt(value));
                            break;
                        case "templateStroke":
                        case "expectedStroke":
                            builder.templateStrokeIndex(Integer.parseInt(value));
                            break;
                    }
                }
            }
            
            return builder.build();
        }
        
        private static String getDisplayText(String type) {
            if (type == null) return "";
            return switch (type) {
                case "correct" -> "✓ 正确";
                case "reversed" -> "⚠ 倒插笔";
                case "order_error" -> "⚠ 笔顺错误";
                case "direction_error" -> "⚠ 笔向错误";
                case "position_error" -> "⚠ 位置偏差";
                case "missing" -> "✕ 缺少笔画";
                case "extra" -> "✕ 多余笔画";
                default -> "?";
            };
        }
        
        private static String getHighlightColor(String type) {
            if (type == null) return "#999999";
            return switch (type) {
                case "correct" -> "#4CD964";
                case "reversed", "order_error" -> "#FF9500";
                case "direction_error", "position_error", "missing", "extra" -> "#FF3B30";
                default -> "#999999";
            };
        }
        
        private static String getAnimation(String type) {
            if (type == null) return "";
            return switch (type) {
                case "correct" -> "pulse";
                case "reversed", "order_error", "direction_error", "position_error" -> "shake";
                case "missing", "extra" -> "blink";
                default -> "";
            };
        }
    }
}
