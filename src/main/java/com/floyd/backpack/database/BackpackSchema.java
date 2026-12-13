package com.floyd.backpack.database;

import com.floyd.core.database.ConnectionProvider;
import com.floyd.core.database.DatabaseManager;
import com.floyd.core.database.DatabaseType;
import com.floyd.core.database.fields.Field;
import com.floyd.core.database.fields.FieldBoolean;
import com.floyd.core.database.fields.FieldInteger;
import com.floyd.core.database.fields.FieldLong;
import com.floyd.core.database.syntax.table.Column;
import com.floyd.core.database.syntax.table.Create;
import com.floyd.core.logging.ConsoleLoggerFactory;
import com.floyd.core.logging.Logger;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 建表 / 轻量 schema 初始化。
 * <p>
 * 使用 Floyd-Core 的 {@link Create} 构建器，{@code CREATE TABLE IF NOT EXISTS} 可重复执行。
 * 方言显式传入（不读 {@code DatabaseManager.instance}），这样单元测试可以用文件型 SQLite 直接跑。
 *
 * @author floyd
 */
@Component
public class BackpackSchema implements InitializingBean {

    public static final String TABLE_BACKPACK = "floyd_backpack";
    public static final String TABLE_ITEM = "floyd_backpack_item";

    private static final Logger logger = ConsoleLoggerFactory.get(BackpackSchema.class);

    private final ConnectionProvider connectionProvider;
    private final DatabaseType databaseType;

    @Autowired
    public BackpackSchema(DatabaseManager databaseManager) {
        this((ConnectionProvider) databaseManager, databaseManager.getType());
    }

    /**
     * 显式连接源与方言的构造器，便于单元测试用文件型 SQLite 直接建表。
     *
     * @param connectionProvider 连接源
     * @param databaseType       方言
     */
    public BackpackSchema(ConnectionProvider connectionProvider, DatabaseType databaseType) {
        this.connectionProvider = connectionProvider;
        this.databaseType = databaseType;
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        // 探活：连不上直接抛异常让插件启用失败，避免静默创建空背包
        try (var ignored = connectionProvider.getConnection()) {
            logger.info("Database connection established, type: {}", databaseType);
        }
        createTables();
    }

    /**
     * 创建元数据表与物品表。幂等，可在每次启动执行。
     */
    public void createTables() {
        try (var connection = connectionProvider.getConnection()) {
            createBackpackTable().execute(connection);
            createItemTable().execute(connection);
            logger.info("Backpack tables are ready ({} / {})", TABLE_BACKPACK, TABLE_ITEM);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create backpack tables, type: " + databaseType, e);
        }
    }

    private Create createBackpackTable() {
        Create create = Create.create(databaseType).table(TABLE_BACKPACK);
        create.column(new FieldVarchar("player_uuid", 36)).primary().notNull();
        create.column(new FieldVarchar("player_name", 64)).notNull();
        create.column(new FieldInteger("level")).notNull();
        create.column(new FieldLong("version")).notNull();
        create.column(new FieldLong("updated_at")).notNull();
        return create;
    }

    private Create createItemTable() {
        Create create = Create.create(databaseType).table(TABLE_ITEM);
        Field<?> id = autoIncrementIdField();
        create.column(id).primary().serial().notNull();
        create.column(new FieldVarchar("player_uuid", 36)).notNull();
        create.column(new FieldInteger("slot_index")).notNull();
        create.column(new FieldBoolean("overflow")).notNull();
        create.column(new FieldText("item_data")).notNull();
        return create;
    }

    /**
     * 自增主键的列类型按方言选择：SQLite 的 {@code AUTOINCREMENT} 只允许出现在
     * {@code INTEGER PRIMARY KEY} 上（{@code BIGINT PRIMARY KEY AUTOINCREMENT} 会被拒绝），
     * MySQL 用 {@code BIGINT AUTO_INCREMENT}，PostgreSQL 用 {@code SERIAL}。
     *
     * @return 适配当前方言的自增 id 字段
     */
    private Field<?> autoIncrementIdField() {
        return databaseType == DatabaseType.SQLITE ? new FieldInteger("id") : new FieldLong("id");
    }
}
