package com.agent1k.core.gui.button;

import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ButtonConfig {

    private final Integer customModelData;
    private final String id;
    private final int slot;
    private final Material material;
    private final String materialStr;
    private final String name;
    private final List<String> lore;
    private final Map<ClickType, List<String>> actions;
    private final double priceX1;
    private final double priceX64;
    private final int pointsX1;
    private final int tokensX1;

    public ButtonConfig(@NotNull String id,
                        int slot,
                        @NotNull Material material,
                        @Nullable String materialStr,
                        @Nullable String name,
                        @Nullable List<String> lore,
                        @Nullable Map<ClickType, List<String>> actions,
                        double priceX1,
                        double priceX64,
                        int pointsX1,
                        int tokensX1) {
        this(id, slot, material, materialStr, name, lore, actions,
                priceX1, priceX64, pointsX1, tokensX1, null);
    }

    public ButtonConfig(@NotNull String id, int slot, @NotNull Material material,
                        @Nullable String materialStr, @Nullable String name,
                        @Nullable List<String> lore, @Nullable Map<ClickType, List<String>> actions,
                        double priceX1, double priceX64, int pointsX1, int tokensX1,
                        @Nullable Integer customModelData) {
        this.customModelData = customModelData == null || customModelData == 0 ? null : customModelData;
        this.id = Objects.requireNonNull(id);
        this.slot = slot;
        this.material = Objects.requireNonNull(material);
        this.materialStr = materialStr;
        this.name = name == null ? "" : name;
        this.lore = lore == null ? Collections.emptyList() : lore;
        this.actions = actions == null ? Collections.emptyMap() : actions;
        this.priceX1 = priceX1;
        this.priceX64 = priceX64;
        this.pointsX1 = pointsX1;
        this.tokensX1 = tokensX1;
    }

    @Nullable
    public Integer getCustomModelData() {
        return customModelData;
    }

    @NotNull
    public String getId() {
        return id;
    }

    public int getSlot() {
        return slot;
    }

    @NotNull
    public Material getMaterial() {
        return material;
    }

    @Nullable
    public String getMaterialStr() {
        return materialStr;
    }

    @NotNull
    public String getName() {
        return name;
    }

    @NotNull
    public List<String> getLore() {
        return lore;
    }

    @NotNull
    public Map<ClickType, List<String>> getActions() {
        return actions;
    }

    public double getPriceX1() {
        return priceX1;
    }

    public double getPriceX64() {
        return priceX64;
    }

    public int getPointsX1() {
        return pointsX1;
    }

    public int getTokensX1() {
        return tokensX1;
    }

    public boolean hasAction(@NotNull String fragment) {
        return actions.values().stream().flatMap(List::stream).anyMatch(a -> a != null && a.contains(fragment));
    }

}
