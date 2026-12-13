# AGENTS.md

This file provides guidance to AI coding agents when working with code in this repository.

## Project rules

Rule files live in `.agents/rules/`. Load the relevant one when its trigger applies:

- [Plugin deployment & debugging](.agents/rules/plugin-deployment.md) — when to build/deploy/test the plugin via the `minecraft-plugin-debug` project skill.
- [Plugin permission nodes](.agents/rules/plugin-permissions.md) — permission naming rules and the three places a permission must be registered.

Project skills live in `.agents/skills/` (e.g. `.agents/skills/minecraft-plugin-debug/SKILL.md`).

## Build

```bash
# Build JDK must match <java.version> in pom.xml (21)
mvn clean package
```

Output jar: `target/Floyd-Backpack-<version>.jar`. Maven shade plugin bundles all dependencies (Floyd-Core); JDBC drivers are excluded and loaded at runtime via `plugin.yml` `libraries`.

Tests: JUnit 5 (`mvn test`). `LegacyBackpackJsonTest` covers the legacy JSON parser; `BackpackRepositoryTest` runs the repository against a temp-file SQLite database without Bukkit.

## Architecture

### Plugin lifecycle (Floyd-Core framework)

`FloydBackpackPlugin` extends `FloydPlugin` (from floyd-core), which wraps Paper's `JavaPlugin` with Spring DI.

- `initialize()` — called on plugin enable. Registers Bukkit event listeners and schedules the background legacy-JSON migration.
- `cleanup()` — called on plugin disable. Cancels autosave and saves all backpack data to the database.
- `reload()` — custom reload: `SettingsReloadManager.reload()` (which also re-runs `SettingsReloadAware` listeners such as `BackpackLevelConfig`) → `ConfirmOperationManager.reload()` → autosave task reload → logger reload. Database settings are NOT hot-reloaded; changing `database.*` needs a restart.
- `getCustomConfigClasses()` — returns the `@Configuration` inner class that enables `@ComponentScan` over `com.floyd.backpack` and `com.floyd.core`.

### Command system (Floyd-Core `@SubCommandHandler`)

Commands are NOT registered in `plugin.yml` programmatically. Instead:

1. `plugin.yml` declares only the root command `/backpack` (alias `/bp`).
2. Handler classes use `@SubCommandHandler(rootCommand = "backpack")` at class level.
3. Individual methods use `@SubCommandMapping(commands = "...", permission = "...")`.
4. Floyd-Core's Spring component scan discovers handlers and auto-registers subcommand routing.
5. All handlers extend `AbstractCmdHandler` (holds `PlayerBackpackManager` reference). `BackpackSubCmdHandler`, `BackpackClearCmdHandler`, `BackpackUpgradeCmdHandler` and `BackpackMigrateCmdHandler` are separate handlers sharing the same root command namespace.
6. The fallback method (`isFallback = true`) catches unknown subcommands and shows help.

To add a new subcommand: create a class extending `AbstractCmdHandler`, annotate with `@SubCommandHandler(rootCommand = "backpack")`, add methods with `@SubCommandMapping`. No other registration needed — Spring scan picks it up automatically.

### Message / i18n system (Floyd-Core)

- Message classes implement `I18nMessageHolder` (marker interface) and define `public static final LocaleMessage` fields via `LocaleMessage.of(key, defaultEnglish)`.
- Floyd-Core's `I18nMessageProvider` scans all `I18nMessageHolder` implementations at startup and maps keys → locale-specific values from `language/<locale>.yml` files.
- `LocaleMessage.content(args...)` resolves the message for the current locale (set in `config.yml` → `i18n.locale`).
- **The default value (2nd arg of `LocaleMessage.of`) must be English, never Chinese.** It is the fallback used when a key is missing from `language/<locale>.yml` (and before the provider initializes); all Chinese text belongs only in `language/zh_cn.yml` / `zh_tw.yml`. The default is rendered through `MessageFormat`, so a literal apostrophe must be doubled (`''`).

### Backpack entity & inventory lifecycle

`Backpack` implements `InventoryHolder`. Key behaviors:

- **Global slot array + paging**: items are stored in a fixed `ItemStack[TOTAL_CAPACITY]` (516) indexed by global slot; the GUI renders `STORAGE_PER_PAGE = 45` slots per page plus a 9-slot nav bar.
- **Lazy view creation**: `getInventory()` builds the current page view on first use; `openPage()` syncs the open view back into the slot array before switching pages.
- **Size validation**: usable slots come from `BackpackLevelConfig`, derived from the `upgrade.levels` list (its length defines the max level, its last entry the capacity cap); `usableSlots` is clamped to `1..TOTAL_CAPACITY`.
- **Concurrency**: `ReentrantLock lock` per backpack instance guards the in-memory item array; `dirty`/`version` are `volatile`. Persistence to the database happens in `PlayerBackpackManager`.

### Persistence (`PlayerBackpackManager` + `repository/`)

- In-memory: `ConcurrentHashMap<String, Backpack>` keyed by UUID.
- Database: SQLite (single server) / MySQL / PostgreSQL (cross-server), driven by `database.*` config owned by Floyd-Core. `FloydBackpackPlugin` is annotated `@EnableDatabase`, so the framework builds the `DatabaseManager` (HikariCP pool, pool size forced to 1 on SQLite) and auto-wires the ORM chain (`TypeHandlerRegistry`, `EntityMetaRegistry`, `SqlDialect`, `SqlSessionFactory`, `TransactionTemplate`) — the plugin declares none of these beans. JDBC drivers are declared in `plugin.yml` `libraries` and pulled from Maven Central at runtime, never shaded.
- Schema: `database/BackpackSchema` creates two tables through the Floyd-Core `Create` builder — `floyd_backpack` (one row per player, `player_uuid` natural PK, `@Version` optimistic lock, `updated_at` epoch millis) and `floyd_backpack_item` (one row per slot, auto-increment PK, `item_data` base64). The auto-increment id type is chosen per dialect because SQLite only allows `AUTOINCREMENT` on `INTEGER PRIMARY KEY`.
- Entities: `repository/entity/BackpackMetaEntity` (`@Id(INPUT)`, `@Version`) and `BackpackItemEntity` (`@Id(AUTO)`). `BackpackStateCodec` converts `Backpack` ↔ `BackpackSnapshot` (same base64 format as the legacy JSON).
- Load: `getBackpack()` → `computeIfAbsent` → `createBackpack()`, which uses a snapshot preloaded on `PlayerJoin` (`preload`) or loads synchronously. If the database has no row but a legacy JSON file exists, the snapshot is lazily imported first.
- Save: `persist()` → `BackpackRepository.save()` in a `TransactionTemplate`. The metadata row uses `@Version` optimistic locking (`UPDATE ... WHERE player_uuid = ? AND version = ?`); a 0-row update with the row still present means another server wrote first, so the transaction rolls back and the local change is discarded (warn log). Items are replaced wholesale (delete + `batchInsert`) in the same transaction.
- Concurrency: `flushBackpack()` (on quit) and `saveAllBackpack()` (on shutdown) first wait for any in-flight async autosave (`PENDING_SAVES`), so a delayed autosave cannot overwrite newer data from another server.
- Version semantics: new row starts at version 1; each successful save increments it; the in-memory `Backpack.version` tracks the database value so the next save can be validated.
- Legacy migration: `migration/LegacyBackpackImporter` scans `plugins/FloydBackpack/backpack/*.json` on startup (and via `/bp migrate`), imports them with `overwriteIfAbsent`, archives successful files to `backpack-legacy-<timestamp>/`, and leaves failed files in place.
- Note: `BackpackPluginAccessor.getLegacyBackpackDataPath()` is only for migration; nothing writes files there anymore.

### Config system (ConfigMe via Floyd-Core)

- ConfigMe properties are defined in `setting/properties/` as `public static final` fields (e.g., `BooleanProperty`, `LongProperty`).
- `PluginSettingsManager` (from Floyd-Core) manages the `PropertiesHolder` and YAML file.
- `SettingsReloadManager.reload()` wraps `pluginSettingsManager.reload()`.
- Simple string/int/bool properties use ConfigMe. For dynamic YAML maps (like future `levels:` sections), read the raw YAML directly from the config file.

### Event listener (`BackpackEventListener`)

Spring-managed bean (created in `EventRegistry`), registered manually in `FloydBackpackPlugin.initialize()` via `Bukkit.getPluginManager().registerEvents()`.

Handles: `PlayerJoin` (preload backpack data async + backpack-only join tip), `PlayerQuit` (flush to database), `PlayerInteract` (right-click tool → open backpack), `InventoryClick`/`InventoryDrag` (prevent tool items from entering backpack, nav bar clicks).

### Tool item identification (`OpenBackpackTool`)

Uses `PersistentDataContainer` key `floydbackpack:backpack_tool` (Boolean) as primary identification. Falls back to matching `ENDER_EYE` + `UNBREAKING` 10 enchantment for legacy items without PDC tags.

### Dependency injection (`EventRegistry`)

`@Configuration` class with `@Bean` factory methods. Currently only declares `BackpackEventListener`. Command handlers are auto-detected by Floyd-Core's subcommand scanner — they do NOT need `@Bean` definitions here.

## Key patterns for new features

- **New subcommand**: extend `AbstractCmdHandler` → add `@SubCommandHandler` + `@SubCommandMapping` methods.
- **New messages**: create a class implementing `I18nMessageHolder`, add `LocaleMessage` static fields, add corresponding keys to `language/*.yml`.
- **New config properties**: add ConfigMe `Property` fields in `setting/properties/`, add corresponding YAML to `config.yml`.
- **New event handling**: add `@EventHandler` methods in `BackpackEventListener` (or create a new listener and register it in `EventRegistry` + `FloydBackpackPlugin.initialize()`).
- **PDC-based item tagging**: follow the `OpenBackpackTool` pattern — use `NamespacedKey("floydbackpack", "<key>")` + `PersistentDataType`.
