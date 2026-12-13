package com.floyd.backpack.repository;

import com.floyd.backpack.repository.entity.BackpackItemEntity;
import com.floyd.backpack.repository.entity.BackpackMetaEntity;
import com.floyd.core.database.orm.query.Condition;
import com.floyd.core.database.orm.session.SqlSession;
import com.floyd.core.database.orm.session.SqlSessionFactory;
import com.floyd.core.database.orm.session.TransactionTemplate;
import com.floyd.core.logging.ConsoleLoggerFactory;
import com.floyd.core.logging.Logger;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 背包数据仓储：把 {@link BackpackSnapshot} 读写到数据库。
 * <p>
 * 全部通过 Floyd-Core ORM 完成：{@code selectById} / {@code selectList} / {@code insert} /
 * {@code delete} / {@code batchInsert}，以及带 {@code @Version} 乐观锁的 {@code updateById}。
 * 元数据行与物品行在同一事务内写入，其他连接看不到中间态。
 *
 * @author floyd
 */
@Component
public class BackpackRepository {

    private static final Logger logger = ConsoleLoggerFactory.get(BackpackRepository.class);

    private final SqlSessionFactory sessionFactory;
    private final TransactionTemplate transactions;

    public BackpackRepository(SqlSessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
        this.transactions = sessionFactory.transactionTemplate();
    }

    /**
     * 读取一名玩家的背包快照。
     *
     * @param playerUuid 玩家 UUID 字符串
     * @return 存在则返回快照，否则 {@link Optional#empty()}
     */
    public Optional<BackpackSnapshot> load(String playerUuid) {
        try (SqlSession session = sessionFactory.openSession()) {
            BackpackMetaEntity meta = session.selectById(BackpackMetaEntity.class, playerUuid);
            if (meta == null) {
                return Optional.empty();
            }
            Map<Integer, String> items = new LinkedHashMap<>();
            Map<Integer, String> overflow = new LinkedHashMap<>();
            for (BackpackItemEntity row : selectItems(session, playerUuid)) {
                if (Boolean.TRUE.equals(row.getOverflow())) {
                    overflow.put(row.getSlotIndex(), row.getItemData());
                } else {
                    items.put(row.getSlotIndex(), row.getItemData());
                }
            }
            return Optional.of(new BackpackSnapshot(meta.getPlayerUuid(), meta.getPlayerName(), meta.getLevel(),
                    meta.getVersion(), items, overflow));
        }
    }

    /**
     * 判断库中是否已有该玩家。
     *
     * @param playerUuid 玩家 UUID 字符串
     * @return 存在返回 {@code true}
     */
    public boolean exists(String playerUuid) {
        try (SqlSession session = sessionFactory.openSession()) {
            return session.selectById(BackpackMetaEntity.class, playerUuid) != null;
        }
    }

    /**
     * 保存快照：乐观锁保护下更新元数据，并整体替换物品行。
     *
     * @param snapshot 待保存快照，{@code version} 为加载时的版本
     * @return 保存结果：成功或版本冲突
     */
    public SaveOutcome save(BackpackSnapshot snapshot) {
        try {
            BackpackMetaEntity meta = transactions.execute(session -> {
                BackpackMetaEntity entity = metaOf(snapshot);
                entity.setUpdatedAt(System.currentTimeMillis());
                int affected = session.updateById(entity);
                if (affected == 0) {
                    boolean exists = session.selectById(BackpackMetaEntity.class, snapshot.playerUuid()) != null;
                    if (exists) {
                        // 版本已变（另一实例先写入），整事务回滚
                        throw new StaleBackpackException(snapshot.playerUuid());
                    }
                    entity.setVersion(1L);
                    entity.setUpdatedAt(System.currentTimeMillis());
                    session.insert(entity);
                }
                replaceItems(session, snapshot);
                // 乐观锁的新版本号在事务提交时才写回实体，故返回实体、提交后再读取
                return entity;
            });
            return SaveOutcome.saved(meta.getVersion());
        } catch (StaleBackpackException e) {
            logger.warn("Stale snapshot rejected for player [{}] (version {})", snapshot.playerName(), snapshot.version());
            return SaveOutcome.stale();
        }
    }

    /**
     * 仅当库中没有该玩家时写入（历史迁移用，幂等）。
     *
     * @param snapshot 待导入快照
     * @return 真正写入返回 {@code true}，已存在跳过返回 {@code false}
     */
    public boolean overwriteIfAbsent(BackpackSnapshot snapshot) {
        return transactions.execute(session -> {
            if (session.selectById(BackpackMetaEntity.class, snapshot.playerUuid()) != null) {
                return false;
            }
            insertFresh(session, snapshot);
            return true;
        });
    }

    /**
     * 强制覆盖（历史迁移 {@code --force} 用）：删除既有行后以版本 1 重新写入。
     *
     * @param snapshot 待写入快照
     */
    public void overwrite(BackpackSnapshot snapshot) {
        transactions.run(session -> {
            deleteItems(session, snapshot.playerUuid());
            session.deleteById(BackpackMetaEntity.class, snapshot.playerUuid());
            insertFresh(session, snapshot);
        });
    }

    private void insertFresh(SqlSession session, BackpackSnapshot snapshot) {
        BackpackMetaEntity meta = metaOf(snapshot);
        meta.setVersion(1L);
        meta.setUpdatedAt(System.currentTimeMillis());
        session.insert(meta);
        List<BackpackItemEntity> rows = itemEntitiesOf(snapshot);
        if (!rows.isEmpty()) {
            session.batchInsert(rows);
        }
    }

    private void replaceItems(SqlSession session, BackpackSnapshot snapshot) {
        deleteItems(session, snapshot.playerUuid());
        List<BackpackItemEntity> rows = itemEntitiesOf(snapshot);
        if (!rows.isEmpty()) {
            session.batchInsert(rows);
        }
    }

    private void deleteItems(SqlSession session, String playerUuid) {
        session.delete(BackpackItemEntity.class,
                Condition.where(BackpackItemEntity.class).eq(BackpackItemEntity::getPlayerUuid, playerUuid));
    }

    private List<BackpackItemEntity> selectItems(SqlSession session, String playerUuid) {
        return session.selectList(BackpackItemEntity.class,
                Condition.where(BackpackItemEntity.class).eq(BackpackItemEntity::getPlayerUuid, playerUuid));
    }

    private static BackpackMetaEntity metaOf(BackpackSnapshot snapshot) {
        BackpackMetaEntity meta = new BackpackMetaEntity();
        meta.setPlayerUuid(snapshot.playerUuid());
        meta.setPlayerName(snapshot.playerName());
        meta.setLevel(snapshot.level());
        meta.setVersion(snapshot.version());
        return meta;
    }

    private static List<BackpackItemEntity> itemEntitiesOf(BackpackSnapshot snapshot) {
        List<BackpackItemEntity> rows = new ArrayList<>(snapshot.itemCount());
        snapshot.items().forEach((slot, data) -> rows.add(itemEntity(snapshot.playerUuid(), slot, false, data)));
        snapshot.overflowItems().forEach((slot, data) -> rows.add(itemEntity(snapshot.playerUuid(), slot, true, data)));
        return rows;
    }

    private static BackpackItemEntity itemEntity(String playerUuid, int slot, boolean overflow, String data) {
        BackpackItemEntity row = new BackpackItemEntity();
        row.setPlayerUuid(playerUuid);
        row.setSlotIndex(slot);
        row.setOverflow(overflow);
        row.setItemData(data);
        return row;
    }
}
