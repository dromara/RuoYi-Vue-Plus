# 管网节点类型中文展示设计

## 背景

管网模拟弹窗详情的“管网节点”列表包含“节点类型”列。当前该列读取
`summary.nodeType` 并按字典格式化，实际需求是直接展示接口摘要中的
`summary.pipelineNodeName` 中文内容。

## 变更范围

- 保留管网节点列表现有列结构和 `formatPipelineNodeType` 格式化入口。
- 将格式化函数的数据来源改为 `record.summary?.pipelineNodeName`。
- 当字段为 `null`、`undefined` 或空字符串时继续展示 `-`。
- 更新聚焦单元测试，断言读取 `pipelineNodeName`，且不再使用
  `nodeType` 作为回退字段。

## 非目标

- 不修改后端接口或摘要字段契约。
- 不修改其他模拟弹窗、管网节点详情页或管网节点管理页。
- 不调整表格列顺序、标题、宽度和样式。

## 验证

- 运行 `map-popup-formatters.test.ts`，验证中文值和空值展示。
- 运行 `map-popup-base-drawer.test.ts`，确认管网节点专用列配置仍然存在。
- 涉及 TypeScript 源码时运行 `pnpm typecheck`。
