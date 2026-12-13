# Changelog

## 1.3.0 (2026-12-13)

### Features
- 背包数据改为数据库存储：SQLite（单体服务器）/ MySQL / PostgreSQL（跨服共库）
- 基于 Floyd-Core ORM 持久化：`floyd_backpack` 元数据表 + `floyd_backpack_item` 物品表，首次启动自动建表
- 跨服一致性：元数据行使用 `@Version` 乐观锁，两服同时写同一玩家时后写入者放弃覆盖并记 warn
- 退出/关服保存前等待在途异步自动保存，避免延迟 autosave 覆盖新服数据
- 历史数据迁移：首次启动自动导入旧 `backpack/*.json`，成功后归档到 `backpack-legacy-<时间戳>/`；新增 `/bp migrate [--dry-run] [--force]`
- 新增数据库配置节（`database.*`）与 `floydbackpack.migrate` 权限
- 进服提示改为仅展示仓库相关引导，并接入 i18n

### Bug Fixes
- 修复打开背包放入物品后 `/bp save-all`、自动保存、退出时漏存：保存前先从当前打开视图同步到存储数组，不再依赖点击事件的视图状态

### Refactors
- 移除文件存储相关代码（JSON 读写、文件损坏备份、`initDataDirs`），`BackpackPluginAccessor` 旧路径方法改名为 `getLegacyBackpackDataPath()` 仅供迁移使用
- 等级→容量映射抽为 `BackpackLevelConfig`，供管理器与迁移共用；最大等级与容量上限改由 `upgrade.levels` 列表控制，移除 `upgrade.max-level` / `upgrade.max-slots` 配置项
- JDBC 驱动改为 `plugin.yml` `libraries` 运行时加载，不打进插件 jar
- 数据库改由 Floyd-Core `@EnableDatabase` 自动装配（`DatabaseManager` 与 ORM Bean 均由框架创建），删除插件内 `DatabaseConfig` 与 `DatabaseSettings`；`database.migrate-legacy-files` 迁到插件 `MigrationSettings`
- i18n 默认值统一改为英文，补齐缺失语言键，修正 en 占位符错译

### Chores
- 依赖 Floyd-Core 1.0.7（新增 ORM `@Version` 乐观锁与可配置 `DatabaseManager`）
- 引入 JUnit 5，新增 `LegacyBackpackJsonTest`、`BackpackRepositoryTest`
- 升级金币花费默认值整体缩小 10 倍
- 项目指令文件迁移为 `AGENTS.md` + `.agents/`（rules 与 skills），兼容主流 agent
- 版本号升级为 1.3.0

## 1.1.0 (2026-07-19)

### Features
- 实现背包升级系统（等级配置、消耗计算、预览界面）(fbabbeb, cb31d8b)
- 背包升级改为 Shift+左键触发并显示消耗界面 (a217aa8)
- 添加升级确认界面，右键绿色占位符打开确认操作 (cd166ec)
- 将占位符名称迁移至 i18n 系统并支持运行时刷新 (badbe36)
- 引入 Geyser API 按玩家平台自适应升级点击方式 (516a54e)
- 添加定时自动保存机制解决崩溃丢数据问题 (d0a0a49, 446a1e5)
- 添加 saveall 子命令立即触发全量保存（默认 OP 权限）(970113a)
- 为 set-level 命令添加 Tab 补全支持 (ac0a96b)

### Bug Fixes
- 处理 PR #13 代码评审意见 (79fe04b)

### Refactors
- 优化导入和代码评审内容 (a3fd6da)

### Chores
- 更新 floyd-core 依赖版本至 1.0.6 (74cb850, b15dde9)
- 添加 Claude Code skill 和规则配置 (b947022)
- 完善 gitignore 配置 (6451da4, d050e07)

## 1.0.4 (2026-05-23)

### Features
- 兼容 Minecraft 1.20.6 版本 (b2186b7)
- 添加版本查询命令并优化帮助信息 (c52a21d)
- 移除背包工具物品描述中的斜体格式 (ad0bd00)

### Refactors
- 优化路径构建和插件元数据访问 (fc78768)

### Documentation
- 更新 Minecraft 版本兼容性信息 (870c310)
- 添加插件使用指南英文文档 (279ef7c)

### Chores
- 更新 floyd-core 依赖版本并添加中文繁体翻译 (52babd6)
- 更新版本号为 1.0.4-SNAPSHOT (0f8e935)
