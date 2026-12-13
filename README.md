# Floyd-Backpack

![Java Version](https://img.shields.io/badge/Java-21-blue)
![Minecraft Version](https://img.shields.io/badge/Minecraft-1.21.11-green)
![Build Status](https://img.shields.io/badge/build-passing-brightgreen)

**Floyd-Backpack** 是一个基于 PaperMC 的背包插件，为每位玩家提供独立的、可分页并可升级容量的个人仓库（默认 10 级，15 → 516 格，每页 45 格 + 9 格导航栏）。数据存数据库（SQLite 单体 / MySQL、PostgreSQL 跨服），支持乐观锁跨服一致、自动保存、旧 JSON 数据迁移、清空二次确认、Vault 经济升级、PlaceholderAPI 多语言（英 / 简中 / 繁中）。

> 详细的插件使用、命令、权限和配置说明请参阅 [插件使用指南](docs/plugin-guide.md)。

## 特性

- **多页背包** - 全局槽位数组（最大 516 格）按页渲染，每页 45 个存储格 + 9 格导航栏
- **容量升级** - 等级→容量由 `upgrade.levels` 控制，升级费用由 `upgrade.costs` 配置并通过 Vault 经济扣费
- **数据持久化** - 数据存数据库（SQLite 单体 / MySQL、PostgreSQL 跨服），`@Version` 乐观锁跨服一致；退出落库、定时保存、关服批量保存，支持旧 JSON 数据自动迁移
- **清空功能** - 支持一键清空背包（带二次确认防误操作）
- **国际化** - 内置英文 / 简体中文 / 繁体中文，可动态切换与扩展
- **PlaceholderAPI** - 暴露已用/总/剩余格数与当前等级变量
- **高性能** - 基于 Spring DI + Floyd-Core 框架，支持并发安全访问
- **自定义界面** - 标题随语言设置动态变化

## 依赖

- **Java**: 21 或更高版本
- **Minecraft**: 1.21.11+（Paper / Purpur）
- **服务端**: PaperMC 或兼容的服务端
- **可选**: Vault（经济升级）、PlaceholderAPI（占位符）、Geyser（基岩版兼容）

## 安装

### 手动安装

1. 从 [Releases](https://github.com/codeNoob2281/Floyd-Backpack/releases) 下载最新版本
2. 将 jar 文件放入服务端的 `plugins` 目录
3. 重启服务器

### 源码构建

```bash
# 克隆项目
git clone https://github.com/codeNoob2281/Floyd-Backpack.git

# 进入项目目录
cd Floyd-Backpack

# 使用 Maven 构建（需要 JDK 21）
mvn clean package
```

构建完成后，jar 文件位于 `target/` 目录。

## 项目结构

```
Floyd-Backpack/
├── src/main/
│   ├── java/com/floyd/backpack/
│   │   ├── command/           # 命令处理器
│   │   ├── constant/          # 常量和权限定义
│   │   ├── entity/            # 实体类（背包）
│   │   ├── enums/             # 枚举
│   │   ├── event/             # 事件监听
│   │   ├── injection/         # 依赖注入配置
│   │   ├── message/           # 国际化消息
│   │   ├── service/           # 业务逻辑层
│   │   ├── repository/        # 数据库实体与仓储（背包数据持久化）
│   │   ├── database/          # 建表与自定义 SQL 字段类型
│   │   ├── migration/         # 历史 JSON 数据迁移
│   │   ├── setting/           # 配置属性
│   │   └── tools/             # 工具物品
│   └── resources/
│       ├── config.yml         # 配置文件
│       ├── plugin.yml         # 插件描述
│       └── language/          # 语言文件
├── docs/
│   ├── plugin-guide.md        # 插件使用指南（中文）
│   └── plugin-guide-en.md     # 插件使用指南（英文）
└── pom.xml
```

## 技术栈

- **语言**: Java 21
- **构建工具**: Maven
- **核心框架**: Floyd-Core（Maven 依赖，内嵌于插件中，提供 Spring DI、命令、i18n、配置、数据库与 ORM）
- **数据库**: SQLite（单体）/ MySQL / PostgreSQL（跨服），JDBC 驱动经 `plugin.yml` `libraries` 运行时加载
- **API**: PaperMC API 1.21.11
- **工具库**: Lombok, Adventure API

## 贡献

1. Fork 本仓库
2. 创建特性分支 (`git checkout -b feature/amazing-feature`)
3. 提交改动 (`git commit -m 'Add amazing feature'`)
4. 推送到分支 (`git push origin feature/amazing-feature`)
5. 提交 Pull Request

## 许可证

本项目采用 GPL 3.0 开源许可证。查看 [LICENSE](LICENSE) 文件了解详情。

## 作者

- **floyd** - [codeNoob2281](https://github.com/codeNoob2281)

## 更新日志

> 完整更新日志见 [CHANGELOG.md](CHANGELOG.md)。

### v1.3.0
- 背包数据改为数据库存储：SQLite（单体）/ MySQL / PostgreSQL（跨服），`@Version` 乐观锁
- 基于 Floyd-Core ORM 自动建表（`floyd_backpack` + `floyd_backpack_item`）
- 历史 JSON 数据自动迁移（启动导入 + `/bp migrate [--dry-run] [--force]`）
- 定时自动保存；退出/关服前等待在途保存，避免覆盖新数据
- 修复打开背包放入物品后 `/bp save-all`、自动保存、退出时漏存
- 等级与容量上限改由 `upgrade.levels` 统一控制，移除 `upgrade.max-level` / `upgrade.max-slots`
- 国际化扩展为英 / 简中 / 繁中，i18n 默认值英文化
- 升级金币花费默认值整体缩小 10 倍

### v1.0.3
- 新增国际化支持（英文/简体中文）
- 日志打印内容优化
- 子命令处理重构
- 修复物品拖拽时的工具物品拦截逻辑

### v1.0.2
- 新增背包工具物品，支持右键快捷打开背包
- 新增配置文件热重载命令
- 优化并发数据访问安全

### v1.0.0

- 初始版本发布
- 实现背包系统
- 实现背包数据持久化
- 添加背包清空功能（带二次确认）
- 集成 Adventure API 消息系统
- 基于 Floyd-Core 框架优化性能
