package com.agent1k.core.gui.button;

import com.agent1k.core.utils.head.MaterialHeadParser;
import com.agent1k.core.utils.head.ParsedMaterial;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.NotNull;

import com.agent1k.core.gui.click.ClickActions;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class ButtonLoader {



    private ButtonLoader() {
    }

    @NotNull
    public static Map<Integer, ButtonConfig> load(@NotNull FileConfiguration cfg) {
        Map<Integer, ButtonConfig> buttons = new HashMap<>();
        loadSection(cfg, "menu-settings", buttons);
        return buttons;
    }

    private static void loadSection(@NotNull FileConfiguration cfg, @NotNull String section, @NotNull Map<Integer, ButtonConfig> buttons) {
        ConfigurationSection sect = cfg.getConfigurationSection(section);
        if (sect == null) return;

        for (String key : sect.getKeys(false)) {
            String path = section + "." + key;
            if (!cfg.contains(path + ".slot")) continue;

            int slot = cfg.getInt(path + ".slot");
            if (slot < 0) continue;

            ParsedMaterial pm = MaterialHeadParser.parse(cfg.getString(path + ".material"));
            if (pm == null) continue;

            buttons.put(slot, new ButtonConfig(key, slot, pm.getMaterial(), pm.getHeadTextureBase64(),
                    cfg.getString(path + ".name"),
                    cfg.getStringList(path + ".lore"),
                    ClickActions.load(cfg, path),
                    cfg.getDouble(path + ".prince-x1"),
                    cfg.getDouble(path + ".prince-x64"),
                    cfg.getInt(path + ".points-from-the-buyer-x1"),
                    cfg.getInt(path + ".tokens-from-the-buyer-x1"),
                    cfg.isInt(path + ".custom-model-data") ? cfg.getInt(path + ".custom-model-data") : null));
        }
    }

    @NotNull
    public static Optional<ButtonConfig> findByAction(@NotNull FileConfiguration cfg, @NotNull String actionFragment) {
        return load(cfg).values().stream()
                .filter(btn -> btn.hasAction(actionFragment))
                .findFirst();
    }

    public static int findSlotByAction(@NotNull FileConfiguration cfg, @NotNull String actionFragment) {
        return findByAction(cfg, actionFragment)
                .map(ButtonConfig::getSlot)
                .orElse(-1);
    }
}
