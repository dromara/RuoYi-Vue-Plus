# GIS 通用要素运维记录重构实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (recommended) to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将管网专用运维记录一次性重构为支持九类 GIS 要素的通用运维记录，并同步迁移 SQL、前端 API 和地图弹窗模拟标签。

**Architecture:** 新增 `gis_operation_record` 通用表，以 `biz_type + biz_id` 关联 GIS 要素；旧管网表通过幂等 SQL 复制到新表并保留备份。后端通过现有 GIS 类型枚举和统一要素解析服务校验目标，前端把管网运维组件改为通用组件并同时挂载到管网、排水节点弹窗。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、MySQL 8、Vue 3、TypeScript、antdv-next、Vitest、pnpm。

## Global Constraints

- GIS 表名必须使用 `gis_` 前缀，表和字段注释使用中文。
- Java 类型、属性、方法必须有中文 JavaDoc，类注释包含 `@author Liu Hao`。
- 日期时间使用 `LocalDateTime`；JDK/Maven 测试使用 JDK 25。
- 通用 GIS SQL 写入 `script/sql/gis.sql`，升级 SQL 写入 `script/sql/update/`，不修改 `ry_vue.sql`。
- 前端遵循 Vue 3 + antdv-next + 既有约定。
- 不保留旧管网专用接口兼容层；旧表迁移后暂时保留。
- 每个任务遵循 TDD：先写失败测试，确认 RED，再写最小实现，确认 GREEN。
- 完成后更新全局设计变更、二期台账和 GIS 开发复盘记录。

## 文件变更地图

- 后端模型/接口：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/`、mapper、service、controller。
- 后端要素解析：复用或抽取 `GisMapBizTypeEnum` 对应的目标解析能力，调整附件解析器。
- 后端测试：现有运维记录策略/服务测试改造为通用命名，新增迁移 SQL 策略断言。
- SQL：`script/sql/gis.sql`、`script/sql/update/2026-08-19-gis-generic-operation-record.sql`。
- 前端 API：`nanda-gis-web/src/api/gis/operation-record/`。
- 前端组件：`nanda-gis-web/src/views/gisControl/map-popup-simulator/` 运维记录组件、详情抽屉、配置和测试。
- 文档：设计规格、实施计划、GIS 全局变更、二期台账和复盘记录。

### Task 1: 建立通用后端模型和迁移 SQL

**Interfaces:**

- `GET /gis/operation-record/list?bizType={type}&bizId={id}`
- `POST /gis/operation-record`
- `DELETE /gis/operation-record/{recordIds}`
- Service 提供 `queryList(GisOperationRecordBo)`、`insertByBo(GisOperationRecordBo)`、`deleteWithValidByIds(Collection<Long>, Boolean)`

- [ ] 写失败策略测试：断言类名、`gis_operation_record`、`bizType/bizId`、通用路径和三项权限。
- [ ] 运行后端策略测试确认 RED。
- [ ] 写失败服务测试：九类要素目标校验、默认时间、空内容拒绝、列表时间范围、删除逻辑。
- [ ] 实现通用 Entity/BO/VO、Mapper、Service、Controller，复用现有 OSS 反写流程并替换管网存在性校验为通用目标解析。
- [ ] 在 `gis.sql` 中以通用表替换旧初始化表，更新菜单文案和权限码。
- [ ] 新增幂等升级 SQL：建表、从旧表复制并保持 record_id、统计迁移差异、更新菜单权限并保留旧表。
- [ ] 运行后端聚焦测试和 `git diff --check`。

### Task 2: 收口附件解析和删除旧后端引用

- [ ] 写失败静态策略测试，禁止生产代码引用旧类名、旧表名、旧权限码和旧接口路径。
- [ ] 运行目标测试确认 RED。
- [ ] 将附件解析器的运维记录分支切换为 `IGisOperationRecordService` 和 `GisOperationRecordVo`。
- [ ] 确认现场图片 OSS ext 反写和附件落表逻辑保持 `record_id` 关联。
- [ ] 运行附件和运维服务聚焦测试。

### Task 3: 重构前端通用 API、类型和运维组件

- [ ] 写失败 API 与组件契约测试，断言通用路径和 `bizType/bizId`，禁止 `pipelineId/pipelineCode`。
- [ ] 运行 Vitest 目标测试确认 RED。
- [ ] 实现通用 API 类型和路径；保持 OSS 上传先不传 `refId`。
- [ ] 将列表、Modal、加载、筛选、新增、删除和现场图片展示改为通用字段。
- [ ] 运行前端 API/组件聚焦测试、目录 ESLint 和目标路径类型检查。

### Task 4: 调整管网/节点弹窗配置和标签

- [ ] 写失败配置测试：节点包含“运维记录”“附件资料”，不含“历史数据”“现场图片”；管网继续包含两个目标标签；节点附件类型与管网一致。
- [ ] 运行测试确认 RED。
- [ ] 更新节点 tabs、附件配置和抽屉分派，让 `PIPELINE`、`PIPELINE_NODE` 都渲染通用运维组件。
- [ ] 保证附件资料页签传入当前要素 `bizType/bizId`，不再固定现场图片。
- [ ] 运行地图模拟聚焦测试和 ESLint。

### Task 5: 文档、复盘与全量验证

- [ ] 执行后端 JDK 25 聚焦测试与必要的 `ruoyi-gis` 模块编译。
- [ ] 执行前端相关 Vitest、ESLint、目标类型检查。
- [ ] 执行前后端 `git diff --check`，检查旧命名残留。
- [ ] 记录本轮现象、根因、解决方案、相关文件四段式复盘。
- [ ] 更新全局设计变更和二期阶段台账验收记录。
- [ ] 汇总测试结果，确认无未处理阻塞。

