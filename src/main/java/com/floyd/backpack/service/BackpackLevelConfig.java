package com.floyd.backpack.service;

import com.floyd.backpack.setting.properties.UpgradeSettings;
import com.floyd.core.logging.ConsoleLoggerFactory;
import com.floyd.core.logging.Logger;
import com.floyd.core.settings.PluginSettingsManager;
import com.floyd.core.settings.SettingsReloadAware;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 等级 → 容量映射。单独抽出，供 {@link PlayerBackpackManager} 与历史数据迁移共用，
 * 避免两处重复解析 {@code upgrade.levels}。
 *
 * @author floyd
 */
@Component
public class BackpackLevelConfig implements InitializingBean, SettingsReloadAware {

    private static final Logger logger = ConsoleLoggerFactory.get(BackpackLevelConfig.class);

    private final PluginSettingsManager pluginSettingsManager;

    private volatile Map<Integer, Integer> levelSlotMap = new LinkedHashMap<>();

    public BackpackLevelConfig(PluginSettingsManager pluginSettingsManager) {
        this.pluginSettingsManager = pluginSettingsManager;
    }

    @Override
    public void afterPropertiesSet() {
        reload();
    }

    @Override
    public void onSettingsReload(PluginSettingsManager settingsManager) {
        reload();
    }

    /**
     * 重新加载等级 → 容量映射。
     */
    public void reload() {
        Map<Integer, Integer> newMap = new LinkedHashMap<>();
        List<Integer> perLevelSlots = pluginSettingsManager.getProperty(UpgradeSettings.LEVELS);
        for (int i = 0; i < perLevelSlots.size(); i++) {
            newMap.put(i + 1, perLevelSlots.get(i));
        }
        this.levelSlotMap = newMap;
        logger.info("Level mapping loaded: {}", levelSlotMap);
    }

    /**
     * 最大等级，即 {@code upgrade.levels} 的条目数。
     *
     * @return 最大等级
     */
    public int getMaxLevel() {
        return levelSlotMap.size();
    }

    /**
     * 指定等级的可用槽位数，直接取自 {@code upgrade.levels}；未定义该等级时按 {@code level * 9} 兜底。
     * 物理上限由 {@link com.floyd.backpack.entity.Backpack#TOTAL_CAPACITY} 保证。
     *
     * @param level 等级
     * @return 可用槽位数
     */
    public int getUsableSlots(int level) {
        return levelSlotMap.getOrDefault(level, level * 9);
    }
}
