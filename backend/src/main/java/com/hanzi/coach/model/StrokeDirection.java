package com.hanzi.coach.model;

public enum StrokeDirection {
    
    HORIZONTAL_RIGHT("横-右"),
    HORIZONTAL_LEFT("横-左"),
    VERTICAL_DOWN("竖-下"),
    VERTICAL_UP("竖-上"),
    DIAGONAL_DOWN_RIGHT("撇"),
    DIAGONAL_DOWN_LEFT("捺"),
    DIAGONAL_UP_RIGHT("提"),
    DIAGONAL_UP_LEFT("折"),
    DOT("点"),
    UNKNOWN("未知");
    
    private final String description;
    
    StrokeDirection(String description) {
        this.description = description;
    }
    
    public String getDescription() {
        return description;
    }
    
    public double similarityTo(StrokeDirection other) {
        if (this == other) {
            return 1.0;
        }
        
        return switch (this) {
            case HORIZONTAL_RIGHT -> other == HORIZONTAL_LEFT ? 0.3 : 0.0;
            case HORIZONTAL_LEFT -> other == HORIZONTAL_RIGHT ? 0.3 : 0.0;
            case VERTICAL_DOWN -> other == VERTICAL_UP ? 0.3 : 0.0;
            case VERTICAL_UP -> other == VERTICAL_DOWN ? 0.3 : 0.0;
            case DIAGONAL_DOWN_RIGHT -> switch (other) {
                case DIAGONAL_DOWN_LEFT, DIAGONAL_UP_RIGHT -> 0.4;
                default -> 0.0;
            };
            case DIAGONAL_DOWN_LEFT -> switch (other) {
                case DIAGONAL_DOWN_RIGHT, DIAGONAL_UP_LEFT -> 0.4;
                default -> 0.0;
            };
            case DIAGONAL_UP_RIGHT -> switch (other) {
                case DIAGONAL_DOWN_RIGHT, DIAGONAL_UP_LEFT -> 0.4;
                default -> 0.0;
            };
            case DIAGONAL_UP_LEFT -> switch (other) {
                case DIAGONAL_DOWN_LEFT, DIAGONAL_UP_RIGHT -> 0.4;
                default -> 0.0;
            };
            default -> 0.0;
        };
    }
}
