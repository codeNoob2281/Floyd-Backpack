# Floyd-Backpack Plugin Usage Guide

## Overview

Floyd-Backpack is a PaperMC server backpack plugin that provides each player with an independent 54-slot storage space. The plugin is developed based on the Floyd-Core framework and supports data persistence, internationalization, quick backpack access via tool items, and secondary confirmation to prevent accidental operations.

## Features

- **54-Slot Backpack**: Each player has independent double-chest capacity storage space, isolated by UUID
- **Backpack Tool**: Players automatically receive a tool item (Eye of Ender) when joining or respawning; right-click to open the backpack; to prevent accidental operations, the tool item cannot be stored in the backpack
- **Data Persistence**: Stored in a database (SQLite / MySQL / PostgreSQL); written on quit, periodically auto-saved, and batch-saved on server shutdown, with automatic migration of legacy JSON data
- **Clear Function**: One-click backpack clearing with secondary confirmation mechanism and configurable timeout
- **Internationalization**: Built-in English and Simplified Chinese, switchable via configuration file; backpack title updates dynamically with language
- **Hot Reload**: Supports reloading configuration without restarting the server
- **Thread Safety**: Backpack data uses `ReentrantLock` to ensure thread safety

## Commands

| Command | Alias | Permission | Description |
|------|------|------|------|
| `/backpack` | `/bp` | `floydbackpack.open` | Open personal backpack (default action) |
| `/backpack open` | - | `floydbackpack.open` | Open personal backpack |
| `/backpack clear` | - | `floydbackpack.clear` | Clear backpack (requires secondary confirmation) |
| `/backpack clear confirm` | - | `floydbackpack.clear` | Confirm backpack clearing |
| `/backpack clear cancel` | - | `floydbackpack.clear` | Cancel clearing |
| `/backpack reload` | - | `floydbackpack.reload` | Reload configuration |
| `/backpack help` | - | `floydbackpack.help` | Display help information |
| `/backpack migrate [--dry-run] [--force]` | - | `floydbackpack.migrate` | Import legacy JSON backpack data into the database |

> Console cannot execute backpack-related commands.

### Usage Examples

```bash
# Open backpack
/bp

# Or full command
/backpack

# Clear backpack (triggers secondary confirmation)
/bp clear

# Confirm clearing (irreversible operation)
/bp clear confirm

# Cancel clearing
/bp clear cancel

# Reload configuration
/bp reload

# View help
/bp help
```

### Clear Operation Flow

1. Enter `/bp clear`, the system displays confirmation message and countdown
2. Enter `/bp clear confirm` to confirm clearing (irreversible)
3. Enter `/bp clear cancel` to cancel the operation
4. If not confirmed within timeout, the operation automatically expires

## Permissions

| Permission Node | Default Value | Description |
|---------|--------|------|
| `floydbackpack.open` | `true` (everyone) | Allows players to open backpack |
| `floydbackpack.clear` | `op` (administrators) | Allows players to clear backpack |
| `floydbackpack.reload` | `op` (administrators) | Allows reloading configuration |
| `floydbackpack.help` | `true` (everyone) | Display help information |

## Backpack Tool

When players join the server or respawn, if there is no tool item in their inventory, they will automatically receive an **Eye of Ender** as the backpack tool.

- **Acquisition Method**: Automatically issued when players join/respawn
- **Usage Method**: Right-click while holding the tool item to open the backpack
- **Lock Protection**: The tool item **cannot** be placed into the backpack interface through clicking, dragging, Shift-moving, or hotkeys, preventing accidental storage
- **Recognition Mechanism**: Identified via `PersistentDataContainer` tags, supporting multi-language environments; also maintains backward-compatible recognition based on item type and enchantments
- **Alternative Method**: Can also use `/bp` command to open the backpack

## Configuration

Configuration file location: `plugins/FloydBackpack/config.yml`.

### Complete Configuration Items

```yaml
logging:
  file:
    enable: true       # Whether to enable file logging
  level: INFO          # Log level

command:
  backpack:
    clear:
      enable: true         # Whether to enable backpack clear command
      need-confirm: true   # Whether secondary confirmation is required before clearing
      confirm-interval: 30000  # Secondary confirmation timeout (milliseconds)

i18n:
  locale: en           # Language setting, options: en / zh_cn
```

### Configuration Item Descriptions

| Path | Type | Default Value | Description |
|------|------|--------|------|
| `logging.file.enable` | boolean | `true` | Whether to output logs to file |
| `logging.level` | string | `INFO` | Log output level |
| `command.backpack.clear.enable` | boolean | `true` | Whether to enable `/bp clear` command |
| `command.backpack.clear.need-confirm` | boolean | `true` | Whether secondary confirmation is required before clearing backpack |
| `command.backpack.clear.confirm-interval` | long | `30000` | Timeout for secondary confirmation (milliseconds) |
| `i18n.locale` | string | `en` | Language locale setting |

### Hot Reload

After modifying the configuration file, there is no need to restart the server. Execute the following command to apply changes:

```bash
/bp reload
```

## Internationalization

The plugin includes two built-in language files:

| Language | Filename | Config Value |
|------|--------|--------|
| English | `language/en.yml` | `en` |
| Simplified Chinese | `language/zh_cn.yml` | `zh_cn` |

Execute `/bp reload` after switching languages to take effect. The backpack interface title will dynamically update with the language setting. Old interfaces that are already open will be rebuilt with the new language title on next operation, without losing item contents.

### Custom Language Files

To add languages not built-in (such as Japanese), you can manually create language files:

1. Create a new YAML file in the `plugins/FloydBackpack/language/` directory (create the directory manually if it doesn't exist)
2. Refer to the structure of built-in language files and translate all message keys. For example, create a Japanese file `language/ja.yml`:

```yaml
command:
  backpack:
    console-not-allowed: "§cコンソールからこのコマンドを実行できません。"
    reload:
      start: "§a設定を再読み込み中..."
      success: "§a再読み込みが完了しました ({0}ms)。"
      failure: "§c再読み込みに失敗しました。コンソールを確認してください。"
    help:
      line1: "§b[Floyd-Backpack] §a§lヘルプ"
      line2: "§6§n>> コマンド"
      line3: "§3/bp open §e- §7バックパックを開く"
      line4: "§3/bp clear §e- §7バックパックを空にする"
      line5: "§3/bp reload §e- §7設定を再読み込み"
      line6: "§e詳細: §f§nhttps://github.com/codeNoob2281/Floyd-Backpack"
    clear:
      feature-disabled: "§cバックパックを空にする機能は無効です。"
      pending-operation-exists: "§e保留中の確認操作があります。続行してください。"
      confirm-delete: "§6バックパックを空にしてもよろしいですか？この操作は元に戻せません。"
      confirm-timeout: "§9残り {0} 秒以内に確認してください。"
      no-active-operation: "§e有効な確認操作がありません。"
      operation-cancelled: "§eバックパックを空にする操作はキャンセルされました。"
      cleared: "§aバックパックを空にしました。§c{0}§a 個のアイテムを削除。"
      tip-confirm: "§6確認するには §c/bp clear confirm §6を入力"
      tip-cancel: "§6キャンセルするには §c/bp clear cancel §6を入力"
      operation-expired: "§e[Floyd-Backpack] §6前回の操作は期限切れです。"
chest-ui:
  backpack-title: "§6{0}のバックパック"
backpack-tool:
  item-name: "§b[Floyd-Backpack]§6 右クリックでバックパックを開く"
  lore-line1: "§aこのアイテムを持って右クリックでバックパックを開く"
  lore-line2: "§aまたは /bp コマンドを使用"
```

3. Modify the language configuration in `config.yml`:

```yaml
i18n:
  locale: ja
```

4. Execute `/bp reload` to make the new language effective

> Language files must maintain the same YAML structure and key names as built-in files, otherwise the plugin may fail to load correctly. If the plugin cannot automatically read external language files, place the file in the source code `src/main/resources/language/` directory and rebuild.

## Data Storage

Backpack data is stored in a database. Three backends are supported:

| Type | `database.type` | Use case |
|------|-----------------|----------|
| SQLite | `SQLITE` | Single server, zero config, file at `plugins/FloydBackpack/floyd_backpack.db` |
| MySQL | `MYSQL` | Shared backpack across servers (cross-server) |
| PostgreSQL | `PGSQL` | Shared backpack across servers (cross-server) |

### Configuration examples

SQLite (default, single server):

```yaml
database:
  type: SQLITE
  name: floyd_backpack
```

MySQL (shared across servers):

```yaml
database:
  type: MYSQL
  host: 127.0.0.1
  port: 3306
  name: floyd_backpack
  user: root
  password: 'your-password'
  # Extra JDBC connection properties (passed to the MySQL/PG driver, not URL params; empty by default)
  # MySQL 8 with caching_sha2_password over a non-SSL connection needs allowPublicKeyRetrieval=true;
  # useSSL is deprecated, prefer sslMode (e.g. sslMode=DISABLED/PREFERRED)
  jdbc-properties: ''
  pool-size: 10
```

PostgreSQL:

```yaml
database:
  type: PGSQL
  host: 127.0.0.1
  port: 5432
  name: floyd_backpack
  user: postgres
  password: 'your-password'
  jdbc-properties: 'sslmode=prefer'
  pool-size: 10
```

> JDBC drivers (SQLite / MySQL / PostgreSQL) are pulled from Maven Central at first startup via `plugin.yml` `libraries` and are **not bundled into the plugin jar**. The first start needs network access; afterwards the local cache is used.
> If the server cannot reach Maven Central, pre-place the driver jar under the server's `libraries/` in its Maven layout (e.g. `libraries/org/xerial/sqlite-jdbc/3.44.1.0/` with a minimal `pom`), or use a reachable mirror; otherwise the plugin fails to enable with `Error resolving libraries`.

### Tables

- `floyd_backpack`: one row per player (UUID primary key), holds level, optimistic-lock version and update time
- `floyd_backpack_item`: one row per slot, holds the item base64 and whether it is overflow

Tables are created automatically on first startup (`CREATE TABLE IF NOT EXISTS`).

### Cross-server deployment

1. Point every sub-server at the **same** MySQL / PostgreSQL database with identical `database.type`, `host`, `port`, `name`
2. A player's data is written on quit from server A and loaded asynchronously on join to server B
3. When two servers write the same player concurrently, the metadata row version acts as an optimistic lock: the first writer wins, the second discards its change (a warn log is printed) and reloads from the database on next join
4. SQLite forces the connection pool size to 1 (single writer) and enables WAL

### Save timing

- On player quit (written and removed from memory)
- Periodic autosave (`autosave`, dirty backpacks only)
- On server shutdown (all online players)
- Manual `/bp save-all`

### Legacy data migration (upgrading from 1.2.x)

Before 1.3.0 the backpack lived in `plugins/FloydBackpack/backpack/<player-UUID>.json`. On first startup, when `database.migrate-legacy-files: true` (default), the plugin imports every legacy JSON in the background:

- Successfully imported files are moved to `plugins/FloydBackpack/backpack-legacy-<timestamp>/` (not deleted, for rollback checks)
- Players already present in the database are skipped
- Files that fail to parse stay in place and an error is logged

You can also run it manually:

```bash
# Dry run: counts only, no writes, no file moves
/bp migrate --dry-run

# Actual import (skip existing players)
/bp migrate

# Force overwrite existing players
/bp migrate --force
```

> Back up the whole `plugins/FloydBackpack/` directory (including the old `backpack/` data) before upgrading. Also back up the database before downgrading to 1.2.x, because 1.2.x only reads JSON files.

### Backup tips

- SQLite: copy `plugins/FloydBackpack/floyd_backpack.db` regularly (run `/bp save-all` first)
- MySQL / PostgreSQL: dump the `floyd_backpack` and `floyd_backpack_item` tables with `mysqldump` / `pg_dump`

## Usage Notes

1. **Clearing the backpack is an irreversible operation**; with secondary confirmation enabled, be sure to confirm before executing
2. **Console cannot execute any backpack commands**
3. Floyd-Core is embedded in the plugin as a Maven dependency, no additional installation required
4. Backpack tool items cannot be stored in the backpack interface; this prevents accidental storage that would make it impossible to open the backpack
5. After switching languages, execute `/bp reload` to make the new language settings effective
6. Changing `database.*` requires a **server restart** (the connection pool is not hot-reloaded)