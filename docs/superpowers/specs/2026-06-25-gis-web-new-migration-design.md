# GIS 新前端业务迁移设计

## 背景

旧前端 `nanda-gis-web` 已完成 GIS 后台业务页面，目标迁移到新前端 `nand-gis-web-new`。本次只迁移后台 GIS 业务管理页面和 API，不迁移 GIS 首页/一张图地图展示代码。

## 范围

- 迁移 `api/gis` 下既有 GIS 后台业务 API、类型和导入导出封装。
- 迁移 `views/gisControl` 下除 `home` 外的后台业务页面、详情弹窗、导入弹窗、关联选择器、地图辅助只读面板、标注点子资源面板和单元测试。
- 补齐新前端缺失但 GIS 业务依赖的系统业务编码预览 API。
- 补齐 GIS 字典枚举。
- 在新前端新增 GIS 专用兼容适配层，承接旧页面使用的 schema 表单和 VxeGrid 调用方式。

## 非范围

- 不迁移 `views/gisControl/home`。
- 不迁移旧前端 `components/map`、Cesium 静态资源、地图底座、图层、检索定位和高亮展示代码。
- 不修改后端接口契约。
- 不修改新前端当前本地代理地址配置。

## 方案

采用“业务代码迁移 + GIS 兼容适配”的方案。API、类型、共享业务组件和页面主体从旧前端迁移到新前端，并把旧项目的 `#/*`、`@vben/*` 导入改为新项目的 `@/*` 导入。新前端没有旧项目的 `useVbenForm` 和 `useVbenVxeGrid`，因此在 `src/adapter` 下新增轻量兼容层，只覆盖 GIS 页面实际使用的能力：schema 渲染、表单取值/赋值/校验/重置、表格查询、复选框状态和导出查询参数读取。

## 验收口径

- `src/views/gisControl/home` 和地图组件不出现在新前端迁移 diff 中。
- GIS API 和后台页面能通过 TypeScript 检查。
- GIS 相关单元测试可运行，若存在新框架既有基线问题，需要明确记录。
- 新前端本地 `vite.config.ts` 代理改动保持不变。

