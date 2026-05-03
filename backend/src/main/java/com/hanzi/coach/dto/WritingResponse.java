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
    private List<StrokeDirection> standardOrder;
    private List<StrokeDirection> userOrder;
    
    private List<DemonstrationPoint> demonstration;
    
    private String message;
    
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
    
    public enum ErrorType {
        CORRECT("正确"),
        STROKE_ORDER_ERROR("笔顺错误"),
        REVERSED_STROKE("倒插笔"),
        DIRECTION_ERROR("笔向错误"),
        CONNECTED_STROKE("连笔异常"),
        POSITION_ERROR("位置偏差"),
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
}
