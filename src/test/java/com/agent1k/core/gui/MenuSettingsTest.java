package com.agent1k.core.gui;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.config.Configs;
import com.agent1k.core.gui.entry.Entry;
import com.agent1k.core.gui.service.MenuLoaderService;
import org.bukkit.event.inventory.ClickType;
import org.junit.Test;
import java.io.File;
import java.util.*;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class MenuSettingsTest {
    @Test
    public void unifiedMenusKeepSalesRewardsNamesAndNavigation() throws Exception {
        EryBuyer plugin = mock(EryBuyer.class);
        Configs configs = mock(Configs.class);
        when(plugin.getConfigManager()).thenReturn(configs);
        java.lang.reflect.Field dataFolder = org.bukkit.plugin.java.JavaPlugin.class.getDeclaredField("dataFolder");
        dataFolder.setAccessible(true);
        dataFolder.set(plugin, new File("src/main/resources"));
        when(configs.getRegisterMenu()).thenReturn(Arrays.asList("menu/mine.yml", "menu/farma.yml", "menu/food.yml", "menu/mob.yml", "menu/menu.yml", "menu/autobuyer.yml", "menu/bestmenu.yml"));
        Map<Integer, Entry> sales = new HashMap<>();
        Map<String, Map<Integer, Entry>> entries = new HashMap<>();
        Map<String, Map<Integer, Map<ClickType, List<String>>>> actions = new HashMap<>();
        new MenuLoaderService(plugin, sales, entries, actions).loadAllMenus();
        assertEquals(32, sales.size());
        Entry diamond = entries.get("mine").get(20);
        assertEquals("diamond", diamond.id);
        assertEquals("алмазов", diamond.messageName);
        assertEquals(325.0, diamond.priceX1, 0.0);
        assertEquals(15, diamond.pointsX1);
        assertEquals(3, diamond.tokensX1);
        for (String menu : Arrays.asList("mine", "farma", "food", "mob")) {
            assertEquals(10, entries.get(menu).size());
            Entry progress = entries.get(menu).get(4);
            assertNotNull(progress);
            assertEquals("category-progress", progress.id);
            assertEquals(org.bukkit.Material.EXPERIENCE_BOTTLE, progress.material);
            assertEquals(0.0, progress.priceX1, 0.0);
            assertTrue(progress.lore.stream().anyMatch(line -> line.contains("%buyer_category_points%")));
            assertEquals(Collections.singletonList("[sell] 1"), actions.get(menu).get(20).get(ClickType.LEFT));
            assertEquals(Collections.singletonList("[sell] all"), actions.get(menu).get(20).get(ClickType.SHIFT_RIGHT));
            assertTrue(actions.get(menu).get(40).get(ClickType.LEFT).contains("[openmenu] menu"));
        }
        assertEquals(Collections.singletonList("[toggleautobuyer]"), actions.get("autobuyer").get(22).get(ClickType.LEFT));
        assertEquals(Collections.singletonList("[sell] 64"), actions.get("bestmenu").get(22).get(ClickType.RIGHT));
        assertEquals("info", entries.get("menu").get(22).id);
    }
}
