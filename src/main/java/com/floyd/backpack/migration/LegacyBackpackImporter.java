package com.floyd.backpack.migration;

import com.floyd.backpack.BackpackPluginAccessor;
import com.floyd.backpack.repository.BackpackRepository;
import com.floyd.backpack.repository.BackpackSnapshot;
import com.floyd.backpack.service.BackpackLevelConfig;
import com.floyd.core.common.util.DateUtil;
import com.floyd.core.logging.ConsoleLoggerFactory;
import com.floyd.core.logging.Logger;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 历史 JSON 文件（{@code plugins/FloydBackpack/backpack/<uuid>.json}）到数据库的迁移。
 * <p>
 * 三种入口：
 * <ul>
 *   <li>{@link #importAll(boolean, boolean)} —— 启动扫描 / {@code /bp migrate} 全量迁移；</li>
 *   <li>{@link #importOne(String)} —— 玩家进服时懒导入，避免扫描未完成就被空背包覆盖；</li>
 *   <li>成功后把文件移动到归档目录，失败保留原地待人工处理。</li>
 * </ul>
 *
 * @author floyd
 */
@Component
public class LegacyBackpackImporter {

    private static final Logger logger = ConsoleLoggerFactory.get(LegacyBackpackImporter.class);

    private static final String UNKNOWN_PLAYER_NAME = "unknown";

    private final BackpackRepository repository;
    private final BackpackLevelConfig levelConfig;

    public LegacyBackpackImporter(BackpackRepository repository, BackpackLevelConfig levelConfig) {
        this.repository = repository;
        this.levelConfig = levelConfig;
    }

    /**
     * 全量迁移旧目录下的所有 {@code *.json}。
     *
     * @param dryRun {@code true} 只解析与统计，不写库、不移动文件
     * @param force  {@code true} 覆盖库中已存在的玩家
     * @return 迁移统计
     */
    public ImportReport importAll(boolean dryRun, boolean force) {
        Path legacyDir = BackpackPluginAccessor.getLegacyBackpackDataPath();
        if (!Files.isDirectory(legacyDir)) {
            return new ImportReport(0, 0, 0, 0, dryRun, List.of());
        }
        List<Path> files = listJsonFiles(legacyDir);
        if (files.isEmpty()) {
            return new ImportReport(0, 0, 0, 0, dryRun, List.of());
        }

        int imported = 0;
        int skipped = 0;
        int failed = 0;
        List<Path> failedFiles = new ArrayList<>();
        Path archiveDir = dryRun ? null : createArchiveDir();

        for (Path file : files) {
            String uuid = fileNameWithoutExtension(file);
            try {
                LegacyBackpackJson.LegacyBackpackData data = readLegacy(file);
                BackpackSnapshot snapshot = toSnapshot(uuid, data);
                if (dryRun) {
                    if (repository.exists(uuid) && !force) {
                        skipped++;
                    } else {
                        imported++;
                    }
                    continue;
                }
                boolean written = force ? overwriteOrInsert(snapshot) : repository.overwriteIfAbsent(snapshot);
                if (written) {
                    imported++;
                    archive(file, archiveDir);
                } else {
                    skipped++;
                }
            } catch (Exception e) {
                failed++;
                failedFiles.add(file);
                logger.error("Failed to migrate legacy backpack file [" + file.getFileName() + "]", e);
            }
        }
        ImportReport report = new ImportReport(files.size(), imported, skipped, failed, dryRun, failedFiles);
        logger.info("Legacy backpack migration finished: {}", report.summary());
        return report;
    }

    /**
     * 懒导入单个玩家：库中无记录且存在旧文件时立即导入。用于玩家进服抢跑启动扫描的场景。
     *
     * @param playerUuid 玩家 UUID 字符串
     * @return 真正导入返回 {@code true}
     */
    public boolean importOne(String playerUuid) {
        Path file = BackpackPluginAccessor.getLegacyBackpackDataPath().resolve(playerUuid + ".json");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        try {
            BackpackSnapshot snapshot = toSnapshot(playerUuid, readLegacy(file));
            if (!repository.overwriteIfAbsent(snapshot)) {
                return false;
            }
            archive(file, createArchiveDir());
            logger.info("Lazily imported legacy backpack for player [{}]", playerUuid);
            return true;
        } catch (Exception e) {
            logger.error("Failed to lazily import legacy backpack for player [" + playerUuid + "]", e);
            return false;
        }
    }

    /**
     * 是否存在该玩家的旧数据文件。
     *
     * @param playerUuid 玩家 UUID 字符串
     * @return 存在返回 {@code true}
     */
    public boolean hasLegacyFile(String playerUuid) {
        return Files.isRegularFile(BackpackPluginAccessor.getLegacyBackpackDataPath().resolve(playerUuid + ".json"));
    }

    private boolean overwriteOrInsert(BackpackSnapshot snapshot) {
        if (repository.exists(snapshot.playerUuid())) {
            repository.overwrite(snapshot);
        } else {
            repository.overwriteIfAbsent(snapshot);
        }
        return true;
    }

    private BackpackSnapshot toSnapshot(String uuid, LegacyBackpackJson.LegacyBackpackData data) {
        int usableSlots = levelConfig.getUsableSlots(data.level());
        Map<Integer, String> items = new LinkedHashMap<>();
        Map<Integer, String> overflow = new LinkedHashMap<>();
        data.slots().forEach((slot, base64) -> {
            if (slot < usableSlots) {
                items.put(slot, base64);
            } else {
                // 旧数据中超出当前配置容量的槽位（例如降级过）归入溢出，避免丢物品
                overflow.put(slot, base64);
            }
        });
        return new BackpackSnapshot(uuid, UNKNOWN_PLAYER_NAME, data.level(), 0L, items, overflow);
    }

    private static LegacyBackpackJson.LegacyBackpackData readLegacy(Path file) throws IOException {
        String json = Files.readString(file, StandardCharsets.UTF_8);
        return LegacyBackpackJson.parse(json);
    }

    private static List<Path> listJsonFiles(Path dir) {
        List<Path> files = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.json")) {
            stream.forEach(files::add);
        } catch (IOException e) {
            logger.error("Failed to list legacy backpack directory [" + dir + "]", e);
        }
        return files;
    }

    private static Path createArchiveDir() {
        Path base = BackpackPluginAccessor.getPlugin().getDataFolder().toPath();
        String name = "backpack-legacy-" + DateUtil.format(new Date(), DateUtil.PURE_DATE_TIME_FORMAT);
        Path archive = base.resolve(name);
        try {
            Files.createDirectories(archive);
        } catch (IOException e) {
            logger.warn("Failed to create legacy archive directory [" + archive + "]", e);
        }
        return archive;
    }

    private static void archive(Path file, Path archiveDir) {
        if (archiveDir == null) {
            return;
        }
        try {
            Files.move(file, archiveDir.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            logger.warn("Failed to archive legacy backpack file [" + file.getFileName() + "]", e);
        }
    }

    private static String fileNameWithoutExtension(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    /**
     * 迁移统计。
     *
     * @param total       扫描到的文件数
     * @param imported    成功导入数
     * @param skipped     跳过数（库中已存在）
     * @param failed      失败数
     * @param dryRun      是否为试运行
     * @param failedFiles 失败的文件路径（其余路径项为扫描目录）
     */
    public record ImportReport(int total, int imported, int skipped, int failed, boolean dryRun,
                               List<Path> failedFiles) {

        public String summary() {
            return "total=" + total + ", imported=" + imported + ", skipped=" + skipped + ", failed=" + failed
                    + (dryRun ? " (dry-run)" : "");
        }
    }
}
