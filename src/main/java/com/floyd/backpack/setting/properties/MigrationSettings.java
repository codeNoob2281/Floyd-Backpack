package com.floyd.backpack.setting.properties;

import ch.jalu.configme.Comment;
import ch.jalu.configme.properties.BooleanProperty;
import com.floyd.core.settings.PluginSettingsHolder;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import static ch.jalu.configme.properties.PropertyInitializer.newProperty;

/**
 * 历史数据迁移配置。
 *
 * @author floyd
 */
@Component
public class MigrationSettings implements PluginSettingsHolder {

    /**
     * 启动时是否导入旧的 {@code plugins/FloydBackpack/backpack/*.json}
     */
    @Comment("Import legacy plugins/FloydBackpack/backpack/*.json into the database on startup")
    public static @NotNull BooleanProperty MIGRATE_LEGACY_FILES =
            newProperty("database.migrate-legacy-files", true);
}
