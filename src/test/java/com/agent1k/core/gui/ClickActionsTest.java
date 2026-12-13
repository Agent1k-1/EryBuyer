package com.agent1k.core.gui;

import com.agent1k.core.gui.click.ClickActions;
import com.agent1k.core.gui.button.ButtonLoader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.junit.Test;
import java.io.File;
import java.util.Collections;
import static org.junit.Assert.*;

public class ClickActionsTest {

    @Test
    public void clicksAreIndependentAndLegacyActionIsIgnored() {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("button.action", Collections.singletonList("[close]"));
        cfg.set("button.left_click_action", Collections.singletonList("[sell] 1"));
        cfg.set("button.shift_right_click_action", Collections.singletonList("[sell] all"));
        assertEquals(Collections.singletonList("[sell] 1"), ClickActions.load(cfg, "button").get(ClickType.LEFT));
        assertEquals(Collections.singletonList("[sell] all"), ClickActions.load(cfg, "button").get(ClickType.SHIFT_RIGHT));
        assertFalse(ClickActions.load(cfg, "button").containsKey(ClickType.RIGHT));
        assertFalse(ClickActions.load(cfg, "button").containsKey(ClickType.DROP));
    }

    @Test
    public void bundledMineMenuDefinesSalesAndNavigation() {
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(new File("src/main/resources/menu/mine.yml"));
        for (String id : cfg.getConfigurationSection("menu-settings").getKeys(false)) {
            String path = "menu-settings." + id;
            if (!cfg.contains(path + ".prince-x1")) continue;
            assertEquals(Collections.singletonList("[sell] 1"), ClickActions.load(cfg, path).get(ClickType.LEFT));
            assertEquals(Collections.singletonList("[sell] 64"), ClickActions.load(cfg, path).get(ClickType.RIGHT));
            assertEquals(Collections.singletonList("[sell] all"), ClickActions.load(cfg, path).get(ClickType.SHIFT_RIGHT));
            assertFalse(cfg.contains(path + ".action"));
        }
        assertTrue(ButtonLoader.load(cfg).get(40).hasAction("[openmenu] menu"));
    }
}
