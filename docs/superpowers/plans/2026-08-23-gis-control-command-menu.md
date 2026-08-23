# GIS远程控制指令菜单移动实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将远程控制指令菜单移动到设备管理目录，同时保持页面、权限和角色授权兼容。

**Architecture:** 全量 SQL 直接定义最终菜单树，日期增量 SQL 使用固定菜单 ID 幂等更新存量数据。Java SQL 契约测试读取两份脚本，防止新旧环境产生不同菜单归属。

**Tech Stack:** MySQL SQL、JUnit 5、AssertJ、Maven、JDK 25

## Global Constraints

- 不修改菜单 ID、路由、权限码和按钮父级。
- GIS SQL 写入 `script/sql/gis.sql` 与独立日期增量脚本。
- Maven 验证使用 JDK 25。

---

### Task 1: 锁定菜单归属契约

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`

- [x] **Step 1: 新增失败测试，断言全量菜单父级和增量脚本内容**
- [x] **Step 2: 使用 JDK 25 运行 `GisPhase3SqlPolicyTest`，确认因增量脚本不存在而失败**

### Task 2: 实现全量与增量 SQL

**Files:**
- Modify: `script/sql/gis.sql`
- Create: `script/sql/update/2026-08-23-gis-control-command-menu.sql`

- [x] **Step 1: 将远程控制指令移动到设备管理并设置排序号 9**
- [x] **Step 2: 将 MQTT Topic 路由顺延到排序号 10**
- [x] **Step 3: 新增按固定菜单 ID 更新父级和排序的幂等增量 SQL**

### Task 3: 同步治理文档并验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

- [x] **Step 1: 记录设计变更、阶段台账和复盘**
- [x] **Step 2: 重新运行 `GisPhase3SqlPolicyTest` 并确认通过**
- [x] **Step 3: 运行 `git diff --check` 和目标文件差异检查**
