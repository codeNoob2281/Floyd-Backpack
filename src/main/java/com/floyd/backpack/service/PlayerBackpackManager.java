package com.floyd.backpack.service;

import com.floyd.backpack.BackpackPluginAccessor;
import com.floyd.backpack.entity.Backpack;
import com.floyd.backpack.migration.LegacyBackpackImporter;
import com.floyd.backpack.message.ChestUIMsg;
import com.floyd.backpack.repository.BackpackRepository;
import com.floyd.backpack.repository.BackpackSnapshot;
import com.floyd.backpack.repository.SaveOutcome;
import com.floyd.backpack.setting.properties.AutosaveSettings;
import com.floyd.backpack.setting.properties.MigrationSettings;
import com.floyd.backpack.setting.properties.UpgradeSettings;
import com.floyd.core.logging.ConsoleLoggerFactory;
import com.floyd.core.logging.Logger;
import com.floyd.core.inventory.BukkitItemStackSerializer;
import com.floyd.core.inventory.ItemStackSerializer;
import com.floyd.core.settings.PluginSettingsManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;

/**
 * 玩家背包管理器：内存缓存 + 数据库持久化。
 * <p>
 * 数据存数据库（SQLite 单体 / MySQL、PostgreSQL 跨服），通过 {@link BackpackRepository} 读写，
 * 乐观锁版本号保存在 {@link Backpack#getVersion()}，保存冲突（另一实例先写）时放弃本次写入，
 * 下次进服从库重读，避免用陈旧内存态覆盖别人的数据。
 *
 * @author floyd
 * @date 2026/3/23
 */
@Component
public class PlayerBackpackManager implements InitializingBean, DisposableBean {

    public static final int INITIAL_BACKPACK_MAP_CAPACITY = 32;

    private static final Logger logger = ConsoleLoggerFactory.get(PlayerBackpackManager.class);

    private static final long PENDING_SAVE_JOIN_TIMEOUT_SECONDS = 10L;

    /**
     * 定时自动保存任务
     */
    private BukkitTask autosaveTask;

    private final Map<String, Backpack> PLAYER_BACKPACK_MAP = new ConcurrentHashMap<>(INITIAL_BACKPACK_MAP_CAPACITY);

    /**
     * 进服异步预加载的快照，{@code getBackpack} 在主线程序列化物品时消费
     */
    private final Map<String, BackpackSnapshot> PRELOADED_SNAPSHOTS = new ConcurrentHashMap<>(INITIAL_BACKPACK_MAP_CAPACITY);

    /**
     * 在途异步保存的完成信号，退出/关服时先等待，避免延迟的 autosave 覆盖新服数据
     */
    private final Map<String, CompletableFuture<Void>> PENDING_SAVES = new ConcurrentHashMap<>();

    private final ItemStackSerializer itemStackSerializer = new BukkitItemStackSerializer();

    @Autowired
    private PluginSettingsManager pluginSettingsManager;

    @Autowired
    private BackpackRepository backpackRepository;

    @Autowired
    private BackpackStateCodec backpackStateCodec;

    @Autowired
    private LegacyBackpackImporter legacyBackpackImporter;

    @Autowired
    private BackpackLevelConfig levelConfig;

    @Override
    public void afterPropertiesSet() {
        scheduleAutosaveTask();
    }

    @Override
    public void destroy() {
        cancelAutosaveTask();
    }

    public void reloadAutosaveTask() {
        cancelAutosaveTask();
        scheduleAutosaveTask();
    }

    private boolean isLegacyMigrationEnabled() {
        return pluginSettingsManager.getProperty(MigrationSettings.MIGRATE_LEGACY_FILES);
    }

    /**
     * 调度定时自动保存任务。仅保存脏（自上次持久化后发生过修改）的背包。
     * <p>
     * 序列化在主线程执行（保证 Bukkit 容器线程安全），数据库写入在异步线程执行（避免主线程阻塞）。
     */
    private void scheduleAutosaveTask() {
        Boolean enable = pluginSettingsManager.getProperty(AutosaveSettings.ENABLE);
        if (!enable) {
            logger.info("Autosave is disabled");
            return;
        }
        long rawInterval = pluginSettingsManager.getProperty(AutosaveSettings.INTERVAL);
        long intervalMs = Math.max(1000L, rawInterval);
        if (rawInterval != intervalMs) {
            logger.warn("Autosave interval {}ms is too low, clamped to {}ms (minimum 1000ms)", rawInterval, intervalMs);
        }
        long periodTicks = intervalMs / 50L;
        autosaveTask = Bukkit.getScheduler().runTaskTimer(BackpackPluginAccessor.getPlugin(), () -> {
            // 第 1 步：主线程安全地序列化脏背包数据快照，并登记在途保存
            Map<String, BackpackSnapshot> snapshots = new LinkedHashMap<>();
            Map<String, Backpack> owners = new HashMap<>();
            for (Map.Entry<String, Backpack> entry : PLAYER_BACKPACK_MAP.entrySet()) {
                String uuid = entry.getKey();
                Backpack backpack = entry.getValue();
                if (backpack == null || !backpack.isDirty()) {
                    continue;
                }
                if (PENDING_SAVES.containsKey(uuid)) {
                    // 上一轮还没写完，跳过本轮，保持 dirty 供下轮重试
                    continue;
                }
                Lock lock = backpack.getLock();
                lock.lock();
                try {
                    if (!backpack.isDirty()) {
                        continue;
                    }
                    // 打开视图里的最新改动先同步回存储数组，避免点击事件里读到旧视图导致漏存
                    backpack.syncFromOpenView();
                    snapshots.put(uuid, backpackStateCodec.toSnapshot(backpack));
                    owners.put(uuid, backpack);
                    backpack.clearDirty();
                } finally {
                    lock.unlock();
                }
            }

            if (snapshots.isEmpty()) {
                return;
            }

            // 第 2 步：异步落库
            for (Map.Entry<String, BackpackSnapshot> entry : snapshots.entrySet()) {
                String uuid = entry.getKey();
                BackpackSnapshot snapshot = entry.getValue();
                Backpack backpack = owners.get(uuid);
                CompletableFuture<Void> gate = new CompletableFuture<>();
                PENDING_SAVES.put(uuid, gate);
                Bukkit.getScheduler().runTaskAsynchronously(BackpackPluginAccessor.getPlugin(), () -> {
                    try {
                        persistSnapshot(backpack, snapshot);
                    } finally {
                        PENDING_SAVES.remove(uuid);
                        gate.complete(null);
                    }
                });
            }
        }, periodTicks, periodTicks);
        logger.info("Autosave task scheduled, interval: {}ms ({} ticks)", intervalMs, periodTicks);
    }

    /**
     * 等待某玩家在途的异步保存结束（最多 {@value #PENDING_SAVE_JOIN_TIMEOUT_SECONDS} 秒）。
     */
    private void awaitPendingSave(String uuid) {
        CompletableFuture<Void> gate = PENDING_SAVES.get(uuid);
        if (gate == null) {
            return;
        }
        try {
            gate.get(PENDING_SAVE_JOIN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            logger.warn("Timed out waiting for the pending backpack save of [{}]", uuid);
        }
    }

    private void cancelAutosaveTask() {
        if (autosaveTask != null) {
            autosaveTask.cancel();
            autosaveTask = null;
        }
    }

    public int getMaxLevel() {
        return levelConfig.getMaxLevel();
    }

    public int getUsableSlots(int level) {
        return levelConfig.getUsableSlots(level);
    }

    public @NotNull Backpack getBackpack(Player player) {
        String uuid = getUuid(player);
        Backpack existing = PLAYER_BACKPACK_MAP.get(uuid);
        if (existing != null) {
            return existing;
        }
        return PLAYER_BACKPACK_MAP.computeIfAbsent(uuid, key -> createBackpack(player));
    }

    /**
     * 玩家进服后异步预加载其背包快照，避免首次打开背包在主线程做 JDBC。
     * <p>
     * 若库中无记录但存在历史 JSON 文件，则在此处懒导入，防止启动扫描未完成时用空背包覆盖旧数据。
     *
     * @param player 玩家
     */
    public void preload(Player player) {
        String uuid = getUuid(player);
        Bukkit.getScheduler().runTaskAsynchronously(BackpackPluginAccessor.getPlugin(), () -> {
            try {
                BackpackSnapshot snapshot = loadOrImport(uuid);
                if (snapshot != null) {
                    PRELOADED_SNAPSHOTS.put(uuid, snapshot);
                }
            } catch (Exception e) {
                logger.error("Failed to preload backpack for player [" + player.getName() + "]", e);
            }
        });
    }

    /**
     * 读取快照；库中无记录且存在旧文件时懒导入后重读。
     *
     * @param uuid 玩家 UUID 字符串
     * @return 快照，或 {@code null} 表示无数据
     */
    private BackpackSnapshot loadOrImport(String uuid) {
        Optional<BackpackSnapshot> loaded = backpackRepository.load(uuid);
        if (loaded.isPresent()) {
            return loaded.get();
        }
        if (isLegacyMigrationEnabled() && legacyBackpackImporter.hasLegacyFile(uuid)) {
            if (legacyBackpackImporter.importOne(uuid)) {
                return backpackRepository.load(uuid).orElse(null);
            }
        }
        return null;
    }

    private Backpack createBackpack(Player player) {
        String uuid = getUuid(player);
        BackpackSnapshot snapshot = PRELOADED_SNAPSHOTS.remove(uuid);
        if (snapshot == null) {
            snapshot = loadOrImport(uuid);
        }
        int level = snapshot == null ? 1 : snapshot.level();

        int usableSlots = getUsableSlots(level);
        int nextLevelUsableSlots = level >= getMaxLevel() ? usableSlots : getUsableSlots(level + 1);
        String placeholderMat = pluginSettingsManager.getProperty(UpgradeSettings.PLACEHOLDER_MATERIAL);
        String placeholderName = ChestUIMsg.PLACEHOLDER_LOCKED_SLOT_NAME.content();
        String nextLevelMat = pluginSettingsManager.getProperty(UpgradeSettings.PLACEHOLDER_NEXT_LEVEL_MATERIAL);
        String nextLevelName = ChestUIMsg.PLACEHOLDER_NEXT_LEVEL_SLOT_NAME.content();

        Backpack backpack = new Backpack(player, level, usableSlots,
                placeholderMat, placeholderName, nextLevelMat, nextLevelName, nextLevelUsableSlots);
        if (snapshot != null) {
            backpackStateCodec.fill(backpack, snapshot);
        }
        return backpack;
    }

    public AutosaveResult saveAllBackpack() {
        return saveAllBackpack(false);
    }

    /**
     * 保存所有背包数据到数据库
     *
     * @param force 是否强制保存所有背包（无视 dirty 标记）。关服/重载时应传入 true，
     *              避免玩家打开中的背包因未标记 dirty 而丢失数据
     */
    public AutosaveResult saveAllBackpack(boolean force) {
        logger.info("Saving all player backpack data, force: {}", force);
        int dirtyCount = 0;
        int successCount = 0;
        int failCount = 0;
        for (Map.Entry<String, Backpack> entry : PLAYER_BACKPACK_MAP.entrySet()) {
            String uuid = entry.getKey();
            Backpack backpack = entry.getValue();
            if (backpack == null) {
                continue;
            }
            awaitPendingSave(uuid);
            Lock lock = backpack.getLock();
            lock.lock();
            try {
                if (!force && !backpack.isDirty()) {
                    continue;
                }
                dirtyCount++;
                if (persist(backpack)) {
                    backpack.clearDirty();
                    successCount++;
                } else {
                    failCount++;
                }
            } finally {
                lock.unlock();
            }
        }
        logger.info("All player backpack data saved, force: {}, count: {}, success: {}, failed: {}",
                force, dirtyCount, successCount, failCount);
        return new AutosaveResult(dirtyCount, successCount, failCount);
    }

    /**
     * 自动保存结果对象，封装本轮定时/手动保存的计数
     */
    public record AutosaveResult(int dirtyCount, int successCount, int failCount) {
        public int getTotalCount() {
            return successCount + failCount;
        }

        public boolean isAllSuccess() {
            return failCount == 0;
        }

        public boolean isEmpty() {
            return dirtyCount == 0;
        }
    }

    /**
     * 玩家退出时落库并从缓存移除。乐观锁冲突时也移除缓存（下次进服从库重读）。
     *
     * @param player 玩家
     * @return 是否成功写入（冲突视为成功，因为不覆盖别人的数据是本意）
     */
    public boolean flushBackpack(Player player) {
        String uuid = getUuid(player);
        Backpack backpack = PLAYER_BACKPACK_MAP.get(uuid);
        if (backpack == null) {
            return true;
        }
        awaitPendingSave(uuid);
        Lock lock = backpack.getLock();
        lock.lock();
        try {
            boolean res = persist(backpack);
            PLAYER_BACKPACK_MAP.remove(uuid);
            return res;
        } finally {
            lock.unlock();
        }
    }

    public boolean isBackpackInventory(Player player, Inventory clickedInventory) {
        if (player == null || clickedInventory == null) {
            return false;
        }
        Backpack backpack = PLAYER_BACKPACK_MAP.get(getUuid(player));
        return backpack != null && clickedInventory.getHolder() == backpack;
    }

    /**
     * 返回从 currentLevel 升到 currentLevel+1 所需的金币（取自 upgrade.costs）。
     * 索引 = currentLevel - 1。超过费用表范围视为 0（已满级由调用方拦截）。
     */
    public long getUpgradeCost(int currentLevel) {
        java.util.List<Long> costs = pluginSettingsManager.getProperty(UpgradeSettings.UPGRADE_COSTS);
        int idx = currentLevel - 1;
        if (idx < 0 || idx >= costs.size()) {
            return 0;
        }
        return costs.get(idx);
    }

    /**
     * 设置背包等级（同时处理升级和降级）
     */
    public void setBackpackLevel(Backpack backpack, int newLevel, int newUsableSlots) {
        Lock lock = backpack.getLock();
        lock.lock();
        try {
            // 先落库一次，保证后续对溢出物品的调整基于已持久化的状态
            persist(backpack);

            int oldUsableSlots = backpack.getUsableSlots();

            if (newUsableSlots < oldUsableSlots) {
                // 降级：将超出新容量的物品移至溢出映射
                for (int i = newUsableSlots; i < oldUsableSlots; i++) {
                    org.bukkit.inventory.ItemStack item = backpack.getStoredItem(i);
                    if (item != null && !com.floyd.backpack.entity.PlaceHolderItem.isPlaceholder(item)) {
                        backpack.getOverflowItems().put(i, serializeItem(item));
                        backpack.setStoredItem(i, null);
                    }
                }
            }

            // 更新等级和容量
            backpack.setUpgrade(newLevel, newUsableSlots);
            backpack.setNextLevelUsableSlots(
                    newLevel >= getMaxLevel() ? newUsableSlots : getUsableSlots(newLevel + 1));

            backpack.markDirty();

            if (newUsableSlots > oldUsableSlots) {
                // 升级：将溢出物品中属于新可用范围的放回 inventory
                Map<Integer, String> overflow = backpack.getOverflowItems();
                overflow.entrySet().removeIf(entry -> {
                    if (entry.getKey() < newUsableSlots) {
                        org.bukkit.inventory.ItemStack item = deserializeItem(entry.getValue());
                        if (item != null) {
                            backpack.setStoredItem(entry.getKey(), item);
                        }
                        return true;
                    }
                    return false;
                });
            }
        } finally {
            lock.unlock();
        }
    }

    private String serializeItem(org.bukkit.inventory.ItemStack item) {
        return itemStackSerializer.serialize(item);
    }

    private org.bukkit.inventory.ItemStack deserializeItem(String base64) {
        return itemStackSerializer.deserialize(base64);
    }

    /**
     * 保存单个背包（调用方需持有背包锁）。
     *
     * @param backpack 背包
     * @return 是否写入成功；乐观锁冲突时返回 {@code true}（放弃覆盖即达成目的）
     */
    private boolean persist(Backpack backpack) {
        try {
            // 从当前打开视图同步最新改动后再序列化，保证刚放入、尚未经过翻页/重开的物品也能入库
            backpack.syncFromOpenView();
            return persistSnapshot(backpack, backpackStateCodec.toSnapshot(backpack));
        } catch (Exception e) {
            logger.error("Failed to save backpack data for player [{}]", backpack.getPlayerName(), e);
            backpack.markDirty();
            return false;
        }
    }

    /**
     * 把快照写库并同步内存版本号。
     *
     * @param backpack 背包（可能与快照对应的内存态已再次变化）
     * @param snapshot 待写入快照
     * @return 是否写入成功（冲突视为目标达成）
     */
    private boolean persistSnapshot(Backpack backpack, BackpackSnapshot snapshot) {
        SaveOutcome outcome;
        try {
            outcome = backpackRepository.save(snapshot);
        } catch (Exception e) {
            logger.error("Failed to save backpack data for player [{}]", snapshot.playerName(), e);
            if (backpack != null) {
                backpack.markDirty();
            }
            return false;
        }
        if (outcome.isStale()) {
            // 另一实例先写入：放弃本次覆盖，移除缓存以便下次从库重读
            logger.warn("Backpack of player [{}] changed on another server, local changes from version {} discarded",
                    snapshot.playerName(), snapshot.version());
            return true;
        }
        if (backpack != null) {
            Lock lock = backpack.getLock();
            lock.lock();
            try {
                backpack.setVersion(outcome.version());
            } finally {
                lock.unlock();
            }
        }
        return true;
    }

    private static String getUuid(Player player) {
        return player.getUniqueId().toString();
    }
}
