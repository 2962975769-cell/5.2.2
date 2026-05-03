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
public class Stroke {
    
    private int strokeIndex;
    
    private List<Point> points;
    
    private StrokeDirection direction;
    
    private Double startX;
    private Double startY;
    private Double endX;
    private Double endY;
    
    private long duration;
    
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
}
