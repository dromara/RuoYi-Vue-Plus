# GIS控制动作与远程指令唯一性、选择器实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为 GIS 控制动作和远程指令补充唯一约束、设备名称展示及弹窗选择交互。

**Architecture:** 后端采用数据库唯一索引加 Service 查重双层约束，控制指令列表在现有查询结果上批量回填设备名称。前端沿用 GIS 原生表单和 `GisRelationSelector`，增加动作配置资源，并让控制对象选择器按目标类型动态切换资源。

**Tech Stack:** Java 25、Spring、MyBatis-Plus、MySQL、Vue 3、TypeScript、antdv-next、VXE、Vitest。

## Global Constraints

- GIS 表和字段使用中文注释，Java GIS 类保留 `@author Liu Hao`。
- 后端改动位于 `ruoyi-modules/ruoyi-gis`，前端改动位于相邻 `nanda-gis-web` 仓库。
- 保持 `deviceId`、`targetId` 原始接口字段兼容，同时提供展示名称。

### Task 1: 契约测试

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceProtocolConfigServiceTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisControlCommandServiceFboxTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`
- Modify: `nanda-gis-web/src/views/gisControl/control-command/__tests__/control-command-configurable-action.test.ts`

- [x] 增加动作编码和指令编号重复时的失败断言。
- [x] 增加唯一索引、设备名称、动作资源和目标选择器的源码契约断言。
- [x] 先运行聚焦测试确认新增断言失败。

### Task 2: 后端唯一性与设备名称

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceControlActionMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceControlActionServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisControlCommandVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisControlCommandServiceImpl.java`
- Modify: `script/sql/gis.sql`
- Create: `script/sql/update/2026-08-24-gis-control-command-unique.sql`

- [x] 实现动作编码查重和控制指令设备名称批量回填。
- [x] 在全量 SQL 和幂等增量 SQL 增加唯一索引。
- [x] 运行后端聚焦测试。

### Task 3: 前端选择器与列表展示

**Files:**
- Modify: `nanda-gis-web/src/views/gisControl/_shared/relation-resources.ts`
- Modify: `nanda-gis-web/src/views/gisControl/_shared/relation-selector.ts`
- Modify: `nanda-gis-web/src/views/gisControl/_shared/device-bind-target-selector.vue`
- Modify: `nanda-gis-web/src/views/gisControl/control-command/index.vue`
- Modify: `nanda-gis-web/src/api/gis/control-command/model.d.ts`

- [x] 增加动作配置关系资源并以动作编码回填。
- [x] 按控制对象类型切换企业、设备及其他 GIS 关系选择器。
- [x] 列表和详情展示设备名称，保留设备 ID。
- [x] 运行前端 Vitest、ESLint 和类型检查。

### Task 4: 交付验证与台账

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`

- [x] 运行双仓库 `git diff --check` 和聚焦测试。
- [x] 记录现象、根因、解决方案到 GIS 集成陷阱文档。
- [x] 更新全局设计变更和三期进度台账。
