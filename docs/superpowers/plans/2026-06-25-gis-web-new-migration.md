# GIS Web New Migration Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** 将旧前端已完成的 GIS 后台业务管理能力迁移到新前端 `nand-gis-web-new`，不迁移 GIS 首页/一张图地图展示代码。

**Architecture:** GIS API、类型和业务共享组件继续迁移到新前端，但页面编码方式必须对齐 `src/views/system`。列表页直接使用 `VxeGrid + withDefaultVxeGridOptions + useTableQuery`，查询表单拆为 `*-search.vue`，新增/编辑弹窗使用真实 `antdv-next` Form，不保留旧 `useVbenForm/useVbenVxeGrid` 兼容层。

**Tech Stack:** Vue 3、TypeScript、Vite、antdv-next、VxeGrid、alova、Vitest、pnpm。

## Global Constraints

- 默认使用中文沟通和文档。
- 只迁移后台 GIS 业务管理页面和 API，不迁移 `views/gisControl/home`。
- 不迁移旧前端 `components/map`、Cesium 静态资源和地图展示代码。
- 保留新前端现有 `vite.config.ts` 本地代理修改。
- GIS 相关设计变更需要同步记录到 `docs/superpowers/GIS-DESIGN-CHANGES.md`。

---

### Task 1: 迁移文件骨架和路径别名

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/api/gis/**`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/views/gisControl/**`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/api/system/business-code-rule/**`

**Interfaces:**
- Consumes: 旧前端 `apps/web-antd/src/api/gis`、`apps/web-antd/src/views/gisControl`
- Produces: 新前端 `@/api/gis/*`、`@/views/gisControl/*`

- [x] 复制旧 GIS API 到新前端 `src/api/gis`。
- [x] 复制旧 GIS 页面到新前端 `src/views/gisControl`，排除 `home`。
- [x] 复制业务编码预览 API 到新前端 `src/api/system/business-code-rule`。
- [x] 机械替换 `#/` 为 `@/`，替换 `@vben/common-ui`、`@vben/access`、`@vben/constants`、`@vben/utils` 为新前端对应导入。
- [x] 运行 `rg "views/gisControl/home|components/map|@vben/|#/" src/api/gis src/views/gisControl` 确认迁移范围和别名。

### Task 2: 新增 GIS 兼容表单和表格适配

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/adapter/form.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/adapter/vxe-table.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/utils/popup.ts`

**Interfaces:**
- Produces: `useVbenForm`、`FormSchemaGetter`、`VbenFormProps`、`useVbenVxeGrid`、`vxeCheckboxChecked`

- [x] 先新增适配层单元测试，覆盖 schema 表单取值、必填校验、动态隐藏、`updateSchema`、表格查询参数合并。
- [x] 实现 `useVbenForm` 的 GIS 最小能力：`setValues`、`getValues`、`validate`、`resetForm`、`setFieldValue`、`updateSchema`、`setState`。
- [x] 实现 `useVbenVxeGrid` 的 GIS 最小能力：渲染搜索表单、VxeGrid、toolbar/action slots，提供 `tableApi.query()`、`tableApi.grid`、`tableApi.formApi`。
- [x] 在 `utils/popup.ts` 增加 `defaultFormValueGetter(formApi)`。

### Task 3: 补齐新前端依赖枚举和导入导出能力

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/constants/dict-enum.ts`
- Verify: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/api/helper.ts`
- Verify: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/utils/file/export.tsx`

**Interfaces:**
- Produces: GIS 字典类型常量和 `commonExport`/`useBlobExport` 兼容调用

- [x] 将旧前端 GIS 字典类型补入 `DictEnum`。
- [x] 确认 `gisExport` 复用新前端 `commonExport`。
- [x] 运行 GIS options 单测。

### Task 4: 类型检查和回归验证

**Files:**
- Verify: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/api/gis/**`
- Verify: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/views/gisControl/**`

**Interfaces:**
- Consumes: Tasks 1-3 outputs

- [x] 运行 GIS 相关 Vitest。
- [x] 运行 `pnpm run typecheck` 或过滤 GIS 路径的 `vue-tsc`。
- [x] 运行 `git diff --check`。
- [x] 记录验证结果和已知限制。

### Task 5: 文档和复盘收口

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase*/README.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: 验证输出和最终 diff

- [x] 记录本次迁移的设计变更、验证结果和限制。
- [x] 按“现象 → 根因 → 解决方案 → 相关文件”追加复盘。
- [x] 更新 GIS skill 当前进度和已知问题。

### Task 6: 按 system 原生模式重转 GIS 页面

**Files:**
- Delete: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/adapter/**`
- Create/Modify: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/views/gisControl/**/*-search.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/views/gisControl/**/index.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/views/gisControl/**/*-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nand-gis-web-new/src/views/gisControl/**/data.tsx`

**Interfaces:**
- Consumes: 新前端 `src/views/system/config`、`src/views/system/user`、`src/views/system/post` 的页面模式。
- Produces: 不依赖 `@/adapter/*` 的 GIS 后台页面。

- [x] 新增静态迁移测试，断言 GIS 页面不再导入 `@/adapter/form` 或 `@/adapter/vxe-table`，并存在 `*-search.vue` 查询表单。
- [x] 先将企业页转换为 `EnterpriseSearchForm + VxeGrid + EnterpriseModal` 原生模式，并运行迁移测试确认红绿。
- [x] 批量转换 8 类一期核心业务页和设备绑定页：查询表单独立、列表页原生 VXE、弹窗真实 Form，保留详情弹窗和导入弹窗。
- [x] 转换三类日志页：独立查询表单、日志列表原生 VXE、日期范围按 `params.beginTime/endTime` 构造。
- [x] 转换标注点和拓扑边后台页，保留子资源面板和详情页签，不迁移 `home` 地图页。
- [x] 删除 `src/adapter` 兼容层及相关测试；`utils/popup.ts` 的 `defaultFormValueGetter` 保留为通用表单差异检查 helper，供原生 `GisNativeForm` 复用。
- [x] 运行 GIS 单测、GIS 路径过滤 typecheck、旧 adapter 静态搜索、地图范围静态搜索和 `git diff --check`。
