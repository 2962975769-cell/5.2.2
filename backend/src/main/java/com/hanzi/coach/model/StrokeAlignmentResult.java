package com.hanzi.coach.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StrokeAlignmentResult {
    
    private boolean overallCorrect;
    
    private List<StrokeAlignmentItem> items;
    
    private List<Integer> userToTemplateMapping;
    
    private List<Integer> templateToUserMapping;
    
    private List<Integer> missingStrokeIndices;
    
    private List<Integer> extraStrokeIndices;
    
    private double overallSimilarity;
    
    private String overallErrorDescription;
    
    public static StrokeAlignmentResult empty() {
        return StrokeAlignmentResult.builder()
                .overallCorrect(true)
                .items(new ArrayList<>())
                .userToTemplateMapping(new ArrayList<>())
                .templateToUserMapping(new ArrayList<>())
                .missingStrokeIndices(new ArrayList<>())
                .extraStrokeIndices(new ArrayList<>())
                .overallSimilarity(1.0)
                .build();
    }
    
    public boolean hasOrderErrors() {
        if (items == null) return false;
        return items.stream().anyMatch(item -> 
            item.getErrorType() == AlignmentErrorType.STROKE_ORDER_ERROR ||
            item.getErrorType() == AlignmentErrorType.REVERSED_STROKE
        );
    }
    
    public boolean hasDirectionErrors() {
        if (items == null) return false;
        return items.stream().anyMatch(item -> 
            item.getErrorType() == AlignmentErrorType.DIRECTION_ERROR
        );
    }
    
    public boolean hasMissingStrokes() {
        return missingStrokeIndices != null && !missingStrokeIndices.isEmpty();
    }
    
    public boolean hasExtraStrokes() {
        return extraStrokeIndices != null && !extraStrokeIndices.isEmpty();
    }
    
    public List<StrokeAlignmentItem> getItemsWithErrors() {
        if (items == null) return new ArrayList<>();
        List<StrokeAlignmentItem> errors = new ArrayList<>();
        for (StrokeAlignmentItem item : items) {
            if (!item.isCorrect()) {
                errors.add(item);
            }
        }
        return errors;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StrokeAlignmentItem {
        
        private int userStrokeIndex;
        
        private int templateStrokeIndex;
        
        private boolean correct;
        
        private AlignmentErrorType errorType;
        
        private StrokeDirection userDirection;
        
        private StrokeDirection expectedDirection;
        
        private double directionSimilarity;
        
        private double shapeSimilarity;
        
        private double positionSimilarity;
        
        private double combinedSimilarity;
        
        private String detailedSuggestion;
        
        private String highlightInstruction;
        
        public boolean isReversedStroke() {
            return errorType == AlignmentErrorType.REVERSED_STROKE;
        }
        
        public boolean isStrokeOrderError() {
            return errorType == AlignmentErrorType.STROKE_ORDER_ERROR;
        }
        
        public boolean isDirectionError() {
            return errorType == AlignmentErrorType.DIRECTION_ERROR;
        }
        
        public boolean isPositionError() {
            return errorType == AlignmentErrorType.POSITION_ERROR;
        }
        
        public String getErrorDescription() {
            if (correct) return "书写正确";
            if (errorType == null) return "未知错误";
            return errorType.getDescription();
        }
    }
    
    public enum AlignmentErrorType {
        CORRECT("正确", "该笔书写正确"),
        STROKE_ORDER_ERROR("笔顺错误", "笔画书写顺序不正确"),
        REVERSED_STROKE("倒插笔", "应先写的笔画后写了"),
        DIRECTION_ERROR("笔向错误", "笔画书写方向与标准不符"),
        POSITION_ERROR("位置偏差", "笔画位置或形状有偏差"),
        CONNECTED_STROKE("连笔异常", "检测到多笔连写"),
        MISSING_STROKE("缺少笔画", "缺少标准笔画"),
        EXTRA_STROKE("多余笔画", "多写了笔画"),
        UNKNOWN("未知错误", "无法识别的错误类型");
        
        private final String displayName;
        private final String description;
        
        AlignmentErrorType(String displayName, String description) {
            this.displayName = displayName;
            this.description = description;
        }
        
        public String getDisplayName() {
            return displayName;
        }
        
        public String getDescription() {
            return description;
        }
        
        public static AlignmentErrorType fromWritingErrorType(WritingResponse.ErrorType errorType) {
            if (errorType == null) return UNKNOWN;
            return switch (errorType) {
                case CORRECT -> CORRECT;
                case STROKE_ORDER_ERROR -> STROKE_ORDER_ERROR;
                case REVERSED_STROKE -> REVERSED_STROKE;
                case DIRECTION_ERROR -> DIRECTION_ERROR;
                case POSITION_ERROR -> POSITION_ERROR;
                case CONNECTED_STROKE -> CONNECTED_STROKE;
                default -> UNKNOWN;
            };
        }
    }
}
