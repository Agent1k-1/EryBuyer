package com.agent1k.core.buyer.category.progress.level;

public final class CategoryLevel {
    private final int level;
    private final long points;
    private final double multiplier;

    public CategoryLevel(int level, long points, double multiplier) {
        this.level = level;
        this.points = points;
        this.multiplier = multiplier;
    }

    public int getLevel() {
        return level;
    }

    public long getPoints() {
        return points;
    }

    public double getMultiplier() {
        return multiplier;
    }
}
