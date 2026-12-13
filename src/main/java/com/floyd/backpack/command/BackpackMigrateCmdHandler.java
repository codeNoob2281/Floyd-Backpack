package com.floyd.backpack.command;

import com.floyd.backpack.BackpackPluginAccessor;
import com.floyd.backpack.constant.PermConstant;
import com.floyd.backpack.message.CommandBackpackMigrateMsg;
import com.floyd.backpack.migration.LegacyBackpackImporter;
import com.floyd.backpack.service.PlayerBackpackManager;
import com.floyd.core.command.SubCommandHandler;
import com.floyd.core.command.SubCommandMapping;
import com.floyd.core.logging.ConsoleLoggerFactory;
import com.floyd.core.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

/**
 * 历史数据迁移命令：{@code /bp migrate [--dry-run] [--force]}。
 *
 * @author floyd
 */
@SubCommandHandler(rootCommand = "backpack")
public class BackpackMigrateCmdHandler extends AbstractCmdHandler {

    private static final Logger logger = ConsoleLoggerFactory.get(BackpackMigrateCmdHandler.class);

    private final LegacyBackpackImporter legacyBackpackImporter;

    protected BackpackMigrateCmdHandler(PlayerBackpackManager playerBackpackManager,
                                        LegacyBackpackImporter legacyBackpackImporter) {
        super(playerBackpackManager);
        this.legacyBackpackImporter = legacyBackpackImporter;
    }

    /**
     * 迁移命令。异步执行（可能涉及大量文件与数据库写入），完成后回主线程输出统计。
     *
     * @param sender 命令发送者
     * @param args   原始参数（支持 --dry-run / --force）
     */
    @SubCommandMapping(commands = "migrate", permission = PermConstant.MIGRATE)
    public void onMigrateCmd(@NotNull CommandSender sender, String[] args) {
        boolean dryRun = false;
        boolean force = false;
        if (args != null) {
            for (String arg : args) {
                if ("--dry-run".equalsIgnoreCase(arg)) {
                    dryRun = true;
                } else if ("--force".equalsIgnoreCase(arg)) {
                    force = true;
                }
            }
        }

        sender.sendMessage(CommandBackpackMigrateMsg.START.content());
        boolean finalDryRun = dryRun;
        boolean finalForce = force;
        logger.info("Legacy backpack migration requested by [{}], dryRun: {}, force: {}",
                sender.getName(), finalDryRun, finalForce);

        Bukkit.getScheduler().runTaskAsynchronously(BackpackPluginAccessor.getPlugin(), () -> {
            try {
                LegacyBackpackImporter.ImportReport report = legacyBackpackImporter.importAll(finalDryRun, finalForce);
                Bukkit.getScheduler().runTask(BackpackPluginAccessor.getPlugin(), () -> {
                    if (report.total() == 0) {
                        sender.sendMessage(CommandBackpackMigrateMsg.NO_FILES.content());
                        return;
                    }
                    if (finalDryRun) {
                        sender.sendMessage(CommandBackpackMigrateMsg.DRY_RUN.content(
                                report.total(), report.imported(), report.skipped(), report.failed()));
                    } else {
                        sender.sendMessage(CommandBackpackMigrateMsg.SUMMARY.content(
                                report.total(), report.imported(), report.skipped(), report.failed()));
                    }
                });
            } catch (Exception e) {
                logger.error("Legacy backpack migration failed", e);
                Bukkit.getScheduler().runTask(BackpackPluginAccessor.getPlugin(),
                        () -> sender.sendMessage(CommandBackpackMigrateMsg.FAILED.content()));
            }
        });
    }
}
