package com.hanzi.coach.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "low_confidence_samples", indexes = {
        @Index(name = "idx_confidence", columnList = "confidence"),
        @Index(name = "idx_status", columnList = "status"),
        @Index(name = "idx_character", columnList = "character")
})
public class LowConfidenceSample {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String character;
    
    @Column(nullable = false)
    private Double confidence;
    
    @Column(length = 5000)
    private String strokeData;
    
    @Column(length = 2000)
    private String feedbackSummary;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SampleStatus status;
    
    private String userId;
    
    private String deviceId;
    
    @Column(length = 2000)
    private String teacherComment;
    
    private String correctedStrokeOrder;
    
    @Column(length = 2000)
    private String correctedStrokeData;
    
    private LocalDateTime submittedAt;
    
    private LocalDateTime reviewedAt;
    
    private String reviewedBy;
    
    private boolean usedForTraining;
    
    private LocalDateTime usedAt;
    
    @PrePersist
    protected void onCreate() {
        submittedAt = LocalDateTime.now();
        if (status == null) {
            status = SampleStatus.PENDING;
        }
        usedForTraining = false;
    }
    
    public enum SampleStatus {
        PENDING("待审核"),
        REVIEWED("已审核"),
        REJECTED("已拒绝"),
        USED_FOR_TRAINING("已用于训练");
        
        private final String description;
        
        SampleStatus(String description) {
            this.description = description;
        }
        
        public String getDescription() {
            return description;
        }
    }
}
