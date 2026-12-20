package com.agent1k.core.gui.panel;

import com.agent1k.core.utils.HexUtils;
import com.agent1k.core.utils.head.MaterialHeadParser;
import com.agent1k.core.utils.head.ParsedMaterial;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class PanelLoader {

    private PanelLoader() {
    }

    @NotNull
    public static List<PanelConfig> load(@NotNull FileConfiguration cfg) {
        List<PanelConfig> panels = new ArrayList<>();

        for (Map<?, ?> values : cfg.getMapList("panels")) {
            PanelConfig panel = parse(values);
            if (panel != null) panels.add(panel);
        }

        return panels;
    }

    @Nullable
    private static PanelConfig parse(Map<?, ?> values) {
        if (!(values.get("material") instanceof String)) return null;
        if (!(values.get("slots") instanceof List<?>)) return null;

        ParsedMaterial material = MaterialHeadParser.parse(
                (String) values.get("material")
        );
        if (material == null) return null;

        Object name = values.get("name");

        return new PanelConfig(
                material.getMaterial(),
                material.getHeadTextureBase64(),
                name instanceof String ? HexUtils.colorize((String) name) : null,
                readLore(values.get("lore")),
                readSlots((List<?>) values.get("slots"))
        );
    }

    private static List<String> readLore(Object value) {
        List<String> lore = new ArrayList<>();

        if (value instanceof List<?>) {
            for (Object line : (List<?>) value) {
                if (line == null) continue;

                String text = line.toString();
                lore.add(text.trim().isEmpty() ? " " : HexUtils.colorize(text));
            }
        }

        if (lore.isEmpty()) lore.add(" ");
        return lore;
    }

    private static List<Integer> readSlots(List<?> values) {
        List<Integer> slots = new ArrayList<>();

        for (Object value : values) {
            if (value instanceof Number) {
                slots.add(((Number) value).intValue());
            }
        }

        return slots;
    }
}