# Floyd-Backpack 插件使用指南

## 概述

Floyd-Backpack 是一个基于 PaperMC 的背包插件，为每位玩家提供独立的、可分页并可升级容量的个人仓库。插件基于 Floyd-Core 框架开发，数据存数据库（SQLite / MySQL / PostgreSQL），支持跨服乐观锁、旧 JSON 数据迁移、定时自动保存、完整国际化（英 / 简中 / 繁中）、Vault 经济升级与 PlaceholderAPI 变量。

## 功能

- **多页背包**: 全局槽位数组（最大 516 格）按页渲染，每页 45 个存储格 + 9 格导航栏（上一页 / 下一页 / 整理 / 全部存入 / 全部取出 / 操作说明 / 升级 / 返回 / 页码），数据按 UUID 隔离
- **容量升级**: 等级→容量由 `upgrade.levels` 列表控制（默认 10 级：15,25,35,53,65,73,128,156,256,516 格），升级费用由 `upgrade.costs` 配置并通过 Vault 经济扣费；`upgrade.levels` 的条目数即最大等级，最后一项即容量上限
- **数据库存储**: SQLite（单体）/ MySQL / PostgreSQL（跨服共库），首次启动自动建表；`@Version` 乐观锁，多服同写同一玩家时后写者放弃覆盖并记 warn
- **自动保存与安全关服**: 定时保存脏数据；退出/关服前等待在途异步保存，避免延迟写入覆盖新数据
- **历史数据迁移**: 首次启动可自动导入旧 `backpack/*.json`，成功后归档到 `backpack-legacy-<时间戳>/`；也可 `/bp migrate` 手动迁移
- **清空功能**: 一键清空背包，带二次确认机制与可配置超时
- **国际化**: 内置英文 / 简体中文 / 繁体中文，可动态切换与扩展
- **PlaceholderAPI**: 暴露已用 / 总 / 剩余格数与当前等级变量
- **热重载**: 支持不重启服务器重新加载配置（`database.*` 需重启）
- **并发安全**: 每个背包实例使用 `ReentrantLock` 保证线程安全

## 命令

| 命令 | 别名 | 权限 | 描述 |
|------|------|------|------|
| `/backpack` | `/bp` | `floydbackpack.open` | 打开个人背包（默认操作） |
| `/backpack open` | - | `floydbackpack.open` | 打开个人背包 |
| `/backpack clear` | - | `floydbackpack.clear` | 清空背包（需二次确认） |
| `/backpack clear confirm` | - | `floydbackpack.clear` | 确认清空背包 |
| `/backpack clear cancel` | - | `floydbackpack.clear` | 取消清空 |
| `/backpack upgrade` | - | `floydbackpack.upgrade` | 升级背包容量（打开确认界面） |
| `/backpack set-level <玩家> <等级>` | - | `floydbackpack.admin` | 设置指定玩家的背包等级（管理员） |
| `/backpack save-all` | - | `floydbackpack.saveall` | 立即将所有背包数据落库 |
| `/backpack migrate [--dry-run] [--force]` | - | `floydbackpack.migrate` | 导入历史 JSON 背包数据到数据库 |
| `/backpack reload` | - | `floydbackpack.reload` | 重新加载配置 |
| `/backpack version` | - | `floydbackpack.version` | 显示版本信息 |
| `/backpack help` | - | `floydbackpack.help` | 显示帮助信息 |

> 玩家专属命令（`open` / `clear` / `upgrade`）不能由控制台执行；管理命令（`save-all`、`migrate`、`set-level`、`reload`、`version`、`help`）可由控制台执行。

### 使用示例

```bash
# 打开背包
/bp

# 升级背包（打开确认界面）
/bp upgrade

# 清空背包（触发二次确认）
/bp clear
/bp clear confirm
/bp clear cancel

# 立即将所有数据落库
/bp save-all

# 先试运行预览历史迁移，再正式导入
/bp migrate --dry-run
/bp migrate

# 重新加载配置
/bp reload
```

### 清空操作流程

1. 输入 `/bp clear`，系统提示确认信息并显示倒计时
2. 输入 `/bp clear confirm` 确认清空（不可逆）
3. 输入 `/bp clear cancel` 取消操作
4. 若超时未确认，操作自动失效

## 权限

| 权限节点 | 默认值 | 描述 |
|---------|--------|------|
| `floydbackpack.open` | `true`（所有人） | 允许玩家打开背包 |
| `floydbackpack.clear` | `op`（管理员） | 允许玩家清空背包 |
| `floydbackpack.upgrade` | `true`（所有人） | 允许玩家升级背包 |
| `floydbackpack.help` | `true`（所有人） | 显示帮助信息 |
| `floydbackpack.version` | `true`（所有人） | 显示版本信息 |
| `floydbackpack.admin` | `op`（管理员） | 管理员命令（如 `set-level`） |
| `floydbackpack.saveall` | `op`（管理员） | 立即触发全量保存 |
| `floydbackpack.migrate` | `op`（管理员） | 导入历史 JSON 数据 |
| `floydbackpack.reload` | `op`（管理员） | 允许重新加载配置 |

## 背包与升级

- 背包界面每页 45 个存储格 + 底部导航栏；超出当前等级容量的锁定格显示为玻璃板占位符。
- 每级容量取 `upgrade.levels`，升级价格取 `upgrade.costs`（费用条数 = 等级数 − 1）。
- 点击「升级仓库」（右下角）打开确认界面，显示下一级容量与费用；确认后经 **Vault** 扣费并扩容。容量变化后放不下的物品进入溢出区，不会丢失。
- 升级依赖 **Vault** 经济；无经济时不可升级。

## 打开背包与背包工具

- 使用 `/bp`（或 `/backpack`），或由服务器菜单按钮执行该命令打开。
- 旧版背包工具（经 `PersistentDataContainer` 标记的末影之眼）仍被识别，右键即可打开；该工具物品**无法**存入背包（点击、拖拽、Shift 移动、快捷键均被拦截），避免误存后无法打开背包。

## 配置

配置文件位于 `plugins/FloydBackpack/config.yml`。

### 完整配置项

```yaml
logging:
  file:
    enable: true         # 是否启用文件日志
  level: INFO            # 日志级别
command:
  backpack:
    clear:
      enable: true           # 是否启用背包清空命令
      need-confirm: true     # 清空前是否需要二次确认
      confirm-interval: 5000 # 二次确认超时时间（毫秒）
i18n:
  locale: zh_cn          # 语言设置，可选 en / zh_cn / zh_tw
database:
  type: SQLITE           # 存储后端：SQLITE（单体）/ MYSQL / PGSQL（跨服）
  host: 127.0.0.1        # 仅 MYSQL / PGSQL
  port: 3306
  name: floyd_backpack   # SQLITE：数据目录下的文件名（不含 .db 后缀）
  user: root
  password: ''
  jdbc-properties: ''    # 额外 JDBC 连接属性，key=value 以 & 连接
  pool-size: 10          # 连接池大小（SQLite 强制为 1）
  migrate-legacy-files: true  # 启动时导入旧 backpack/*.json
autosave:
  enable: true           # 是否启用定时自动保存
  interval: 300000       # 自动保存间隔（毫秒，最小 1000）
upgrade:
  enabled: true
  levels:                # 每级槽位数；条目数 = 最大等级，末项 = 容量上限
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
  costs:                 # 从 L(索引+1) 升到 L(索引+2) 的费用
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

### 配置项说明

| 路径 | 类型 | 默认值 | 描述 |
|------|------|--------|------|
| `logging.file.enable` | boolean | `true` | 是否将日志输出到文件 |
| `logging.level` | string | `INFO` | 日志输出级别 |
| `command.backpack.clear.enable` | boolean | `true` | 是否启用 `/bp clear` 命令 |
| `command.backpack.clear.need-confirm` | boolean | `true` | 清空背包前是否需要二次确认 |
| `command.backpack.clear.confirm-interval` | long | `5000` | 二次确认的超时时间（毫秒） |
| `i18n.locale` | string | `zh_cn` | 语言区域设置（`en` / `zh_cn` / `zh_tw`） |
| `database.type` | string | `SQLITE` | 存储后端（`SQLITE` / `MYSQL` / `PGSQL`） |
| `database.*` | - | - | host / port / name / user / password / jdbc-properties / pool-size / migrate-legacy-files |
| `autosave.enable` | boolean | `true` | 是否启用定时自动保存 |
| `autosave.interval` | long | `300000` | 自动保存间隔（毫秒，最小 1000） |
| `upgrade.enabled` | boolean | `true` | 是否启用升级功能 |
| `upgrade.levels` | list<int> | `15,25,...,516` | 每级槽位数（条目数 = 最大等级，末项 = 上限） |
| `upgrade.costs` | list<long> | `5000,...,292000` | 每级升级费用 |
| `upgrade.placeholder-item.material` | string | `GRAY_STAINED_GLASS_PANE` | 锁定格占位符材质 |
| `upgrade.placeholder-item.next-level-material` | string | `LIME_STAINED_GLASS_PANE` | 下一级解锁格占位符材质 |

### 热重载

修改配置文件后，无需重启服务器，执行以下命令即可生效：

```bash
/bp reload
```

> 大部分配置（清空、i18n、自动保存、升级）可热重载；**`database.*` 修改后需重启服务器**。

## 数据存储

背包数据存放在数据库中，支持三种后端：

| 类型 | `database.type` | 适用场景 |
|------|-----------------|----------|
| SQLite | `SQLITE` | 单体服务器，零配置，数据库文件在 `plugins/FloydBackpack/floyd_backpack.db` |
| MySQL | `MYSQL` | 多服共享背包（跨服场景） |
| PostgreSQL | `PGSQL` | 多服共享背包（跨服场景） |

### 配置示例

SQLite（默认，单体服务器）：

```yaml
database:
  type: SQLITE
  name: floyd_backpack
```

MySQL（多服共库）：

```yaml
database:
  type: MYSQL
  host: 127.0.0.1
  port: 3306
  name: floyd_backpack
  user: root
  password: 'your-password'
  # 额外 JDBC 连接属性（作为驱动连接属性传给 MySQL/PG，非 URL 参数；默认空）
  # MySQL 8 使用 caching_sha2_password 且非 SSL 连接时按需加 allowPublicKeyRetrieval=true；
  # useSSL 已弃用，建议改用 sslMode（如 sslMode=DISABLED/PREFERRED）
  jdbc-properties: ''
  pool-size: 10
```

PostgreSQL：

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

> JDBC 驱动（SQLite / MySQL / PostgreSQL）通过 `plugin.yml` 的 `libraries` 在首次启动时从 Maven Central 拉取，**不打包进插件 jar**。首次启动需能访问外网，之后走本地缓存。
> 若服务器无法访问 Maven Central，可提前把驱动 jar 放到服务端 `libraries/` 下对应的 Maven 目录（如 `libraries/org/xerial/sqlite-jdbc/3.44.1.0/`，同时放一份最简 `pom`），或改用可访问的内网镜像，否则插件会因 `Error resolving libraries` 无法启用。

### 表结构

- `floyd_backpack`：一名玩家一行（UUID 主键），保存等级、乐观锁版本号与更新时间
- `floyd_backpack_item`：一个槽位一行，保存物品 base64 数据与是否溢出

表在首次启动时自动创建（`CREATE TABLE IF NOT EXISTS`），无需手动建表。

### 跨服部署

1. 所有子服配置**同一个** MySQL / PostgreSQL 库，且 `database.type`、`host`、`port`、`name` 完全一致
2. 玩家在 A 服退出后数据立即落库；进入 B 服时异步加载最新数据
3. 两台服务器同时写同一玩家时，元数据行的版本号做乐观锁：先写入者生效，后写入者放弃本次修改（日志 warn），下次进服从库重读
4. SQLite 的连接池大小会被强制为 1（单写者），并使用 WAL 模式

### 保存时机

- 玩家退出服务器时落库并从内存移除
- 定时自动保存（`autosave`，仅写脏数据）
- 服务器关闭时批量保存所有在线玩家数据
- 手动 `/bp save-all`

### 历史数据迁移（从 1.2.x 升级）

1.3.0 之前版本把背包保存在 `plugins/FloydBackpack/backpack/<玩家UUID>.json`。首次启动时若 `database.migrate-legacy-files: true`（默认），插件会在后台自动导入所有旧 JSON：

- 成功导入的文件移动到 `plugins/FloydBackpack/backpack-legacy-<时间戳>/`（不删除，便于回滚核对）
- 库中已存在的玩家跳过
- 解析失败的文件保留原地并打印错误日志

也可手动执行：

```bash
# 试运行：只统计，不写库、不移动文件
/bp migrate --dry-run

# 实际导入（已存在的跳过）
/bp migrate

# 强制覆盖已存在的玩家
/bp migrate --force
```

> 升级前请先备份 `plugins/FloydBackpack/` 整个目录（包括旧 `backpack/` 数据）。降级回 1.2.x 前也必须备份数据库，因为 1.2.x 只读 JSON 文件。

### 备份建议

- SQLite：定期复制 `plugins/FloydBackpack/floyd_backpack.db`（建议先 `/bp save-all`）
- MySQL / PostgreSQL：使用 `mysqldump` / `pg_dump` 定期导出 `floyd_backpack` 与 `floyd_backpack_item` 两张表

## 国际化

插件内置三套语言文件：

| 语言 | 文件名 | 配置值 |
|------|--------|--------|
| 英文 | `language/en.yml` | `en` |
| 简体中文 | `language/zh_cn.yml` | `zh_cn` |
| 繁体中文 | `language/zh_tw.yml` | `zh_tw` |

切换语言（修改 `i18n.locale`）后执行 `/bp reload` 即可生效。背包界面的标题与消息会随语言设置动态更新；已打开的老界面会在下次操作时重建为新语言标题，且物品内容不丢失。

### 自定义语言文件

如需添加未内置的语言（如日语）：

1. 在 `plugins/FloydBackpack/language/` 目录下参照内置 `en.yml` / `zh_cn.yml` 的结构与键名，新建并翻译 YAML 文件（如 `language/ja.yml`），须保持相同的 YAML 结构与键名
2. 修改 `config.yml` 的 `i18n.locale: ja`
3. 执行 `/bp reload` 使新语言生效

> 语言文件必须与内置文件保持相同的 YAML 结构和键名，否则插件可能无法正确加载。默认回退文案为英文；中文文本只应写在各语言文件里。

## PlaceholderAPI

安装 PlaceholderAPI 后可使用以下变量：

| 变量 | 描述 |
|------|------|
| `%floydbackpack_used%` | 已使用格数 |
| `%floydbackpack_max%` | 当前总容量（格） |
| `%floydbackpack_free%` | 剩余空余格数 |
| `%floydbackpack_level%` | 当前背包等级 |

## 使用须知

1. **清空背包是不可逆操作**，开启二次确认的情况下务必确认后再执行
2. 玩家专属命令（open / clear / upgrade）不能用控制台执行；管理命令可由控制台执行
3. Floyd-Core 已作为 Maven 依赖内嵌在插件中，无需额外安装
4. 背包工具物品无法存入背包界面，这是为了防止误存导致无法打开背包
5. 切换语言后需执行 `/bp reload` 使新语言设置生效
6. 修改 `database.*` 配置后需**重启服务器**（数据库连接池不会热重载）
7. 使用 MySQL / PostgreSQL 时可在多服共用同一数据库，`@Version` 乐观锁可避免并发写入互相覆盖
8. 建议定期备份数据库（或 SQLite 文件）
