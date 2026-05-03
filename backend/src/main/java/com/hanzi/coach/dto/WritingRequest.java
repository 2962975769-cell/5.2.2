package com.hanzi.coach.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WritingRequest {
    
    @NotBlank(message = "汉字不能为空")
    private String character;
    
    @NotEmpty(message = "笔画数据不能为空")
    private List<StrokeData> strokes;
    
    private String userId;
    
    private String deviceId;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StrokeData {
        private List<PointData> points;
        private int strokeIndex;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PointData {
        private double x;
        private double y;
        private long timestamp;
        private double pressure;
        private boolean isLiftPen;
    }
}
