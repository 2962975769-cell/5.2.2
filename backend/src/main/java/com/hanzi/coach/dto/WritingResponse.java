package com.hanzi.coach.dto;

import com.hanzi.coach.model.StrokeDirection;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WritingResponse {
    
    private String character;
    private boolean success;
    private double overallConfidence;
    private boolean needsReview;
    
    private List<StrokeFeedback> feedbacks;
    private List<EnhancedStrokeFeedback> enhancedFeedbacks;
    
    private List<StrokeDirection> standardOrder;
    private List<StrokeDirection> userOrder;
    
    private List<DemonstrationPoint> demonstration;
    private DemonstrationData demonstrationData;
    
    private String message;
    private String overallErrorDescription;
    
    private HighlightSummary highlightSummary;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StrokeFeedback {
        private int strokeIndex;
        private boolean correct;
        private ErrorType errorType;
        private double confidence;
        private StrokeDirection expectedDirection;
        private StrokeDirection actualDirection;
        private String suggestion;
        private double similarityScore;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EnhancedStrokeFeedback {
        private int userStrokeIndex;
        private int templateStrokeIndex;
        private boolean correct;
        
        private String errorType;
        private String errorDisplayName;
        private String errorDescription;
        
        private String userDirection;
        private String expectedDirection;
        
        private double directionSimilarity;
        private double positionSimilarity;
        private double shapeSimilarity;
        private double combinedSimilarity;
        
        private String detailedSuggestion;
        private String strokeNumber;
        private String confidenceLabel;
        private String confidenceColor;
        
        private HighlightData highlightData;
    }
    
    public enum ErrorType {
        CORRECT("正确"),
        STROKE_ORDER_ERROR("笔顺错误"),
        REVERSED_STROKE("倒插笔"),
        DIRECTION_ERROR("笔向错误"),
        CONNECTED_STROKE("连笔异常"),
        POSITION_ERROR("位置偏差"),
        MISSING_STROKE("缺少笔画"),
        EXTRA_STROKE("多余笔画"),
        UNKNOWN("未知错误");
        
        private final String description;
        
        ErrorType(String description) {
            this.description = description;
        }
        
        public String getDescription() {
            return description;
        }
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DemonstrationPoint {
        private double x;
        private double y;
        private int strokeIndex;
        private double timestamp;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DemonstrationData {
        private List<StrokePath> strokes;
        private int totalStrokes;
        private String character;
        
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class StrokePath {
            private int strokeIndex;
            private List<PointData> points;
            private String direction;
            private double duration;
        }
        
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class PointData {
            private double x;
            private double y;
            private double timestamp;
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
        private String animation;
        private String displayText;
        private int displayOrder;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HighlightSummary {
        private List<HighlightData> allHighlights;
        private List<HighlightData> correctHighlights;
        private List<HighlightData> errorHighlights;
        private List<HighlightData> missingHighlights;
        private List<HighlightData> extraHighlights;
        
        private boolean hasOrderErrors;
        private boolean hasDirectionErrors;
        private boolean hasPositionErrors;
        private boolean hasMissingStrokes;
        private boolean hasExtraStrokes;
    }
}
