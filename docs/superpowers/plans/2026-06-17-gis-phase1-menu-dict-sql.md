# GIS 一期菜单和字典 SQL Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 补齐 GIS 一期前端后台页面需要的后端动态菜单和系统字典初始化 SQL。

**Architecture:** 在既有 `script/sql/gis.sql` 末尾追加系统配置初始化段，不改 GIS 业务表和 Java 业务代码。菜单以 `GIS管理` 为一级目录，按前端 README 的组件路径和后端 Controller 权限码生成页面菜单与按钮权限；字典以 GIS Java 枚举 code/info 为准生成 `sys_dict_type` 和 `sys_dict_data`。

**Tech Stack:** MySQL 初始化 SQL、RuoYi-Vue-Plus `sys_menu`、`sys_dict_type`、`sys_dict_data`、Vben Admin 动态路由组件路径。

## Global Constraints

- 默认使用中文编写文档和说明。
- GIS 业务 SQL 继续维护在 `script/sql/gis.sql`。
- 菜单组件路径必须与 `nanda-gis-web/apps/web-antd/src/views/gisControl/README.md` 保持一致。
- 权限标识必须与 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller` 中 `@SaCheckPermission` 保持一致。
- 字典值必须与 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums` 中枚举 code 保持一致。
- 设计变更同步写入 `docs/superpowers/GIS-DESIGN-CHANGES.md`，一期状态同步写入 `docs/superpowers/gis-phase1/README.md`。

---

### Task 1: 补齐 SQL 初始化段

**Files:**
- Modify: `script/sql/gis.sql`

**Interfaces:**
- Consumes: `sys_menu`、`sys_dict_type`、`sys_dict_data` 已由基础脚本创建。
- Produces: GIS 一期动态菜单、按钮权限和系统字典初始化数据。

- [x] **Step 1: 追加菜单初始化 SQL**

生成 `GIS管理` 一级目录、GIS 首页、基础数据、关联数据、设备管理、日志审计分组，以及 12 个业务/日志页面菜单。

- [x] **Step 2: 追加按钮权限 SQL**

按 Controller 真实权限生成核心要素的 `query/add/edit/status/remove/import/export`，设备绑定的 `query/add/remove/import/export`，变更日志的 `query`。

- [x] **Step 3: 追加字典初始化 SQL**

生成 17 个 GIS 字典类型，覆盖通用状态、业务类型、设备类型、日志状态和变更操作类型。

### Task 2: 同步文档和复盘

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase1/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: GIS 文档治理约束。
- Produces: 本次菜单和字典 SQL 变更的可追溯记录。

- [x] **Step 1: 更新全局设计变更记录**

追加 GIS 一期后端动态菜单和系统字典 SQL 补齐记录。

- [x] **Step 2: 更新一期台账**

将待确认的菜单和权限项调整为已处理，并补充本次 SQL 验收记录。

- [x] **Step 3: 更新复盘和当前进度**

记录菜单/字典 SQL 与前后端路径、权限、枚举对齐的注意事项。

### Task 3: 静态核对

**Files:**
- Verify: `script/sql/gis.sql`
- Verify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller`
- Verify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums`
- Verify: `nanda-gis-web/apps/web-antd/src/views/gisControl/README.md`

**Interfaces:**
- Consumes: 已写入的 SQL。
- Produces: 验收结果。

- [x] **Step 1: 核对菜单组件路径**

Run: `rg "gisControl/.+/index" script/sql/gis.sql`
Expected: 覆盖前端 README 中 13 个组件路径。
Result: 通过，缺口为空。

- [x] **Step 2: 核对权限码**

Run: `rg "gis:[A-Za-z0-9:-]+" script/sql/gis.sql`
Expected: 覆盖 Controller 和前端页面实际使用的 GIS 权限码。
Result: 通过，缺口为空。

- [x] **Step 3: 核对字典类型和枚举值**

Run: `rg "gis_.*_type|gis_.*_status|gis_change_operation_type" script/sql/gis.sql`
Expected: 覆盖 GIS 一期 Java 枚举和前端本地选项。
Result: 通过，所有 GIS 一期枚举类型均已覆盖。

- [x] **Step 4: 核对 diff 和空白**

Run: `git diff --check`
Expected: 无空白错误。
Result: 通过，无输出。
