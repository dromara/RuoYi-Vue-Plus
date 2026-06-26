# GIS 管网长度前端默认计算设计

## 背景

管网新增和编辑表单位于 `nanda-gis-web/src/views/gisControl/pipeline/pipeline-modal.vue`，字段 schema 位于 `pipeline/data.tsx`。当前管网记录保存起点节点 ID、终点节点 ID 和 `totalLength`。管网自身没有独立的起点经纬度、终点经纬度字段；节点模型 `GisPipelineNodeVO` 提供 `longitude`、`latitude`。

需求是：前端根据起点经纬度和终点经纬度默认计算长度，用户可以修改并覆盖默认值。

## 目标

- 在管网表单选择起点节点和终点节点后，前端根据两端节点经纬度默认回填 `totalLength`。
- 用户手动修改 `totalLength` 后，保留用户输入。
- 当用户重新选择起点节点或终点节点时，按新的两端坐标重新计算默认长度。
- 不新增后端字段，不改变管网新增、编辑接口结构。

## 非目标

- 不把管网长度改为后端强制计算。
- 不新增独立的起点经度、起点纬度、终点经度、终点纬度管网字段。
- 不引入地图组件或完整 GIS 地图依赖。
- 不改变管线 GeoJSON 的录入和渲染逻辑。

## 方案

采用前端弹窗内计算方案。

管网表单继续使用 `GisRelationSelector` 选择 `pipelineNode`。选择器确认后会通过 `change` 事件返回选中的节点行；编辑已有数据时，选择器也会按 ID 加载节点详情用于展示。管网弹窗在起点、终点选择器的 `change` 中记录当前节点行，当两端节点都存在有效 `longitude` 和 `latitude` 时，使用 Haversine 球面距离计算两点直线距离。

计算结果写入 `totalLength`，单位按现有字段语义使用米，保留 2 位小数。

## 覆盖规则

- 起点和终点节点均有有效坐标时，自动计算并写入 `totalLength`。
- 用户修改 `totalLength` 后，标记为手动覆盖，不因普通表单变化自动重算。
- 用户重新选择起点节点或终点节点时，清除上一轮手动覆盖状态，并用新坐标重新计算一次默认长度。
- 如果任一端缺少坐标或坐标不是有限数字，不自动修改 `totalLength`，避免覆盖用户已有输入。
- 清空任一端节点时，不清空 `totalLength`，用户可保留手工值。

## 组件与数据流

- `pipeline/data.tsx`
  - 给 `startNodeId` 和 `endNodeId` 的 `GisRelationSelector` 通过 `componentProps.onChange` 增加选择变化回调。
  - 给 `totalLength` 的 `InputNumber` 通过 `componentProps.onChange` 增加用户编辑回调。

- `pipeline/pipeline-modal.vue`
  - 维护当前起点节点、终点节点和 `totalLength` 手动覆盖状态。
  - 打开编辑弹窗加载详情后，从 `startNode`、`endNode` 初始化节点缓存。
  - 选择节点变化时更新缓存并尝试计算长度。
  - 关闭弹窗后重置节点缓存和覆盖状态。

- 可测试纯函数
  - 抽出经纬度校验和 Haversine 距离计算函数，便于单测覆盖。

## 错误处理

- 坐标缺失、空字符串、`NaN`、无穷大都视为无效坐标，不抛错、不写入长度。
- 距离计算只依赖前端已有节点行数据，不新增接口调用失败路径。
- 表单提交沿用现有校验、业务编号预览、脏数据关闭确认和 add/update API 流程。

## 测试

前端增加或更新 Vitest：

- 距离计算函数：有效坐标返回米级距离并保留 2 位小数。
- 坐标无效时不返回计算结果。
- 管网 schema：起点、终点仍使用 `GisRelationSelector`，且具备选择变化回调入口。
- 源码行为约束：管网弹窗包含节点选择变化处理和总长度手动覆盖处理。

最小验证命令：

```bash
pnpm test:unit -- src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts
pnpm typecheck
```
