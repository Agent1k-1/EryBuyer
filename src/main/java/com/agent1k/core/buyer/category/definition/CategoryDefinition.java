package com.agent1k.core.buyer.category.definition;

import com.agent1k.core.buyer.category.progress.level.CategoryLevel;

import java.util.Collections;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;

public final class CategoryDefinition {
    private final String id;
    private final String name;
    private final List<String> menus;
    private final List<String> materials;
    private final NavigableMap<Integer, CategoryLevel> levels;
    private final NavigableMap<Long, CategoryLevel> thresholds;

    public CategoryDefinition(String id, String name, List<String> menus, List<String> materials,
                              NavigableMap<Integer, CategoryLevel> levels) {
        this.id = id;
        this.name = name;
        this.menus = List.copyOf(menus);
        this.materials = List.copyOf(materials);
        this.levels = Collections.unmodifiableNavigableMap(new TreeMap<>(levels));
        TreeMap<Long, CategoryLevel> indexed = new TreeMap<>();
        for (CategoryLevel level : levels.values()) indexed.put(level.getPoints(), level);
        thresholds = Collections.unmodifiableNavigableMap(indexed);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public List<String> getMenus() { return menus; }
    public List<String> getMaterials() { return materials; }
    public int getMaxLevel() { return levels.lastKey(); }

    public CategoryLevel getLevel(long points) {
        return thresholds.floorEntry(Math.max(0, points)).getValue();
    }

    public CategoryLevel getNextLevel(long points) {
        java.util.Map.Entry<Long, CategoryLevel> next = thresholds.higherEntry(Math.max(0, points));
        return next == null ? null : next.getValue();
    }

    public long getRemaining(long points) {
        CategoryLevel next = getNextLevel(points);
        return next == null ? 0 : next.getPoints() - points;
    }

    public int getProgress(long points) {
        CategoryLevel next = getNextLevel(points);
        if (next == null) return 100;
        long start = getLevel(points).getPoints();
        return (int) Math.floor((Math.max(0, points) - start) * 100.0 / (next.getPoints() - start));
    }
}
