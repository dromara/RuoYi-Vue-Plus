# GIS 附件 URL 与缩略图 OSS ID 调整实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 GIS 附件 URL 持久化改为 OSS ID 驱动，并收敛前端附件列表列展示。

**Architecture:** 后端附件实体只保存 OSS ID 和缩略图 OSS ID；VO 使用翻译组件派生 URL。前端列表不消费附件响应 URL，下载走附件鉴权接口，预览类 URL 通过系统 OSS API 查询。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、RuoYi translation、Vue 3、TypeScript、antdv-next、Vitest。

## Global Constraints

- GIS 后端变更只在 `ruoyi-modules/ruoyi-gis` 和 `script/sql` 内完成。
- GIS 前端变更只在 `../nanda-gis-web/src/api/gis/attachment` 与 `../nanda-gis-web/src/views/gisControl/_shared` 内完成。
- 不修改 GIS 地图页 `src/views/gisControl/home` 或 `src/components/map`。
- 不恢复旧 adapter，不引入新依赖。

---

### Task 1: 后端附件模型与服务

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisAttachment.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisAttachmentBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisAttachmentVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisAttachmentServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisAttachmentServiceImplTest.java`

**Interfaces:**
- Produces: `GisAttachment.thumbnailOssId: Long`、`GisAttachmentVo.thumbnailOssId: Long`、翻译派生 `fileUrl`/`thumbnailUrl`。

- [x] **Step 1: 写失败测试**
  - 更新 `uploadPersistsGeneralAttachmentMetadata`，断言上传结果不再返回持久化 URL，新增缩略图 OSS ID 为空。
  - 新增 VO 反射测试，断言 `fileUrl`、`thumbnailUrl` 带 `@Translation(OSS_ID_TO_URL)`。

- [x] **Step 2: 运行测试确认失败**
  - Run: `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests=false -Dmaven.test.skip=false -Dtest=GisAttachmentServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - Expected: FAIL，原因是字段或注解尚未调整。

- [x] **Step 3: 实现后端最小变更**
  - 实体删除 URL 字段，新增 `thumbnailOssId`。
  - VO/BO 删除 MIME 响应字段，VO URL 字段改为翻译派生。
  - 服务上传不写 `fileUrl`/`thumbnailUrl`，不再填充 `downloadUrl`。

- [x] **Step 4: 后端测试转绿**
  - Run: `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests=false -Dmaven.test.skip=false -Dtest=GisAttachmentServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - Expected: PASS。

### Task 2: SQL 契约

**Files:**
- Modify: `script/sql/gis.sql`
- Create: `script/sql/update/2026-07-14-gis-attachment-url-ossid.sql`

**Interfaces:**
- Produces: `gis_attachment.thumbnail_oss_id`，不再保留 `file_url`、`thumbnail_url`。

- [x] **Step 1: 更新初始化 SQL**
  - 删除 `file_url`、`thumbnail_url`，新增 `thumbnail_oss_id bigint null comment '缩略图OSS对象ID'`。

- [x] **Step 2: 新增升级 SQL**
  - 对存量库添加 `thumbnail_oss_id`，删除旧 URL 列，并增加缩略图索引。

- [x] **Step 3: 静态检查**
  - Run: `rg -n "file_url|thumbnail_url" script/sql/gis.sql script/sql/update/2026-07-14-gis-attachment-url-ossid.sql`
  - Expected: 无旧附件 URL 列残留。

### Task 3: 前端附件 API 与列表

**Files:**
- Modify: `../nanda-gis-web/src/api/gis/attachment/model.d.ts`
- Modify: `../nanda-gis-web/src/api/gis/attachment/index.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/_shared/attachment-panel.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/_shared/__tests__/attachment-api.test.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/_shared/__tests__/attachment-panel.test.ts`

**Interfaces:**
- Produces: `attachmentResolveUrl(ossId)`，`GisAttachmentVO.thumbnailOssId`，固定右侧操作列。

- [x] **Step 1: 写失败测试**
  - API 测试断言模型没有 `fileUrl`、`thumbnailUrl`、`contentType`、`downloadUrl`，存在 `thumbnailOssId` 和 `attachmentResolveUrl`。
  - 面板测试断言没有 MIME 类型列，操作列包含 `fixed: 'right'`。

- [x] **Step 2: 运行测试确认失败**
  - Run: `pnpm exec vitest run --dom src/views/gisControl/_shared/__tests__/attachment-api.test.ts src/views/gisControl/_shared/__tests__/attachment-panel.test.ts`
  - Expected: FAIL。

- [x] **Step 3: 实现前端最小变更**
  - 更新模型字段。
  - 附件 API 复用 `ossInfo` 增加按 OSS ID 解析 URL 的 helper。
  - 删除 MIME 列，固定操作列。

- [x] **Step 4: 前端测试转绿**
  - Run: 同 Step 2。
  - Expected: PASS。

### Task 4: 收口验证与复盘

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Produces: 本轮设计变更、复盘和技能记忆更新。

- [x] **Step 1: 运行聚焦验证**
  - 后端目标测试、前端附件测试、`git diff --check`。

- [x] **Step 2: 静态扫描**
  - 扫描附件前后端旧 URL 字段、MIME 列和旧缩略图 URL。

- [x] **Step 3: 更新复盘文档**
  - 追加现象、根因、解决方案、相关文件。
