package com.agent1k.core.shop;

import com.agent1k.core.buyer.shop.file.ShopFile;
import com.agent1k.core.buyer.shop.item.ShopItem;
import com.agent1k.core.buyer.shop.loader.ShopLoader;
import org.bukkit.event.inventory.ClickType;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;

import static org.junit.Assert.*;

public class ShopClickActionsTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void loadsMenuClickBindingsAndIgnoresRemovedActions() throws Exception {
        File file = folder.newFile("shop.yml");
        Files.writeString(file.toPath(), "name: Shop\nsize: 9\nmenu-settings:\n  back:\n    material: ARROW\n    slot: 0\n    actions: ['[close]']\n    left_click_action: ['[openmenu] menu']\n    right_click_action: '[message] Right'\n    shift_left_click_action: ['[message] Shift left']\n    shift_right_click_action: ['[message] Shift right']\n    middle_click_action: ['[message] Middle']\n  old:\n    material: STONE\n    slot: 1\n    actions: ['[close]']\n", StandardCharsets.UTF_8);
        ShopFile shop = new ShopLoader().load(file);
        assertNotNull(shop);
        ShopItem item = shop.getItems().get("back");
        assertEquals(Collections.singletonList("[openmenu] menu"), item.getClickActions(ClickType.LEFT));
        assertEquals(Collections.singletonList("[message] Right"), item.getClickActions(ClickType.RIGHT));
        assertEquals(Collections.singletonList("[message] Shift left"), item.getClickActions(ClickType.SHIFT_LEFT));
        assertEquals(Collections.singletonList("[message] Shift right"), item.getClickActions(ClickType.SHIFT_RIGHT));
        assertEquals(Collections.singletonList("[message] Middle"), item.getClickActions(ClickType.MIDDLE));
        assertTrue(item.getClickActions(ClickType.DROP).isEmpty());
        assertTrue(shop.getItems().get("old").getClickActions(ClickType.LEFT).isEmpty());
    }

    @Test
    public void bundledShopLoadsPurchaseAndNavigation() {
        ShopFile shop = new ShopLoader().load(new File("src/main/resources/shop/shop.yml"));
        assertNotNull(shop);
        assertEquals(2, shop.getItems().size());
        ShopItem booster = shop.getItems().get("temp-money-x2");
        assertEquals(100, booster.getPrice());
        assertEquals(com.agent1k.core.buyer.shop.type.ShopItemType.TEMP_MONEY_BOOST, booster.getType());
        assertEquals(2.0, booster.getValue(), 0.0);
        assertEquals(30, booster.getDurationMinutes());
        assertEquals(Collections.singletonList("[buy] temp-money-x2"), booster.getClickActions(ClickType.LEFT));
        assertTrue(booster.getClickActions(ClickType.RIGHT).isEmpty());
        assertEquals(Collections.singletonList("[openmenu] menu"), shop.getItems().get("back").getClickActions(ClickType.LEFT));
    }
}
