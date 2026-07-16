# 模拟弹窗列表状态中文展示设计

## 背景

模拟弹窗详情中的列表直接展示接口状态值，导致企业的排口信息、应急池
信息、其他关联设施和附近设施显示 `0`、`1`。管网节点列表已接入 GIS
通用状态字典，需要将同类列表统一到相同渲染方式。

## 变更范围

- 通用关系列表 `relationsColumns` 使用 `renderGisStatus` 渲染状态。
- 管网节点列表 `pipelineNodeColumns` 继续使用 `renderGisStatus`。
- 附近设施列表 `nearbyColumns` 使用 `renderGisStatus` 渲染状态。
- 三类列直接复用 `render: renderGisStatus`，不重复包装渲染函数。
- GIS 通用状态保持 `0` 显示“启用”、`1` 显示“禁用”。
- 更新聚焦测试，确保三类列均接入统一状态渲染。

## 非目标

- 不修改后端接口或状态字段。
- 不处理当前无数据的实时监测占位表。
- 不处理设备清单的在线或健康状态，该字段使用不同字典语义。
- 不修改模拟弹窗之外的业务页面。

## 验证

- 先更新测试并确认旧实现不能满足三类列表统一渲染要求。
- 运行 `map-popup-base-drawer.test.ts` 和
  `map-popup-formatters.test.ts`。
- 对修改的 Vue 文件和测试文件运行 ESLint。
