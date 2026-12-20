package com.agent1k.core.buyer.category.progress;

import java.util.UUID;

public final class PlayerCategoryProgress {
    private final UUID uuid;
    private final String categoryId;
    private final long points;

    public PlayerCategoryProgress(UUID uuid, String categoryId, long points) {
        this.uuid = uuid;
        this.categoryId = categoryId;
        this.points = Math.max(0, points);
    }

    public UUID getUuid() { return uuid; }
    public String getCategoryId() { return categoryId; }
    public long getPoints() { return points; }
}
