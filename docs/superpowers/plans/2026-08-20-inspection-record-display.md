# 检测信息界面优化 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让管网和节点详情中的检测信息始终显示查看项及附件入口，并按提交数据中的 `inspectionId` 选择新增或更新。

**Architecture:** 保持现有 `InspectionRecordPanel` 负责查询、展示和 API 分流，`InspectionRecordModal` 继续负责表单编辑与提交数据规范化。通过空记录时生成同样的描述项、条件挂载附件面板来保持 UI 稳定并避免无效附件关联；契约测试以源码约束关键行为。

**Tech Stack:** Vue 3、TypeScript、antdv-next、Vitest、pnpm。

## Global Constraints

- 使用 Vue 3 + antdv-next 原生组件，不引入已移除的 Vben 表单/表格 adapter。
- 空值展示为 `-`；检测附件按钮始终展示，但没有 `inspectionId` 时不挂载附件面板。
- 提交分流依据 `GisInspectionRecordForm.inspectionId`，有值更新、无值新增。

---

### Task 1: 更新检测信息面板展示与提交分流

**Files:**
- Modify: `../nanda-gis-web/src/views/gisControl/_shared/inspection-record-panel.vue`

**Interfaces:**
- Consumes: `record`, `props.bizType`, `GisInspectionRecordForm.inspectionId`。
- Produces: 始终可见的 `Descriptions`、附件按钮，以及按提交数据 ID 调用 `inspectionRecordAdd`/`inspectionRecordUpdate` 的行为。

- [ ] **Step 1: 调整描述项生成逻辑**

将 `descriptionItems` 从“无记录返回空数组”改为基于 `record.value ?? {}` 生成字段列表；每个字段使用 `-` 作为空值占位，并保留管网/节点字段差异。

- [ ] **Step 2: 固定操作区和附件入口**

移除 `Empty` 分支和 `v-else` 包裹，使描述区域、三个附件按钮始终渲染；按钮文案固定为“编辑”。`AttachmentPanel` 继续以 `v-if="record?.inspectionId"` 条件挂载，附件按钮点击仍设置 `attachmentType`。

- [ ] **Step 3: 按提交数据中的 ID 分流**

将 `handleSubmit` 的判断改为 `if (data.inspectionId) { await inspectionRecordUpdate(data); } else { await inspectionRecordAdd(data); }`，成功后调用既有 `load()`。

### Task 2: 补充检测信息契约测试并验证

**Files:**
- Modify: `../nanda-gis-web/src/views/gisControl/_shared/__tests__/inspection-record.test.ts`

**Interfaces:**
- Consumes: 面板源码中的固定展示和提交分流契约。
- Produces: 防止空记录回退为 Empty、按钮文案回退为新增，以及分流条件回退到面板状态的测试。

- [ ] **Step 1: 添加源码契约断言**

断言面板包含描述项、三个附件按钮、固定“编辑”文案、`v-if="record?.inspectionId"` 附件面板条件，并包含以 `data.inspectionId` 为条件的新增/更新调用。

- [ ] **Step 2: 运行聚焦测试**

Run: `pnpm test:unit -- src/views/gisControl/_shared/__tests__/inspection-record.test.ts`

Expected: 所有检测信息契约测试通过。

- [ ] **Step 3: 运行类型检查**

Run: `pnpm typecheck`

Expected: TypeScript 检查通过且无新增错误。

- [ ] **Step 4: 检查变更差异**

Run: `git -C ../nanda-gis-web diff --check && git -C ../nanda-gis-web diff -- src/views/gisControl/_shared/inspection-record-panel.vue src/views/gisControl/_shared/__tests__/inspection-record.test.ts`

Expected: 无空白错误，差异仅覆盖本需求文件。
