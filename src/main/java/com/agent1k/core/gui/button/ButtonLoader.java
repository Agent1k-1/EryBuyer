package com.agent1k.core.gui.button;

import com.agent1k.core.gui.click.ClickActions;
import com.agent1k.core.utils.head.MaterialHeadParser;
import com.agent1k.core.utils.head.ParsedMaterial;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public final class ButtonLoader {

    private ButtonLoader() {
    }

    @NotNull
    public static Map<Integer, ButtonConfig> load(@NotNull FileConfiguration cfg) {
        Map<Integer, ButtonConfig> buttons = new HashMap<>();
        ConfigurationSection section = cfg.getConfigurationSection("menu-settings");
        if (section == null) return buttons;

        for (String id : section.getKeys(false)) {
            String path = "menu-settings." + id;

            if (!cfg.isInt(path + ".slot")) continue;

            int slot = cfg.getInt(path + ".slot");
            if (slot < 0) continue;

            ParsedMaterial material = MaterialHeadParser.parse(
                    cfg.getString(path + ".material")
            );
            if (material == null) continue;

            buttons.put(slot, new ButtonConfig(
                    id,
                    slot,
                    material.getMaterial(),
                    material.getHeadTextureBase64(),
                    cfg.getString(path + ".name"),
                    cfg.getStringList(path + ".lore"),
                    ClickActions.load(cfg, path),
                    cfg.getDouble(path + ".prince-x1"),
                    cfg.getDouble(path + ".prince-x64"),
                    cfg.getInt(path + ".points-from-the-buyer-x1"),
                    cfg.getInt(path + ".tokens-from-the-buyer-x1"),
                    cfg.isInt(path + ".custom-model-data")
                            ? cfg.getInt(path + ".custom-model-data")
                            : null
            ));
        }

        return buttons;
    }
}