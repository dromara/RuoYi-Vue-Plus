# GIS 地图弹窗管网节点扩展列设计

## 背景

后台“地图弹窗模拟”页面的管网详情包含“管网节点”标签页。该列表使用前端专用的 `pipelineNodeColumns`，目前展示节点名称、节点编号、节点类型、状态、经度和纬度。

用户需要补充井深和管径，并将经纬度合并展示为一列“GPS坐标”。管网节点没有独立在线状态字段，因此本次不增加“在线状态”列，继续保留现有启用/禁用“状态”列。

当前 `/gis/map/relations` 接口返回的管网节点摘要只有节点名称、节点编号和节点类型。井深、管径存在于 `GisPipelineNodeVo`，但尚未进入关系摘要，单独修改前端会导致新增列没有数据。

## 目标

- 管网详情的“管网节点”列表增加“井深”和“管径”列。
- 将现有“经度”和“纬度”两列合并为“GPS坐标”列。
- GPS 坐标按 `经度, 纬度` 展示；任一坐标缺失时显示 `-`，避免输出不完整坐标。
- 保留现有节点名称、节点编号、节点类型和状态展示。
- 不增加在线状态字段，不引入逐行详情请求。

## 数据契约

后端 `GisMapServiceImpl.pipelineNodeSummary` 在现有英文 camelCase 摘要键基础上增加：

- `wellDepth`：井深。
- `pipeDiameter`：管径。

经度和纬度继续使用 `GisMapSearchItemVo` 顶层已有的 `longitude`、`latitude` 字段，不在 `summary` 中重复返回。

前端 `GisMapPopupSummary` 的 `summary` 保持 `Record<string, unknown>`，无需为通用摘要接口增加业务专属顶层字段。管网节点列通过小型格式化函数安全读取 `record.summary?.wellDepth` 和 `record.summary?.pipeDiameter`。

## 前端展示

`pipelineNodeColumns` 调整后的顺序为：

1. 节点名称
2. 节点编号
3. 节点类型
4. 状态
5. GPS坐标
6. 井深
7. 管径

“GPS坐标”读取摘要项顶层的 `longitude` 和 `latitude`，两者均存在时输出 `经度, 纬度`，否则输出 `-`。井深和管径读取 `summary` 中的新字段，空值显示 `-`，数值 `0` 必须正常显示。

表格横向滚动宽度随新增列适当增大，其他关系标签页继续使用 `relationsColumns`，不修改数据加载、分页、空状态和标签页过滤逻辑。

## 测试

后端先扩展 `GisMapSummaryContractTest` 或等价聚焦测试，验证管网节点摘要包含 `wellDepth`、`pipeDiameter` 英文键，再修改生产代码使测试通过。

前端先扩展 `map-popup-base-drawer.test.ts`，验证：

- `pipelineNodeColumns` 包含“GPS坐标”“井深”“管径”。
- 专用列不再分别声明“经度”和“纬度”。
- GPS 坐标由 `longitude`、`latitude` 合并格式化。
- 井深、管径读取英文摘要键。
- `pipelineNodes` 仍使用专用列，其他关系标签页仍使用通用列。

完成后运行前后端聚焦测试、前端类型检查和 `git diff --check`。

## 验收标准

- 管网详情的“管网节点”列表能显示完整 GPS 坐标、井深和管径。
- 坐标或摘要字段缺失时稳定显示 `-`，不显示 `undefined`、`null` 或不完整坐标。
- 列表不新增在线状态列，现有状态列行为不变。
- 接口不产生 N+1 请求，其他地图关系列表行为不变。
