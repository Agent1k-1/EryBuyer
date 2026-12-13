package com.agent1k.core.gui.click;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.inventory.ClickType;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ClickActions {

    private ClickActions() {
    }

    public static String getKey(ClickType click) {
        switch (click) {
            case LEFT: return "left_click_action";
            case RIGHT: return "right_click_action";
            case SHIFT_LEFT: return "shift_left_click_action";
            case SHIFT_RIGHT: return "shift_right_click_action";
            case MIDDLE: return "middle_click_action";
            default: return null;
        }
    }

    public static Map<ClickType, List<String>> load(ConfigurationSection cfg, String path) {
        Map<ClickType, List<String>> actions = new EnumMap<>(ClickType.class);
        for (ClickType click : ClickType.values()) {
            String key = getKey(click);
            if (key == null) continue;
            String fullPath = path + "." + key;
            List<String> lines = cfg.isList(fullPath) ? cfg.getStringList(fullPath)
                    : cfg.isString(fullPath) ? Collections.singletonList(cfg.getString(fullPath)) : Collections.emptyList();
            if (!lines.isEmpty()) actions.put(click, lines);
        }
        return actions;
    }
}
