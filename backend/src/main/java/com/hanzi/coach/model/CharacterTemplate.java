package com.hanzi.coach.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "character_templates")
public class CharacterTemplate {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String character;
    
    private int totalStrokes;
    
    @Column(length = 2000)
    private String strokeOrder;
    
    @Column(length = 4000)
    private String templateData;
    
    @ElementCollection
    @CollectionTable(name = "template_stroke_directions")
    private List<StrokeDirection> standardDirections;
    
    @ElementCollection
    @CollectionTable(name = "template_stroke_sequences")
    private List<Integer> strokeSequence;
    
    private LocalDateTime createdAt;
    
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public List<List<Point>> getTemplateStrokes() {
        if (templateData == null || templateData.isEmpty()) {
            return new ArrayList<>();
        }
        return parseTemplateData(templateData);
    }
    
    private List<List<Point>> parseTemplateData(String data) {
        List<List<Point>> strokes = new ArrayList<>();
        String[] strokeStrs = data.split(";");
        
        for (String strokeStr : strokeStrs) {
            if (strokeStr.trim().isEmpty()) continue;
            
            List<Point> points = new ArrayList<>();
            String[] pointStrs = strokeStr.split("\\|");
            
            for (String pointStr : pointStrs) {
                if (pointStr.trim().isEmpty()) continue;
                String[] coords = pointStr.split(",");
                if (coords.length >= 2) {
                    points.add(Point.builder()
                            .x(Double.parseDouble(coords[0]))
                            .y(Double.parseDouble(coords[1]))
                            .timestamp(coords.length > 2 ? Long.parseLong(coords[2]) : 0)
                            .build());
                }
            }
            
            if (!points.isEmpty()) {
                strokes.add(points);
            }
        }
        
        return strokes;
    }
    
    public void setTemplateStrokes(List<List<Point>> strokes) {
        StringBuilder sb = new StringBuilder();
        for (List<Point> stroke : strokes) {
            for (int i = 0; i < stroke.size(); i++) {
                Point p = stroke.get(i);
                if (i > 0) sb.append("|");
                sb.append(p.getX()).append(",").append(p.getY()).append(",").append(p.getTimestamp());
            }
            sb.append(";");
        }
        this.templateData = sb.toString();
    }
}
