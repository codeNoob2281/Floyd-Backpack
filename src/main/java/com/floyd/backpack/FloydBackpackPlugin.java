package com.floyd.backpack;

import com.floyd.backpack.event.BackpackEventListener;
import com.floyd.backpack.migration.LegacyBackpackImporter;
import com.floyd.backpack.service.ConfirmOperationManager;
import com.floyd.backpack.service.PlayerBackpackManager;
import com.floyd.backpack.setting.SettingsReloadManager;
import com.floyd.backpack.setting.properties.MigrationSettings;
import com.floyd.core.FloydPlugin;
import com.floyd.core.database.EnableDatabase;
import com.floyd.core.logging.ConsoleLoggerFactory;
import com.floyd.core.logging.Logger;
import com.floyd.core.settings.PluginSettingsManager;
import org.bukkit.Bukkit;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

import java.util.Collections;
import java.util.List;

/**
 *
 * floyd backpack plugin main class
 *
 * @author floyd
 * @date 2026/03/22
 * @since 1.0.0
 */

@EnableDatabase
public class FloydBackpackPlugin extends FloydPlugin {

    private static final Logger logger = ConsoleLoggerFactory.get(FloydBackpackPlugin.class);

    @Override
    public String getPluginName() {
        return "Floyd-Backpack";
    }

    @Override
    protected void initialize() {
        // 注册事件监听器
        registerEventListener();
        // 注册 PlaceholderAPI 变量扩展（延迟1秒，确保 PAPI 已加载）
        registerPlaceholderExpansion();
        // 启动后台迁移历史 JSON 数据（不阻塞 onEnable）
        scheduleLegacyMigration();
    }

    /**
     * 启动后 1 tick 异步扫描并导入旧的 backpack/*.json 到数据库。
     * 已存在库的玩家会跳过；成功文件归档、失败文件保留原地。
     */
    private void scheduleLegacyMigration() {
        PluginSettingsManager settings = getApplicationContext().getBean(PluginSettingsManager.class);
        if (!settings.getProperty(MigrationSettings.MIGRATE_LEGACY_FILES)) {
            return;
        }
        LegacyBackpackImporter importer = getApplicationContext().getBean(LegacyBackpackImporter.class);
        Bukkit.getScheduler().runTaskLaterAsynchronously(this, () -> {
            try {
                LegacyBackpackImporter.ImportReport report = importer.importAll(false, false);
                logger.info("Legacy backpack migration on startup: {}", report.summary());
            } catch (Exception e) {
                logger.error("Legacy backpack migration on startup failed", e);
            }
        }, 1L);
    }

    private void registerEventListener() {
        BackpackEventListener eventListener = getApplicationContext().getBean(BackpackEventListener.class);
        Bukkit.getPluginManager().registerEvents(eventListener, this);
    }

    private void registerPlaceholderExpansion() {
        // 兜底：若 PAPI 已先于本插件启用，立即注册；否则由 BackpackEventListener 的
        // PluginEnableEvent 在 PAPI 启用时触发注册（避免硬编码延迟导致注册失败）。
        BackpackEventListener eventListener = getApplicationContext().getBean(BackpackEventListener.class);
        eventListener.tryRegisterPlaceholder();
    }

    @Override
    protected void cleanup() {
        // 取消定时自动保存任务 & 保存背包数据
        PlayerBackpackManager playerBackpackManager = getApplicationContext().getBean(PlayerBackpackManager.class);
        try {
            playerBackpackManager.destroy();
        } catch (Exception e) {
            logger.error("Failed to destroy PlayerBackpackManager", e);
        }
        playerBackpackManager.saveAllBackpack(true);
    }

    /**
     * 重载插件
     */
    protected synchronized boolean reload() {
        try {
            logger.info("Reloading config...");
            ApplicationContext applicationContext = getApplicationContext();
            // 重新加载配置
            SettingsReloadManager settingsReloadManager = applicationContext.getBean(SettingsReloadManager.class);
            settingsReloadManager.reload();
            // 重载定时任务
            ConfirmOperationManager confirmOperationManager = applicationContext.getBean(ConfirmOperationManager.class);
            confirmOperationManager.reload();
            // 重载自动保存任务（使新的 autosave 配置立即生效）
            PlayerBackpackManager playerBackpackManager = applicationContext.getBean(PlayerBackpackManager.class);
            playerBackpackManager.reloadAutosaveTask();
            // 重载日志系统
            PluginSettingsManager pluginSettingsManager = applicationContext.getBean(PluginSettingsManager.class);
            ConsoleLoggerFactory.reloadFromConfig(pluginSettingsManager);
            logger.info("Config reload completed!");
            return true;
        } catch (Exception e) {
            logger.error("Config reload failed!", e);
            return false;
        }
    }

    @Override
    protected List<Class<?>> getCustomConfigClasses() {
        return Collections.singletonList(SpringApplication.class);
    }

    @Override
    protected String getBanner() {
        return " _______ _                 _    ______              _                       _     \n" +
                "(_______) |               | |  (____  \\            | |                     | |    \n" +
                " _____  | | ___  _   _  _ | |   ____)  ) ____  ____| |  _ ____   ____  ____| |  _ \n" +
                "|  ___) | |/ _ \\| | | |/ || |  |  __  ( / _  |/ ___) | / )  _ \\ / _  |/ ___) | / )\n" +
                "| |     | | |_| | |_| ( (_| |  | |__)  | ( | ( (___| |< (| | | ( ( | ( (___| |< ( \n" +
                "|_|     |_|\\___/ \\__  |\\____|  |______/ \\_||_|\\____)_| \\_) ||_/ \\_||_|\\____)_| \\_)\n" +
                "                (____/                                   |_|                      ";
    }

    @Configuration
    @ComponentScan(basePackages = {"com.floyd.backpack", "com.floyd.core"})
    public static class SpringApplication {
    }

}
