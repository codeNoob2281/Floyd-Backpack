package com.floyd.backpack.message;

import com.floyd.core.i18n.I18nMessageHolder;
import com.floyd.core.i18n.LocaleMessage;
import org.springframework.stereotype.Component;

/**
 * 历史数据迁移相关消息。
 *
 * @author floyd
 */
@Component
public class CommandBackpackMigrateMsg implements I18nMessageHolder {

    public static final LocaleMessage START =
            LocaleMessage.of("command.backpack.migrate.start", "§aMigrating legacy backpack files into the database...");

    public static final LocaleMessage DRY_RUN =
            LocaleMessage.of("command.backpack.migrate.dry-run",
                    "§e[Dry-run] total: §c{0}§e, importable: §a{1}§e, skipped: §6{2}§e, failed: §c{3}§e. No changes were made.");

    public static final LocaleMessage SUMMARY =
            LocaleMessage.of("command.backpack.migrate.summary",
                    "§aMigration finished. total: §c{0}§a, imported: §a{1}§a, skipped: §6{2}§a, failed: §c{3}§a.");

    public static final LocaleMessage NO_FILES =
            LocaleMessage.of("command.backpack.migrate.no-files", "§eNo legacy backpack JSON files were found.");

    public static final LocaleMessage FAILED =
            LocaleMessage.of("command.backpack.migrate.failed", "§cMigration failed, please check the console for details.");
}
