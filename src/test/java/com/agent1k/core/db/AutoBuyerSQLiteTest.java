package com.agent1k.core.db;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.buyer.category.progress.PlayerCategoryProgress;
import com.agent1k.core.db.sqlite.SQLite;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.util.*;
import java.util.logging.Logger;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class AutoBuyerSQLiteTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void repositoriesKeepCategoriesAndTokensAcrossReconnect() throws Exception {
        EryBuyer plugin = mock(EryBuyer.class);
        java.lang.reflect.Field dataFolder = org.bukkit.plugin.java.JavaPlugin.class.getDeclaredField("dataFolder");
        dataFolder.setAccessible(true);
        dataFolder.set(plugin, folder.getRoot());
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        com.agent1k.core.folia.Scheduler scheduler = mock(com.agent1k.core.folia.Scheduler.class);
        when(plugin.getScheduler()).thenReturn(scheduler);
        doAnswer(call -> { ((Runnable) call.getArgument(0)).run(); return null; })
                .when(scheduler).runAsync(any(Runnable.class));
        UUID uuid = UUID.randomUUID();
        SQLite database = new SQLite(plugin, "split.db");
        try {
            database.saveCategoryProgress(new PlayerCategoryProgress(uuid, "mine", 100));
            database.saveCategoryProgress(new PlayerCategoryProgress(uuid, "food", 50));
            database.addTokens(uuid, 70);
            database.addTokens(uuid, -20);
            database.refreshTopPointsCache();
            assertEquals(Long.valueOf(150), database.getTopPoints().get(0).getValue());
        } finally {
            database.closeConnection();
        }
        database = new SQLite(plugin, "split.db");
        try {
            assertEquals(Long.valueOf(100), database.loadCategoryPoints(uuid).get("mine"));
            assertEquals(Long.valueOf(50), database.loadCategoryPoints(uuid).get("food"));
            assertEquals(50, database.getTokens(uuid));
        } finally {
            database.closeConnection();
        }
    }

    @Test
    public void settingsSurviveReconnectAndKeepPlayersSeparate() throws Exception {
        EryBuyer plugin = mock(EryBuyer.class);
        java.lang.reflect.Field dataFolder = org.bukkit.plugin.java.JavaPlugin.class.getDeclaredField("dataFolder");
        dataFolder.setAccessible(true);
        dataFolder.set(plugin, folder.getRoot());
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        SQLite database = new SQLite(plugin);
        try {
            assertTrue(database.loadAutoBuyerSettings(first).isEmpty());
            database.saveAutoBuyerSetting(first, "DIAMOND", false);
            database.saveAutoBuyerSetting(first, "EMERALD", true);
            database.saveAutoBuyerSetting(second, "DIAMOND", true);
            database.saveAutoBuyerSetting(first, "EMERALD", false);
        } finally {
            database.closeConnection();
        }
        database = new SQLite(plugin);
        try {
            Map<String, Boolean> saved = database.loadAutoBuyerSettings(first);
            assertEquals(2, saved.size());
            assertEquals(Boolean.FALSE, saved.get("DIAMOND"));
            assertEquals(Boolean.FALSE, saved.get("EMERALD"));
            assertEquals(Boolean.TRUE, database.loadAutoBuyerSettings(second).get("DIAMOND"));
        } finally {
            database.closeConnection();
        }
    }
}
