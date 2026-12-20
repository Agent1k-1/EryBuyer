package com.agent1k.core.buyer.category.progress;

import com.agent1k.core.EryBuyer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class CategoryProgressStore {
    private final EryBuyer plugin;
    private final Map<UUID, Map<String, Long>> players = new HashMap<>();
    private final Map<UUID, Map<String, PlayerCategoryProgress>> pending = new ConcurrentHashMap<>();
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    private final AtomicBoolean saving = new AtomicBoolean();
    private boolean closed;

    public CategoryProgressStore(EryBuyer plugin) {
        this.plugin = plugin;
    }

    private Map<String, Long> load(UUID uuid) {
        Map<String, Long> cached = players.get(uuid);
        if (cached != null) return cached;
        if (closed) return null;
        try {
            Map<String, Long> saved = writer.submit(() -> plugin.getDataBase().loadCategoryPoints(uuid)).get();
            if (saved == null) return null;
            Map<String, Long> loaded = new HashMap<>(saved);
            loaded.replaceAll((id, points) -> Math.max(0, points));
            for (PlayerCategoryProgress change : pending.getOrDefault(uuid, Map.of()).values()) {
                loaded.put(change.getCategoryId(), change.getPoints());
            }
            players.put(uuid, loaded);
            return loaded;
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException error) {
            plugin.getLogger().warning("Не удалось загрузить прогресс категорий: " + uuid);
        }
        return null;
    }

    public synchronized boolean prepare(UUID uuid) {
        return !closed && load(uuid) != null;
    }

    public synchronized long getPoints(UUID uuid, String category) {
        Map<String, Long> data = load(uuid);
        return data == null ? 0 : data.getOrDefault(category, 0L);
    }

    public synchronized long getTotalPoints(UUID uuid) {
        Map<String, Long> data = load(uuid);
        if (data == null) return 0;
        long total = 0;
        for (long value : data.values()) total += Math.min(Math.max(0, value), Long.MAX_VALUE - total);
        return total;
    }

    public synchronized long addPoints(UUID uuid, String category, long amount) {
        if (closed || amount <= 0) return -1;
        Map<String, Long> data = load(uuid);
        if (data == null) return -1;
        long before = data.getOrDefault(category, 0L);
        long after = before + Math.min(amount, Long.MAX_VALUE - before);
        data.put(category, after);
        pending.compute(uuid, (key, changes) -> {
            Map<String, PlayerCategoryProgress> updated = changes == null ? new ConcurrentHashMap<>() : changes;
            updated.put(category, new PlayerCategoryProgress(uuid, category, after));
            return updated;
        });
        return before;
    }

    public synchronized void flush() {
        if (closed || pending.isEmpty() || !saving.compareAndSet(false, true)) return;
        writer.execute(() -> {
            try {
                saveChanges();
            } finally {
                saving.set(false);
            }
        });
    }

    private void saveChanges() {
        for (Map.Entry<UUID, Map<String, PlayerCategoryProgress>> entry : pending.entrySet()) {
            Map<String, PlayerCategoryProgress> changes = entry.getValue();
            for (PlayerCategoryProgress change : new ArrayList<>(changes.values())) {
                if (plugin.getDataBase().saveCategoryProgress(change)) changes.remove(change.getCategoryId(), change);
            }
            pending.computeIfPresent(entry.getKey(), (uuid, current) -> current.isEmpty() ? null : current);
        }
    }

    public synchronized void evict(UUID uuid) {
        players.remove(uuid);
        flush();
    }

    public void close() {
        synchronized (this) {
            if (closed) return;
            closed = true;
            writer.execute(this::saveChanges);
            writer.shutdown();
        }
        try {
            if (!writer.awaitTermination(30, TimeUnit.SECONDS)) plugin.getLogger().severe("Сохранение категорий не завершилось за время остановки");
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            plugin.getLogger().severe("Остановка сохранения категорий прервана");
        }
        if (pending.values().stream().anyMatch(changes -> !changes.isEmpty())) {
            plugin.getLogger().severe("Не удалось сохранить часть прогресса категорий");
        }
        synchronized (this) { players.clear(); }
    }
}
