package com.hanzi.coach.algorithm.dtw;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DTWResult {
    
    private double distance;
    
    private double normalizedDistance;
    
    private double similarity;
    
    private List<int[]> path;
    
    private double[][] costMatrix;
    
    public boolean isSimilar(double threshold) {
        return similarity >= threshold;
    }
    
    public int getPathLength() {
        return path == null ? 0 : path.size();
    }
}
