# 排口导入所属对象名称转ID设计

## 目标

排口 Excel 导入时，“所属对象”列由原来的“填写对象ID”改为“填写对象名称”，
导入时按“所属对象类型”列决定查询哪张 GIS 业务表，再把对象名称精确转换为对象ID。

## 背景与范围

- 排口已从“所属企业 + 接入河道”改为 `targetType/targetId` 统一所属对象，支持企业、河道、管网、排口、应急池、水利设施、排水节点等类型。
- 导出模板 `GisOutfallBo` 中“所属对象”列当前按 `Long` 直接解析，用户填名称会解析失败；本次改为按名称解析。
- 仅调整排口 Excel 导入链路；手工新增/编辑接口仍由前端传 `targetId`，不改变校验口径。
- “所属对象类型”列继续使用字典 `gis_device_bind_target_type` 的显示标签（企业、河道、管网节点等）。

## 方案

### 1. 名称解析服务 `GisTargetObjectNameResolver`

新增 Spring 组件，职责：

1. 把“所属对象类型”字典标签通过 `DictService` 转为类型编码；
2. 按编码选择对应业务 Mapper；
3. 对象名称去除首尾空白后全库精确匹配（与既有 `selectByEnterpriseName` 一致，不叠加当前部门数据权限）；
4. 命中返回对象ID，未命中抛出“XX不存在：名称”，未知类型抛出“所属对象类型不合法”，实测点等暂不支持按名称导入的类型抛出明确提示。

对应表：

| 类型编码 | 表 | 名称字段 | Mapper 方法 |
| --- | --- | --- | --- |
| `ENTERPRISE` | `gis_enterprise` | `enterprise_name` | `selectByEnterpriseName`（已有） |
| `RIVER` | `gis_river` | `river_name` | `selectByRiverName`（新增） |
| `PIPELINE` | `gis_pipeline` | `pipeline_name` | `selectByPipelineName`（新增） |
| `OUTFALL` | `gis_outfall` | `outfall_name` | `selectByOutfallName`（新增） |
| `EMERGENCY_POOL` | `gis_emergency_pool` | `pool_name` | `selectByPoolName`（新增） |
| `HYDRAULIC_FACILITY` | `gis_hydraulic_facility` | `facility_name` | `selectByFacilityName`（新增） |
| `PIPELINE_NODE` | `gis_pipeline_node` | `pipeline_node_name` | `selectByPipelineNodeName`（新增） |

### 2. 行级转换器 `GisTargetObjectExcelConverter`

新增 `Converter<Long>`，参照 `DeptExcelConverter` 的“名称转ID”写法，但需要读取同一行的“所属对象类型”：

- 通过 `ReadConverterContext.getAnalysisContext()` 拿到 `readSheetHolder().getExcelReadHeadProperty().getHeadMap()`，
  按 `Head.fieldName == "targetType"` 找到所属对象类型列；
- 从 `readRowHolder().getCellMap()` 读取该列单元格值（字典标签）；
- 委托 `GisTargetObjectNameResolver.resolveId(类型标签, 名称)` 得到ID。

`GisOutfallBo.targetId` 改为：

```java
@ExcelProperty(value = "所属对象", converter = GisTargetObjectExcelConverter.class)
private Long targetId;
```

### 3. 转换失败原因透出

FastExcel 会把 Converter 抛出的异常包装为 `ExcelDataConvertException`，而
`DefaultExcelListener.onException` 原实现只输出“第X行-第Y列-表头Z: 解析异常”，
丢失了“企业不存在：某某公司”等具体原因。本次在 `ruoyi-common-excel` 的
`DefaultExcelListener` 中拼接 `cause.getMessage()`，让所有 Converter 类错误都能显示具体原因。

### 4. 导出字典字段同步转标签

`GisOutfallVo` 的所属对象类型、排口类型、排放类型、状态四个字典字段导出时
同样接入 `ExcelDictConvert` + `@ExcelDictFormat`，与导入 BO 使用同一字典，
导出文件直接展示“企业、雨水、连续、启用”等标签，保证“导出后再导入”口径一致。

## 错误处理

- 名称为空：转换器返回 `null`，由 `GisOutfallServiceImpl.validEntityBeforeSave` 报“所属对象不能为空”。
- 所属对象类型为空：转换器报“所属对象类型不能为空，无法解析所属对象”。
- 类型标签非法：报“所属对象类型不合法”。
- 名称未命中：报“{类型标签}不存在：{名称}”。
- `MEASURE_POINT`（实测点）暂不支持按名称导入：报“暂不支持按名称导入所属对象类型：实测点”。
- 转换期错误经 `DefaultExcelListener` 聚合到读取错误列表，由 `GisExcelImportService` 统一按行汇总并整体回滚。

## 验收标准

- 排口导入模板“所属对象”列填写对象名称，按“所属对象类型”匹配对应表名称后写入 `target_id`。
- 名称首尾空白不影响匹配。
- 类型/名称未命中时导入失败信息包含具体原因和行号。
- 手工新增/编辑、列表行为不变；导出字典字段输出中文标签，可重新导入。
- `ruoyi-gis` 聚焦测试和全量测试通过，`git diff --check` 无输出。
