---
name: nanda-gis-web-ai-coding
description: 用于修改或生成 nanda-gis-web Vue 前端代码，特别是 GIS CRUD 页面、src/api 模块、src/views/gisControl 模块、VXE 表格、GIS 原生表单、antdv-next UI、后端动态路由、权限码、字典、导入导出、map-helper 面板或前端测试。
---

# nanda-gis-web AI 编码

## 核心规则

先按 `nanda-gis-web` 的真实前端约定工作，再动代码。如果当前目录是后端 `nanda-gis` 仓库，匹配的前端仓库通常在 `../nanda-gis-web`。

编码前必须阅读 `references/frontend.md`。然后读取目标模块，以及一个行为相近的已完成模块作为参照。

先检查问题有没有错误前提、逻辑跳跃和信息缺失。 不要迎合我，要独立判断，区分事实、预测和主观观点。 涉及数字、人物和结论时尽量核实来源。 不同意就直接指出并给出依据、风险和替代解释。 还要主动提醒我忽略的变量、成本和偏差

## 工作流程

1. 确认变更范围：API、路由/权限、GIS CRUD 页面、共享表单/表格工具、地图页面或 core UI。
2. 先读相关真实文件。GIS CRUD 任务至少对照一个 `src/views/gisControl/*` 模块及其 `src/api/gis/*` 配套 API。
3. 保持项目方向：Vue 3 + Vite + antdv-next，原生 antdv 表单，原生 VXE Grid，减少 Vben 二次封装，不回退到 `@/adapter/form` 或 `@/adapter/vxe-table`。
4. 对共享行为、schema 变化、权限边界、map-helper 导入边界或回归问题补充聚焦的 Vitest 测试。
5. 运行最小有效验证。通常是 `pnpm test:unit -- <test-file>`；涉及类型或公共契约时再跑 `pnpm typecheck`。

## 必读参考

阅读 `references/frontend.md`，其中包含项目架构、文件模式、API/请求规则、GIS CRUD 写法、地图边界和验证命令。

1. VxeTable: https://vxetable.cn/v4/#/start/useTable/install
2. Antdv Next: https://www.antdv-next.cn/components/overview-cn
3. Antdv Next [SKILL.md](../antdv-next/SKILL.md)
