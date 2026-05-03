package com.hanzi.coach.algorithm.dtw;

import com.hanzi.coach.model.Point;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class DynamicTimeWarping {
    
    private static final double INF = Double.POSITIVE_INFINITY;
    
    public DTWResult compute(List<Point> seq1, List<Point> seq2) {
        return compute(seq1, seq2, DistanceType.EUCLIDEAN);
    }
    
    public DTWResult compute(List<Point> seq1, List<Point> seq2, DistanceType distanceType) {
        int n = seq1.size();
        int m = seq2.size();
        
        if (n == 0 || m == 0) {
            return DTWResult.builder()
                    .distance(INF)
                    .similarity(0.0)
                    .path(new ArrayList<>())
                    .build();
        }
        
        double[][] costMatrix = new double[n + 1][m + 1];
        
        for (int i = 0; i <= n; i++) {
            for (int j = 0; j <= m; j++) {
                costMatrix[i][j] = INF;
            }
        }
        costMatrix[0][0] = 0;
        
        double maxDistance = 0.0;
        
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                double cost = calculateDistance(seq1.get(i - 1), seq2.get(j - 1), distanceType);
                maxDistance = Math.max(maxDistance, cost);
                
                costMatrix[i][j] = cost + min(
                        costMatrix[i - 1][j],
                        costMatrix[i][j - 1],
                        costMatrix[i - 1][j - 1]
                );
            }
        }
        
        List<int[]> path = backtrackPath(costMatrix, n, m);
        
        double totalDistance = costMatrix[n][m];
        double normalizedDistance = totalDistance / Math.max(n, m);
        double similarity = calculateSimilarity(normalizedDistance, maxDistance);
        
        return DTWResult.builder()
                .distance(totalDistance)
                .normalizedDistance(normalizedDistance)
                .similarity(similarity)
                .path(path)
                .costMatrix(costMatrix)
                .build();
    }
    
    public DTWResult computeWithWindow(List<Point> seq1, List<Point> seq2, int windowSize) {
        int n = seq1.size();
        int m = seq2.size();
        
        if (n == 0 || m == 0) {
            return DTWResult.builder()
                    .distance(INF)
                    .similarity(0.0)
                    .path(new ArrayList<>())
                    .build();
        }
        
        windowSize = Math.max(windowSize, Math.abs(n - m));
        
        double[][] costMatrix = new double[n + 1][m + 1];
        
        for (int i = 0; i <= n; i++) {
            for (int j = 0; j <= m; j++) {
                costMatrix[i][j] = INF;
            }
        }
        costMatrix[0][0] = 0;
        
        double maxDistance = 0.0;
        
        for (int i = 1; i <= n; i++) {
            int jStart = Math.max(1, i - windowSize);
            int jEnd = Math.min(m, i + windowSize);
            
            for (int j = jStart; j <= jEnd; j++) {
                double cost = calculateDistance(seq1.get(i - 1), seq2.get(j - 1), DistanceType.EUCLIDEAN);
                maxDistance = Math.max(maxDistance, cost);
                
                costMatrix[i][j] = cost + min(
                        costMatrix[i - 1][j],
                        costMatrix[i][j - 1],
                        costMatrix[i - 1][j - 1]
                );
            }
        }
        
        List<int[]> path = backtrackPath(costMatrix, n, m);
        
        double totalDistance = costMatrix[n][m];
        double normalizedDistance = totalDistance / Math.max(n, m);
        double similarity = calculateSimilarity(normalizedDistance, maxDistance);
        
        return DTWResult.builder()
                .distance(totalDistance)
                .normalizedDistance(normalizedDistance)
                .similarity(similarity)
                .path(path)
                .costMatrix(costMatrix)
                .build();
    }
    
    private double calculateDistance(Point p1, Point p2, DistanceType type) {
        return switch (type) {
            case EUCLIDEAN -> p1.distanceTo(p2);
            case MANHATTAN -> p1.manhattanDistanceTo(p2);
            case WEIGHTED -> {
                double dist = p1.distanceTo(p2);
                double timeFactor = Math.abs(p1.getTimestamp() - p2.getTimestamp()) / 1000.0;
                yield dist + timeFactor * 0.1;
            }
        };
    }
    
    private double min(double a, double b, double c) {
        return Math.min(a, Math.min(b, c));
    }
    
    private List<int[]> backtrackPath(double[][] costMatrix, int n, int m) {
        List<int[]> path = new ArrayList<>();
        int i = n;
        int j = m;
        
        path.add(new int[]{i - 1, j - 1});
        
        while (i > 1 || j > 1) {
            if (i == 1) {
                j--;
            } else if (j == 1) {
                i--;
            } else {
                double prevUp = costMatrix[i - 1][j];
                double prevLeft = costMatrix[i][j - 1];
                double prevDiag = costMatrix[i - 1][j - 1];
                
                if (prevDiag <= prevUp && prevDiag <= prevLeft) {
                    i--;
                    j--;
                } else if (prevUp <= prevLeft) {
                    i--;
                } else {
                    j--;
                }
            }
            
            if (i > 0 && j > 0) {
                path.add(0, new int[]{i - 1, j - 1});
            }
        }
        
        return path;
    }
    
    private double calculateSimilarity(double normalizedDistance, double maxDistance) {
        if (maxDistance == 0) {
            return normalizedDistance == 0 ? 1.0 : 0.0;
        }
        
        double ratio = normalizedDistance / maxDistance;
        return Math.max(0, Math.min(1, 1.0 - ratio * 0.5));
    }
    
    public double computeStrokeSimilarity(List<Point> stroke1, List<Point> stroke2) {
        if (stroke1.size() < 2 || stroke2.size() < 2) {
            return 0.0;
        }
        
        List<Point> normalized1 = normalizeStroke(stroke1);
        List<Point> normalized2 = normalizeStroke(stroke2);
        
        DTWResult result = compute(normalized1, normalized2);
        return result.getSimilarity();
    }
    
    private List<Point> normalizeStroke(List<Point> stroke) {
        if (stroke.isEmpty()) {
            return stroke;
        }
        
        double minX = Double.MAX_VALUE, maxX = Double.MIN_VALUE;
        double minY = Double.MAX_VALUE, maxY = Double.MIN_VALUE;
        
        for (Point p : stroke) {
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minY = Math.min(minY, p.getY());
            maxY = Math.max(maxY, p.getY());
        }
        
        double rangeX = maxX - minX;
        double rangeY = maxY - minY;
        double scale = Math.max(rangeX, rangeY);
        
        if (scale == 0) {
            return stroke;
        }
        
        List<Point> normalized = new ArrayList<>();
        for (Point p : stroke) {
            normalized.add(Point.builder()
                    .x((p.getX() - minX) / scale)
                    .y((p.getY() - minY) / scale)
                    .timestamp(p.getTimestamp())
                    .pressure(p.getPressure())
                    .build());
        }
        
        return normalized;
    }
    
    public enum DistanceType {
        EUCLIDEAN,
        MANHATTAN,
        WEIGHTED
    }
}
