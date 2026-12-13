# Floyd-Backpack Plugin Usage Guide

## Overview

Floyd-Backpack is a PaperMC server backpack plugin that gives each player a personal, paged backpack with upgradeable capacity. It is developed on the Floyd-Core framework, stores data in a database (SQLite / MySQL / PostgreSQL), and supports cross-server optimistic locking, legacy JSON migration, periodic auto-save, full internationalization (English / Simplified Chinese / Traditional Chinese), paid capacity upgrades via the Vault economy, and PlaceholderAPI placeholders.

## Features

- **Paged backpack**: A global slot array (max 516 slots) rendered as pages of 45 storage slots + a 9-slot navigation bar (Previous / Next / Sort / Deposit All / Withdraw All / Help / Upgrade / Return / page info), isolated by UUID
- **Upgradeable capacity**: Level → capacity is driven by the `upgrade.levels` list (default 10 levels: 15, 25, 35, 53, 65, 73, 128, 156, 256, 516 slots); upgrade costs are configured in `upgrade.costs` and charged through the Vault economy. The number of entries in `upgrade.levels` defines the max level, and the last entry is the capacity cap.
- **Database storage**: SQLite (single server) / MySQL / PostgreSQL (cross-server). Tables are created automatically on first start; `@Version` optimistic locking ensures two servers writing the same player do not overwrite each other (the later writer discards its change and logs a warning)
- **Auto-save & safe shutdown**: Dirty backpacks are periodically persisted; on quit/shutdown pending async saves are awaited before flushing, so a delayed save cannot overwrite newer data
- **Legacy data migration**: On first start legacy `backpack/*.json` files can be imported automatically (archived to `backpack-legacy-<timestamp>/`); also runnable manually via `/bp migrate`
- **Clear function**: One-click clearing with a secondary confirmation mechanism and a configurable timeout
- **Internationalization**: Built-in English / Simplified Chinese / Traditional Chinese; more languages can be added
- **PlaceholderAPI**: Exposes used / max / free slots and current level
- **Hot reload**: Reload configuration without restarting the server (`database.*` requires a restart)
- **Thread safety**: Each backpack instance holds a `ReentrantLock` guarding its in-memory item array

## Commands

| Command | Alias | Permission | Description |
|------|------|------|------|
| `/backpack` | `/bp` | `floydbackpack.open` | Open personal backpack (default action) |
| `/backpack open` | - | `floydbackpack.open` | Open personal backpack |
| `/backpack clear` | - | `floydbackpack.clear` | Clear backpack (requires secondary confirmation) |
| `/backpack clear confirm` | - | `floydbackpack.clear` | Confirm backpack clearing |
| `/backpack clear cancel` | - | `floydbackpack.clear` | Cancel clearing |
| `/backpack upgrade` | - | `floydbackpack.upgrade` | Upgrade backpack capacity (opens confirmation GUI) |
| `/backpack set-level <player> <level>` | - | `floydbackpack.admin` | Set a player's backpack level (admin) |
| `/backpack save-all` | - | `floydbackpack.saveall` | Immediately flush all backpack data to the database |
| `/backpack migrate [--dry-run] [--force]` | - | `floydbackpack.migrate` | Import legacy JSON backpack data into the database |
| `/backpack reload` | - | `floydbackpack.reload` | Reload configuration |
| `/backpack version` | - | `floydbackpack.version` | Show version information |
| `/backpack help` | - | `floydbackpack.help` | Display help information |

> Player-only commands (`open` / `clear` / `upgrade`) cannot be run from the console. Admin commands (`save-all`, `migrate`, `set-level`, `reload`, `version`, `help`) may be run from the console.

### Usage Examples

```bash
# Open backpack
/bp

# Upgrade backpack (opens confirmation GUI)
/bp upgrade

# Clear backpack (triggers secondary confirmation)
/bp clear
/bp clear confirm
/bp clear cancel

# Force-flush all data to the database
/bp save-all

# Preview a legacy data import, then import for real
/bp migrate --dry-run
/bp migrate

# Reload configuration
/bp reload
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
| `floydbackpack.upgrade` | `true` (everyone) | Allows players to upgrade backpack |
| `floydbackpack.help` | `true` (everyone) | Display help information |
| `floydbackpack.version` | `true` (everyone) | Show version information |
| `floydbackpack.admin` | `op` (administrators) | Admin commands (e.g. `set-level`) |
| `floydbackpack.saveall` | `op` (administrators) | Force-flush all backpack data |
| `floydbackpack.migrate` | `op` (administrators) | Import legacy JSON data |
| `floydbackpack.reload` | `op` (administrators) | Allows reloading configuration |

## Backpack & Upgrade

- The backpack GUI shows 45 storage slots per page plus a bottom navigation bar; locked slots (beyond the current level's capacity) are displayed as glass panes.
- Capacity per level comes from `upgrade.levels`; upgrade prices come from `upgrade.costs` (one price per upgrade step, so `costs` length = number of levels − 1).
- Clicking **Upgrade** (bottom-right) opens a confirmation GUI showing the next level's capacity and cost; confirming deducts coins via **Vault** and expands storage. Items that no longer fit after a capacity change are kept in an overflow area instead of being dropped.
- Vault is required for paid upgrades. If no economy is available, upgrades are unavailable.

## Opening the Backpack & Tool

- Use `/bp` (or `/backpack`), or a server menu button that runs the command.
- Legacy backpack tool items (an Eye of Ender tagged via `PersistentDataContainer`) are still recognized — right-click to open — and **cannot** be stored inside the backpack (clicking, dragging, Shift-moving or hotkey-swapping them into it is blocked), preventing accidental loss of the opener.

## Configuration

Configuration file location: `plugins/FloydBackpack/config.yml`.

### Complete Configuration Items

```yaml
logging:
  file:
    enable: true         # Whether to enable file logging
  level: INFO            # Log level
command:
  backpack:
    clear:
      enable: true           # Whether to enable the /bp clear command
      need-confirm: true     # Whether secondary confirmation is required before clearing
      confirm-interval: 5000 # Secondary confirmation timeout (milliseconds)
i18n:
  locale: zh_cn          # Language setting: en / zh_cn / zh_tw
database:
  type: SQLITE           # Storage backend: SQLITE (single) / MYSQL / PGSQL (cross-server)
  host: 127.0.0.1        # MYSQL / PGSQL only
  port: 3306
  name: floyd_backpack   # SQLITE: file name under the data folder (no .db suffix)
  user: root
  password: ''
  jdbc-properties: ''    # Extra JDBC connection properties, key=value joined by &
  pool-size: 10          # Connection pool size (SQLite is forced to 1)
  migrate-legacy-files: true  # Import legacy backpack/*.json on startup
autosave:
  enable: true           # Whether to enable periodic auto-save
  interval: 300000       # Auto-save interval (milliseconds, minimum 1000)
upgrade:
  enabled: true
  levels:                # Slots per level; length = max level, last entry = capacity cap
    - 15
    - 25
    - 35
    - 53
    - 65
    - 73
    - 128
    - 156
    - 256
    - 516
  costs:                 # Cost to upgrade from L(index+1) to L(index+2)
    - 5000
    - 16000
    - 46000
    - 51000
    - 58000
    - 67500
    - 71200
    - 184000
    - 292000
  placeholder-item:
    material: GRAY_STAINED_GLASS_PANE
    next-level-material: LIME_STAINED_GLASS_PANE
```

### Configuration Item Descriptions

| Path | Type | Default Value | Description |
|------|------|--------|------|
| `logging.file.enable` | boolean | `true` | Whether to output logs to file |
| `logging.level` | string | `INFO` | Log output level |
| `command.backpack.clear.enable` | boolean | `true` | Whether to enable `/bp clear` command |
| `command.backpack.clear.need-confirm` | boolean | `true` | Whether secondary confirmation is required before clearing backpack |
| `command.backpack.clear.confirm-interval` | long | `5000` | Timeout for secondary confirmation (milliseconds) |
| `i18n.locale` | string | `zh_cn` | Language locale (`en` / `zh_cn` / `zh_tw`) |
| `database.type` | string | `SQLITE` | Storage backend (`SQLITE` / `MYSQL` / `PGSQL`) |
| `database.*` | - | - | host / port / name / user / password / jdbc-properties / pool-size / migrate-legacy-files |
| `autosave.enable` | boolean | `true` | Enable periodic auto-save |
| `autosave.interval` | long | `300000` | Auto-save interval (ms, min 1000) |
| `upgrade.enabled` | boolean | `true` | Enable the upgrade feature |
| `upgrade.levels` | list<int> | `15,25,...,516` | Slots per level (length = max level, last = cap) |
| `upgrade.costs` | list<long> | `5000,...,292000` | Upgrade cost per step |
| `upgrade.placeholder-item.material` | string | `GRAY_STAINED_GLASS_PANE` | Locked-slot placeholder material |
| `upgrade.placeholder-item.next-level-material` | string | `LIME_STAINED_GLASS_PANE` | Next-level placeholder material |

### Hot Reload

After modifying the configuration file, there is no need to restart the server. Execute the following command to apply changes:

```bash
/bp reload
```

> Most settings (clear, i18n, autosave, upgrade) reload live. **`database.*` changes require a server restart.**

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

## Internationalization

The plugin includes three built-in language files:

| Language | Filename | Config Value |
|------|--------|--------|
| English | `language/en.yml` | `en` |
| Simplified Chinese | `language/zh_cn.yml` | `zh_cn` |
| Traditional Chinese | `language/zh_tw.yml` | `zh_tw` |

Switch languages by setting `i18n.locale` and running `/bp reload`. The backpack title and messages update dynamically; an already-open interface is rebuilt with the new language on the next operation without losing item contents.

### Custom Language Files

To add a language that is not built in (e.g. Japanese):

1. Create a YAML file in `plugins/FloydBackpack/language/` (e.g. `language/ja.yml`), mirroring the structure and keys of the built-in `en.yml` / `zh_cn.yml`
2. Set `i18n.locale: ja` in `config.yml`
3. Run `/bp reload`

> Custom language files must keep the same YAML structure and key names as the built-in files, otherwise they may fail to load. The default fallback message text is English; put localized text only in the locale files.

## PlaceholderAPI

When PlaceholderAPI is installed, the following placeholders are available:

| Placeholder | Description |
|------|------|
| `%floydbackpack_used%` | Used slots |
| `%floydbackpack_max%` | Total capacity (slots) |
| `%floydbackpack_free%` | Free slots |
| `%floydbackpack_level%` | Current backpack level |

## Usage Notes

1. **Clearing the backpack is an irreversible operation**; with secondary confirmation enabled, be sure to confirm before executing
2. Player-only commands (`open` / `clear` / `upgrade`) cannot be executed from the console; admin commands can be
3. Floyd-Core is embedded in the plugin as a Maven dependency, no additional installation required
4. Backpack tool items cannot be stored in the backpack interface; this prevents accidental storage that would make it impossible to open the backpack
5. After switching languages, execute `/bp reload` to make the new language settings effective
6. Changing `database.*` requires a **server restart** (the connection pool is not hot-reloaded)
7. With MySQL / PostgreSQL the plugin can share one database across servers; the `@Version` lock prevents concurrent writes from silently overwriting each other
8. It is recommended to back up the database (or the SQLite file) regularly
