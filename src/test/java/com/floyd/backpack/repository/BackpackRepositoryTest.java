package com.floyd.backpack.repository;

import com.floyd.backpack.database.BackpackSchema;
import com.floyd.backpack.repository.entity.BackpackItemEntity;
import com.floyd.core.database.ConnectionProvider;
import com.floyd.core.database.DatabaseType;
import com.floyd.core.database.orm.query.Condition;
import com.floyd.core.database.orm.session.SqlSession;
import com.floyd.core.database.orm.session.SqlSessionFactory;
import com.floyd.core.logging.ConsoleLogger;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link BackpackRepository} 针对文件型 SQLite 的集成测试（不依赖 Bukkit）。
 *
 * @author floyd
 */
public class BackpackRepositoryTest {

    @TempDir
    Path tempDir;

    private ConnectionProvider provider;
    private SqlSessionFactory factory;
    private BackpackRepository repository;

    @BeforeAll
    public static void initLogger() {
        ConsoleLogger.initializeFirst(java.util.logging.Logger.getGlobal(), null);
    }

    @BeforeEach
    public void setUp() throws SQLException {
        String url = "jdbc:sqlite:" + tempDir.resolve("backpack-test.db").toAbsolutePath();
        provider = new ConnectionProvider() {
            @Override
            public Connection getConnection() throws SQLException {
                return DriverManager.getConnection(url);
            }

            @Override
            public DatabaseType getType() {
                return DatabaseType.SQLITE;
            }
        };
        factory = new SqlSessionFactory(provider);
        new BackpackSchema(provider, DatabaseType.SQLITE).createTables();
        repository = new BackpackRepository(factory);
    }

    @Test
    public void testCreateTables_IsIdempotent() {
        new BackpackSchema(provider, DatabaseType.SQLITE).createTables();
        new BackpackSchema(provider, DatabaseType.SQLITE).createTables();
        assertFalse(repository.exists("nobody"));
    }

    @Test
    public void testSaveNewThenLoad_RoundTripsItemsAndOverflow() {
        Map<Integer, String> items = new HashMap<>();
        items.put(0, "AAA");
        items.put(5, "BBB");
        Map<Integer, String> overflow = new HashMap<>();
        overflow.put(200, "CCC");
        BackpackSnapshot snapshot = new BackpackSnapshot("uuid-1", "Steve", 4, 0L, items, overflow);

        SaveOutcome outcome = repository.save(snapshot);
        assertTrue(outcome.saved());
        assertEquals(1L, outcome.version());

        Optional<BackpackSnapshot> loaded = repository.load("uuid-1");
        assertTrue(loaded.isPresent());
        assertEquals(4, loaded.get().level());
        assertEquals(1L, loaded.get().version());
        assertEquals("AAA", loaded.get().items().get(0));
        assertEquals("BBB", loaded.get().items().get(5));
        assertEquals("CCC", loaded.get().overflowItems().get(200));
    }

    @Test
    public void testSave_SecondSaveIncrementsVersion() {
        repository.save(new BackpackSnapshot("uuid-2", "Alex", 1, 0L, Map.of(0, "A"), Map.of()));
        BackpackSnapshot loaded = repository.load("uuid-2").orElseThrow();

        SaveOutcome second = repository.save(new BackpackSnapshot("uuid-2", "Alex", 2,
                loaded.version(), Map.of(0, "B"), Map.of()));
        assertTrue(second.saved());
        assertEquals(2L, second.version());
        assertEquals("B", repository.load("uuid-2").orElseThrow().items().get(0));
    }

    @Test
    public void testSave_StaleVersionIsRejectedAndDataUnchanged() {
        repository.save(new BackpackSnapshot("uuid-3", "Herobrine", 1, 0L, Map.of(0, "A"), Map.of()));

        BackpackSnapshot base = repository.load("uuid-3").orElseThrow();
        // 两个持有相同版本的快照
        BackpackSnapshot writer1 = new BackpackSnapshot("uuid-3", "Herobrine", 1, base.version(),
                Map.of(0, "winner"), Map.of());
        BackpackSnapshot writer2 = new BackpackSnapshot("uuid-3", "Herobrine", 1, base.version(),
                Map.of(0, "loser"), Map.of());

        assertTrue(repository.save(writer1).saved());
        SaveOutcome stale = repository.save(writer2);
        assertTrue(stale.isStale());

        BackpackSnapshot reloaded = repository.load("uuid-3").orElseThrow();
        assertEquals("winner", reloaded.items().get(0));
        assertEquals(2L, reloaded.version());
    }

    @Test
    public void testSave_ReplacesItemRowsWithoutDuplicates() {
        repository.save(new BackpackSnapshot("uuid-4", "Notch", 2, 0L, Map.of(0, "A", 1, "B"), Map.of()));
        BackpackSnapshot loaded = repository.load("uuid-4").orElseThrow();
        repository.save(new BackpackSnapshot("uuid-4", "Notch", 2, loaded.version(), Map.of(0, "C"), Map.of()));

        try (SqlSession session = factory.openSession()) {
            long rows = session.count(BackpackItemEntity.class,
                    Condition.where(BackpackItemEntity.class)
                            .eq(BackpackItemEntity::getPlayerUuid, "uuid-4"));
            assertEquals(1L, rows);
        }
        assertEquals("C", repository.load("uuid-4").orElseThrow().items().get(0));
    }

    @Test
    public void testOverwriteIfAbsent_IsIdempotent() {
        BackpackSnapshot snapshot = new BackpackSnapshot("uuid-5", "Jeb", 1, 0L, Map.of(0, "A"), Map.of());

        assertTrue(repository.overwriteIfAbsent(snapshot));
        assertFalse(repository.overwriteIfAbsent(snapshot));
        assertEquals("A", repository.load("uuid-5").orElseThrow().items().get(0));
    }

    @Test
    public void testOverwrite_ReplacesExistingData() {
        repository.save(new BackpackSnapshot("uuid-6", "Dinnerbone", 3, 0L, Map.of(0, "OLD"), Map.of()));
        repository.overwrite(new BackpackSnapshot("uuid-6", "Dinnerbone", 2, 0L, Map.of(1, "NEW"), Map.of()));

        BackpackSnapshot loaded = repository.load("uuid-6").orElseThrow();
        assertEquals(2, loaded.level());
        assertEquals(1L, loaded.version());
        assertFalse(loaded.items().containsKey(0));
        assertEquals("NEW", loaded.items().get(1));
    }
}
