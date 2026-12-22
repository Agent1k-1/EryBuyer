package com.agent1k.core.buyer.best;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.buyer.best.config.BestConfig;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.Arrays;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class BestConfigTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private File file;
    private BestConfig config;

    @Before
    public void setup() throws Exception {
        File directory = folder.newFolder("menu");
        file = new File(directory, "bestmenu.yml");
        Files.copy(new File("src/main/resources/menu/bestmenu.yml").toPath(), file.toPath());
        EryBuyer plugin = mock(EryBuyer.class);
        Field dataFolder = JavaPlugin.class.getDeclaredField("dataFolder");
        dataFolder.setAccessible(true);
        dataFolder.set(plugin, folder.getRoot());
        config = new BestConfig(plugin);
    }

    @Test
    public void loadsTemplateAndPoolFromBundledMenu() {
        config.load();
        assertEquals(45, config.getMenuSize());
        assertEquals(Arrays.asList(20, 22, 24), config.getSlots());
        assertEquals(1.14, config.getMinFactor(), 0.0);
        assertEquals(1.41, config.getMaxFactor(), 0.0);
        assertTrue(config.getTemplateName().contains("Повышенный спрос"));
        assertTrue(config.getTemplateLore().stream().anyMatch(line -> line.contains("%buyer_limit_remaining%")));
        assertEquals(6, config.getPool().size());
        BestPoolEntry diamond = config.getPool().get("DIAMOND");
        assertEquals(Material.DIAMOND, diamond.getMaterial());
        assertEquals(500.0, diamond.getDefaultPrice(), 0.0);
        assertEquals(64, diamond.getLimit());
        assertEquals(40, diamond.getPointsX1());
        assertEquals(8, diamond.getTokensX1());
    }

    @Test
    public void reloadReplacesPoolAndFindsRenamedTemplate() throws Exception {
        config.load();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set("menu-settings.offer", yaml.getConfigurationSection("menu-settings.3").getValues(true));
        yaml.set("menu-settings.3", null);
        yaml.set("menu-settings.offer.slot", Arrays.asList(21, 23));
        yaml.set("menu-settings.offer.min-custom-item-factor", 1.5);
        yaml.set("item-settings.custom-items.available-materials.DIAMOND", null);
        yaml.save(file);

        config.load();
        assertEquals(Arrays.asList(21, 23), config.getSlots());
        assertEquals(1.5, config.getMinFactor(), 0.0);
        assertEquals(5, config.getPool().size());
        assertFalse(config.getPool().containsKey("DIAMOND"));
    }

    @Test
    public void reloadWithoutTemplateClearsPreviousSettings() throws Exception {
        config.load();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set("menu-settings.3", null);
        yaml.set("item-settings.custom-items.available-materials", null);
        yaml.save(file);

        config.load();
        assertTrue(config.getSlots().isEmpty());
        assertTrue(config.getTemplateLore().isEmpty());
        assertEquals("", config.getTemplateName());
        assertEquals(1.0, config.getMinFactor(), 0.0);
        assertEquals(1.0, config.getMaxFactor(), 0.0);
        assertTrue(config.getPool().isEmpty());
    }
}
