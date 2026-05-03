package com.hanzi.coach.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StrokeFeatureVector {
    
    private StrokeDirection direction;
    
    private double directionAngle;
    
    private double normalizedDx;
    private double normalizedDy;
    
    private double normalizedStartX;
    private double normalizedStartY;
    private double normalizedEndX;
    private double normalizedEndY;
    
    private double centroidX;
    private double centroidY;
    
    private double strokeLength;
    
    private double curvatureMean;
    private double curvatureStd;
    private double curvatureMax;
    
    private double speedMean;
    private double speedStd;
    
    private double aspectRatio;
    
    private List<Double> directionChanges;
    
    public double[] toArray() {
        return new double[] {
            normalizedDx,
            normalizedDy,
            normalizedStartX,
            normalizedStartY,
            normalizedEndX,
            normalizedEndY,
            centroidX,
            centroidY,
            strokeLength,
            curvatureMean,
            curvatureStd,
            curvatureMax,
            speedMean,
            speedStd,
            aspectRatio,
            directionAngle / 180.0
        };
    }
    
    public double similarityTo(StrokeFeatureVector other) {
        double directionSim = this.direction.similarityTo(other.direction);
        
        double positionSim = 1.0 - Math.sqrt(
            Math.pow(this.normalizedDx - other.normalizedDx, 2) +
            Math.pow(this.normalizedDy - other.normalizedDy, 2) +
            Math.pow(this.centroidX - other.centroidX, 2) +
            Math.pow(this.centroidY - other.centroidY, 2)
        ) / 2.0;
        positionSim = Math.max(0.0, Math.min(1.0, positionSim));
        
        double curvatureSim = 1.0 - Math.abs(this.curvatureMean - other.curvatureMean);
        curvatureSim = Math.max(0.0, Math.min(1.0, curvatureSim));
        
        double lengthRatio = Math.min(this.strokeLength, other.strokeLength) 
                           / Math.max(this.strokeLength, other.strokeLength);
        
        return directionSim * 0.4 + positionSim * 0.3 + curvatureSim * 0.15 + lengthRatio * 0.15;
    }
    
    public static StrokeFeatureVector fromStroke(Stroke stroke, double canvasWidth, double canvasHeight) {
        if (stroke == null || stroke.getPoints() == null || stroke.getPoints().size() < 2) {
            return StrokeFeatureVector.builder()
                    .direction(StrokeDirection.UNKNOWN)
                    .directionAngle(0.0)
                    .normalizedDx(0.0)
                    .normalizedDy(0.0)
                    .normalizedStartX(0.0)
                    .normalizedStartY(0.0)
                    .normalizedEndX(0.0)
                    .normalizedEndY(0.0)
                    .centroidX(0.0)
                    .centroidY(0.0)
                    .strokeLength(0.0)
                    .curvatureMean(0.0)
                    .curvatureStd(0.0)
                    .curvatureMax(0.0)
                    .speedMean(0.0)
                    .speedStd(0.0)
                    .aspectRatio(1.0)
                    .build();
        }
        
        List<Point> points = stroke.getPoints();
        
        double scale = Math.max(canvasWidth, canvasHeight);
        if (scale == 0) scale = 1.0;
        
        double minX = Double.MAX_VALUE, maxX = Double.MIN_VALUE;
        double minY = Double.MAX_VALUE, maxY = Double.MIN_VALUE;
        
        for (Point p : points) {
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minY = Math.min(minY, p.getY());
            maxY = Math.max(maxY, p.getY());
        }
        
        double startX = stroke.getStartX() != null ? stroke.getStartX() : points.get(0).getX();
        double startY = stroke.getStartY() != null ? stroke.getStartY() : points.get(0).getY();
        double endX = stroke.getEndX() != null ? stroke.getEndX() : points.get(points.size() - 1).getX();
        double endY = stroke.getEndY() != null ? stroke.getEndY() : points.get(points.size() - 1).getY();
        
        double normalizedStartX = (startX - minX) / scale;
        double normalizedStartY = (startY - minY) / scale;
        double normalizedEndX = (endX - minX) / scale;
        double normalizedEndY = (endY - minY) / scale;
        
        double dx = endX - startX;
        double dy = endY - startY;
        double magnitude = Math.sqrt(dx * dx + dy * dy);
        double normalizedDx = magnitude > 0 ? dx / magnitude : 0.0;
        double normalizedDy = magnitude > 0 ? dy / magnitude : 0.0;
        
        double directionAngle = Math.atan2(dy, dx) * 180 / Math.PI;
        
        Point centroid = stroke.getCentroid();
        double centroidX = centroid != null ? (centroid.getX() - minX) / scale : 0.5;
        double centroidY = centroid != null ? (centroid.getY() - minY) / scale : 0.5;
        
        double strokeLength = stroke.getTotalLength();
        
        double[] curvatures = calculateCurvatures(points);
        double curvatureMean = calculateMean(curvatures);
        double curvatureStd = calculateStd(curvatures, curvatureMean);
        double curvatureMax = calculateMax(curvatures);
        
        double[] speeds = calculateSpeeds(points);
        double speedMean = calculateMean(speeds);
        double speedStd = calculateStd(speeds, speedMean);
        
        double width = maxX - minX;
        double height = maxY - minY;
        double aspectRatio = height > 0 ? width / height : 1.0;
        
        List<Double> directionChanges = calculateDirectionChanges(points);
        
        return StrokeFeatureVector.builder()
                .direction(stroke.getDirection())
                .directionAngle(directionAngle)
                .normalizedDx(normalizedDx)
                .normalizedDy(normalizedDy)
                .normalizedStartX(normalizedStartX)
                .normalizedStartY(normalizedStartY)
                .normalizedEndX(normalizedEndX)
                .normalizedEndY(normalizedEndY)
                .centroidX(centroidX)
                .centroidY(centroidY)
                .strokeLength(strokeLength)
                .curvatureMean(curvatureMean)
                .curvatureStd(curvatureStd)
                .curvatureMax(curvatureMax)
                .speedMean(speedMean)
                .speedStd(speedStd)
                .aspectRatio(aspectRatio)
                .directionChanges(directionChanges)
                .build();
    }
    
    private static double[] calculateCurvatures(List<Point> points) {
        int n = points.size();
        if (n < 3) {
            return new double[]{0.0};
        }
        
        double[] curvatures = new double[n - 2];
        
        for (int i = 1; i < n - 1; i++) {
            Point p0 = points.get(i - 1);
            Point p1 = points.get(i);
            Point p2 = points.get(i + 1);
            
            double dx1 = p1.getX() - p0.getX();
            double dy1 = p1.getY() - p0.getY();
            double dx2 = p2.getX() - p1.getX();
            double dy2 = p2.getY() - p1.getY();
            
            double cross = dx1 * dy2 - dy1 * dx2;
            double dot = dx1 * dx2 + dy1 * dy2;
            
            double angle = Math.atan2(cross, dot);
            curvatures[i - 1] = Math.abs(angle) / Math.PI;
        }
        
        return curvatures;
    }
    
    private static double[] calculateSpeeds(List<Point> points) {
        int n = points.size();
        if (n < 2) {
            return new double[]{0.0};
        }
        
        double[] speeds = new double[n - 1];
        
        for (int i = 1; i < n; i++) {
            Point p0 = points.get(i - 1);
            Point p1 = points.get(i);
            
            double distance = p0.distanceTo(p1);
            long timeDiff = p1.getTimestamp() - p0.getTimestamp();
            
            if (timeDiff > 0) {
                speeds[i - 1] = distance / timeDiff;
            } else {
                speeds[i - 1] = 0.0;
            }
        }
        
        return speeds;
    }
    
    private static List<Double> calculateDirectionChanges(List<Point> points) {
        List<Double> changes = new java.util.ArrayList<>();
        
        for (int i = 2; i < points.size(); i++) {
            Point p0 = points.get(i - 2);
            Point p1 = points.get(i - 1);
            Point p2 = points.get(i);
            
            double angle1 = Math.atan2(p1.getY() - p0.getY(), p1.getX() - p0.getX());
            double angle2 = Math.atan2(p2.getY() - p1.getY(), p2.getX() - p1.getX());
            
            double change = Math.abs(angle2 - angle1);
            if (change > Math.PI) {
                change = 2 * Math.PI - change;
            }
            
            changes.add(change / Math.PI);
        }
        
        return changes;
    }
    
    private static double calculateMean(double[] values) {
        if (values.length == 0) return 0.0;
        
        double sum = 0.0;
        for (double v : values) {
            sum += v;
        }
        return sum / values.length;
    }
    
    private static double calculateStd(double[] values, double mean) {
        if (values.length <= 1) return 0.0;
        
        double sum = 0.0;
        for (double v : values) {
            double diff = v - mean;
            sum += diff * diff;
        }
        return Math.sqrt(sum / (values.length - 1));
    }
    
    private static double calculateMax(double[] values) {
        if (values.length == 0) return 0.0;
        
        double max = Double.MIN_VALUE;
        for (double v : values) {
            max = Math.max(max, v);
        }
        return max;
    }
}
