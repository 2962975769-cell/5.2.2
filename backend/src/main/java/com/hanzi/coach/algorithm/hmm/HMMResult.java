package com.hanzi.coach.algorithm.hmm;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HMMResult {
    
    private double logProbability;
    
    private double confidence;
    
    private List<Integer> mostLikelyStates;
    
    public boolean isHighConfidence(double threshold) {
        return confidence >= threshold;
    }
    
    public boolean isLowConfidence(double threshold) {
        return confidence < threshold;
    }
    
    public int getStateCount() {
        return mostLikelyStates == null ? 0 : mostLikelyStates.size();
    }
}
