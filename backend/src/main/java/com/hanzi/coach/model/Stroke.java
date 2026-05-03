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
public class Stroke {
    
    private int strokeIndex;
    
    private List<Point> points;
    
    private StrokeDirection direction;
    
    private Double startX;
    private Double startY;
    private Double endX;
    private Double endY;
    
    private long duration;
    
    private StrokeFeatureVector features;
    
    private Double minX;
    private Double minY;
    private Double maxX;
    private Double maxY;
    
    public void calculateFeatures() {
        if (points == null || points.isEmpty()) {
            return;
        }
        
        Point first = points.get(0);
        Point last = points.get(points.size() - 1);
        
        this.startX = first.getX();
        this.startY = first.getY();
        this.endX = last.getX();
        this.endY = last.getY();
        
        this.duration = last.getTimestamp() - first.getTimestamp();
        
        this.direction = calculateDirection();
        
        calculateBoundingBox();
    }
    
    public void calculateAllFeatures(double canvasWidth, double canvasHeight) {
        calculateFeatures();
        this.features = StrokeFeatureVector.fromStroke(this, canvasWidth, canvasHeight);
    }
    
    private void calculateBoundingBox() {
        if (points == null || points.isEmpty()) {
            return;
        }
        
        minX = Double.MAX_VALUE;
        maxX = Double.MIN_VALUE;
        minY = Double.MAX_VALUE;
        maxY = Double.MIN_VALUE;
        
        for (Point p : points) {
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minY = Math.min(minY, p.getY());
            maxY = Math.max(maxY, p.getY());
        }
    }
    
    private StrokeDirection calculateDirection() {
        if (points.size() < 2) {
            return StrokeDirection.UNKNOWN;
        }
        
        double dx = endX - startX;
        double dy = endY - startY;
        
        if (Math.abs(dx) < 10 && Math.abs(dy) < 10) {
            return StrokeDirection.DOT;
        }
        
        double angle = Math.atan2(dy, dx) * 180 / Math.PI;
        
        if (angle >= -22.5 && angle < 22.5) {
            return StrokeDirection.HORIZONTAL_RIGHT;
        } else if (angle >= 22.5 && angle < 67.5) {
            return StrokeDirection.DIAGONAL_DOWN_RIGHT;
        } else if (angle >= 67.5 && angle < 112.5) {
            return StrokeDirection.VERTICAL_DOWN;
        } else if (angle >= 112.5 && angle < 157.5) {
            return StrokeDirection.DIAGONAL_DOWN_LEFT;
        } else if (angle >= 157.5 || angle < -157.5) {
            return StrokeDirection.HORIZONTAL_LEFT;
        } else if (angle >= -157.5 && angle < -112.5) {
            return StrokeDirection.DIAGONAL_UP_LEFT;
        } else if (angle >= -112.5 && angle < -67.5) {
            return StrokeDirection.VERTICAL_UP;
        } else {
            return StrokeDirection.DIAGONAL_UP_RIGHT;
        }
    }
    
    public double getTotalLength() {
        if (points == null || points.size() < 2) {
            return 0.0;
        }
        
        double length = 0.0;
        for (int i = 1; i < points.size(); i++) {
            length += points.get(i - 1).distanceTo(points.get(i));
        }
        return length;
    }
    
    public Point getCentroid() {
        if (points == null || points.isEmpty()) {
            return null;
        }
        
        double sumX = 0.0, sumY = 0.0;
        for (Point p : points) {
            sumX += p.getX();
            sumY += p.getY();
        }
        
        return Point.builder()
                .x(sumX / points.size())
                .y(sumY / points.size())
                .build();
    }
    
    public double getDirectionAngle() {
        if (startX == null || startY == null || endX == null || endY == null) {
            return 0.0;
        }
        double dx = endX - startX;
        double dy = endY - startY;
        return Math.atan2(dy, dx) * 180 / Math.PI;
    }
    
    public List<Double> getSegmentDirections() {
        List<Double> directions = new ArrayList<>();
        if (points == null || points.size() < 2) {
            return directions;
        }
        
        for (int i = 1; i < points.size(); i++) {
            Point p0 = points.get(i - 1);
            Point p1 = points.get(i);
            double angle = Math.atan2(p1.getY() - p0.getY(), p1.getX() - p0.getX());
            directions.add(angle);
        }
        
        return directions;
    }
    
    public double getWidth() {
        if (maxX == null || minX == null) return 0.0;
        return maxX - minX;
    }
    
    public double getHeight() {
        if (maxY == null || minY == null) return 0.0;
        return maxY - minY;
    }
    
    public double getAspectRatio() {
        double width = getWidth();
        double height = getHeight();
        if (height == 0) return 1.0;
        return width / height;
    }
    
    public double getAverageSpeed() {
        if (points == null || points.size() < 2 || duration == 0) {
            return 0.0;
        }
        return getTotalLength() / duration;
    }
}
