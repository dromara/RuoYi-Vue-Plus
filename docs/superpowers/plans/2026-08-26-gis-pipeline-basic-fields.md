# 管网与节点基础信息字段补充实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为管线节点补充归属信息、材质、井室类型（三通井）、是否满水、探测单位、探测日期字段，并在节点类型中增加三通井；为管网补充归属信息、施工方式（明挖/顶管/拖拉管）字段。前后端、SQL、字典和展示完整闭环。

**Architecture:** 在 `ruoyi-gis` 的实体/BO/VO 增量增加字段，枚举性质字段新增独立枚举类并同步字典；全量与增量 SQL 同步加列和字典；前端在 API 模型、表单 schema、详情弹窗和地图弹窗中接入新字段与字典渲染。

**Tech Stack:** JDK 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito、AssertJ、Vue 3、antdv-next、VXE Table、Vitest。

## Global Constraints

- GIS 代码位于 `ruoyi-modules/ruoyi-gis`，表名使用 `gis_` 前缀。
- 新增 Java 类、字段和公共方法补充中文 JavaDoc，并使用 `@author Liu Hao`。
- 枚举性质字段必须新建枚举类（命名以 `Enum` 结尾）并同步字典 SQL。
- 全量 `script/sql/gis.sql` 与增量 `script/sql/update/*.sql` 必须同步，增量脚本幂等可重复执行。
- 新增字段全部可空，不迁移存量数据。
- 节点 `PIPELINE_ENDPOINT` 不展示井类业务字段（沿用 `nonEndpointNodeFieldDependencies`）。
- 测试显式使用 JDK25，并设置 `-Dmaven.test.skip=false`；前端聚焦测试使用 `pnpm exec vitest run --dom <test-file>`。

## 文件清单与职责

- Modify: `GisPipelineNode`、`GisPipelineNodeBo`、`GisPipelineNodeVo`：新增归属信息/材质/井室类型/是否满水/探测单位/探测日期。
- Modify: `GisPipeline`、`GisPipelineBo`、`GisPipelineVo`：新增归属信息/施工方式。
- Modify: `GisPipelineNodeTypeEnum`：新增 `THREE_WAY_WELL` 三通井。
- Create: `GisPipelineOwnerTypeEnum`、`GisPipelineChamberTypeEnum`、`GisPipelineFullWaterEnum`、`GisPipelineConstructionMethodEnum`。
- Modify: `script/sql/gis.sql`：两表加列、字典类型与字典数据。
- Create: `script/sql/update/2026-08-26-gis-pipeline-basic-fields.sql`：幂等加列与字典。
- Create: `GisPipelineBasicFieldsPolicyTest`：字段/枚举/SQL 契约。
- Modify（前端）: `dict-enum.ts`、`_shared/options.ts`、`api/gis/pipeline-node/model.d.ts`、`api/gis/pipeline/model.d.ts`、`pipeline-node/data.tsx`、`pipeline-node-detail-modal.vue`、`pipeline/data.tsx`、`pipeline-detail-modal.vue`、`components/map/map_3d/popup/pipepoint.tsx`、`components/map/map_3d/popup/pipeline.tsx`。
- Create（前端）: pipeline-node 与 pipeline schema 契约测试。

### Task 1: 后端枚举与实体/BO/VO 字段

- [x] 新增 4 个枚举类并在 `GisPipelineNodeTypeEnum` 增加三通井。
- [x] `GisPipelineNode`/`Bo`/`Vo` 增加 6 个字段（枚举字段带字典转换注解）。
- [x] `GisPipeline`/`Bo`/`Vo` 增加 2 个字段（带字典转换注解）。

### Task 2: 全量与增量 SQL

- [x] `script/sql/gis.sql` 两表加列，字典类型与字典数据删除/初始化清单同步新增 4 个字典。
- [x] 新建增量脚本 `2026-08-26-gis-pipeline-basic-fields.sql`，按列存在性和 `dict_type + dict_value` 幂等执行。

### Task 3: 前端字典、API 模型与页面

- [x] `dict-enum.ts`、`options.ts` 新增 4 个字典。
- [x] 节点/管网 API 模型新增字段。
- [x] 节点与管网表单 schema、详情弹窗、地图弹窗补充字段与字典渲染。

### Task 4: 测试与验证

- [x] 后端新增 `GisPipelineBasicFieldsPolicyTest`，JDK 25 聚焦测试通过。
- [x] 前端新增/更新 schema 契约测试，修改路径 ESLint/typecheck 无新增诊断。
- [x] `git diff --check` 无输出。

### Task 5: 文档复盘

- [x] 更新 `GIS-DESIGN-CHANGES.md`（GIS-CHANGE-0171）与 `docs/superpowers/gis-phase1/README.md` 台账。
- [x] 按需更新 `GIS-INTEGRATION-PITFALLS.md` 与 gis SKILL.md 当前进度。
