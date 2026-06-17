# GIS 关联选择器扩展设计

## 背景

GIS 一期已新增 `GisRelationSelector`，用于企业和河道 ID 的弹窗检索选择，覆盖排口、应急池、水利设施中的企业和河道关联字段。现有实现把 `enterprise` 和 `river` 资源差异直接写在选择器共享逻辑中，继续加入管网、设备、排口、应急池、水利设施、排水节点后，组件会承担过多实体差异，后续维护困难。

同时，部分页面仍保留手工输入业务对象 ID：

- 排水节点查询区和新增/编辑弹窗仍输入 `pipelineId`。
- 设备绑定查询区和新增弹窗仍输入 `deviceId`、`targetId`。
- 新增资源选择器后，查询区需要支持多选；如果后端当前只支持单值查询，应同步新增数组字段和 `IN` 查询。

## 目标

- 将 `GisRelationSelector` 拆为通用弹窗选择内核和独立资源配置。
- 企业、河道只保留各自资源配置，不再作为通用组件内部特例。
- 新增管网、监测设备、排口、应急池、水利设施、排水节点弹窗选择能力。
- 查询区关联 ID 选择统一支持多选，并在后端补齐数组查询字段。
- 新增/编辑弹窗继续使用单值字段，提交协议保持业务保存接口语义清晰。
- 设备绑定目标对象选择使用动态组件，根据 `targetType` 切换目标资源。

## 范围

### 前端范围

资源选择器支持以下目标：

| 目标 | target | 主键字段 | 编号字段 | 名称字段 | 详情接口 | 列表接口 |
| --- | --- | --- | --- | --- | --- | --- |
| 企业 | `enterprise` | `enterpriseId` | `enterpriseCode` | `enterpriseName` | `/gis/enterprise/{id}` | `/gis/enterprise/list` |
| 河道 | `river` | `riverId` | `riverCode` | `riverName` | `/gis/river/{id}` | `/gis/river/list` |
| 管网 | `pipeline` | `pipelineId` | `pipelineCode` | `pipelineName` | `/gis/pipeline/{id}` | `/gis/pipeline/list` |
| 监测设备 | `monitorDevice` | `deviceId` | `deviceCode` | `deviceName` | `/gis/monitor-device/{id}` | `/gis/monitor-device/list` |
| 排口 | `outfall` | `outfallId` | `outfallCode` | `outfallName` | `/gis/outfall/{id}` | `/gis/outfall/list` |
| 应急池 | `emergencyPool` | `poolId` | `poolCode` | `poolName` | `/gis/emergencyPool/{id}` | `/gis/emergencyPool/list` |
| 水利设施 | `hydraulicFacility` | `facilityId` | `facilityCode` | `facilityName` | `/gis/hydraulicFacility/{id}` | `/gis/hydraulicFacility/list` |
| 排水节点 | `pipelineNode` | `nodeId` | `nodeCode` | `nodeName` | `/gis/pipelineNode/{id}` | `/gis/pipelineNode/list` |

页面接入范围：

- 排水节点查询区：`pipelineIds` 多选管网。
- 排水节点新增/编辑弹窗：`pipelineId` 单选管网。
- 设备绑定查询区：`deviceIds` 多选设备；`targetIds` 根据 `targetType` 多选目标对象。
- 设备绑定新增弹窗：`deviceId` 单选设备；`targetId` 根据 `targetType` 单选目标对象。
- 已接入企业/河道的排口、应急池、水利设施页面保留现有交互，底层切换到资源配置。

### 后端范围

后端补齐查询专用数组字段和 `IN` 查询，新增/编辑字段不变：

| 模块 | 单值字段 | 新增查询数组字段 | 查询规则 |
| --- | --- | --- | --- |
| 排水节点 | `pipelineId` | `pipelineIds` | `pipelineId` 为空且 `pipelineIds` 非空时按 `IN` 查询 |
| 设备绑定 | `deviceId` | `deviceIds` | `deviceId` 为空且 `deviceIds` 非空时按 `IN` 查询 |
| 设备绑定 | `targetId` | `targetIds` | `targetId` 为空且 `targetIds` 非空时按 `IN` 查询，并继续受 `targetType` 过滤 |

已有数组查询保持现状：

- 排口：`enterpriseIds`、`riverIds`。
- 应急池：`enterpriseIds`。
- 水利设施：`riverIds`。

## 架构设计

### 资源配置模块

新增或拆分资源配置模块，例如 `relation-resources.ts`：

- 导出 `GisRelationTarget` 联合类型。
- 导出 `getGisRelationResource(target)`。
- 每个资源配置独立声明：
  - `idField`
  - `codeField`
  - `nameField`
  - `regionField`
  - `title`
  - `nameLabel`
  - `codeLabel`
  - `list`
  - `detail`
  - `queryBuilder`
  - `columns`

通用选择器不再直接 import 企业、河道 API，而是通过资源配置调用。

### 通用选择器组件

`relation-selector.vue` 保留现有交互职责：

- 单选和多选。
- 输入框回显。
- 输入框内联清除。
- 弹窗分页列表。
- 检索字段。
- checkbox 勾选和行点击切换。
- “确定/取消”提交或放弃。
- 状态列 Tag 展示。

组件只依赖 `GisRelationResource` 的抽象接口，不关心具体业务实体。

### 设备绑定动态目标选择器

新增 `GisDeviceBindTargetSelector` 组件，作为设备绑定页面专用动态包装：

- 接收 `targetType`、`value`、`multiple`、`disabled`、`selectedRows`。
- 根据 `targetType` 映射 `GisRelationTarget`。
- `targetType` 为空时禁用选择器，并提示先选择目标类型。
- `targetType` 变化时清空 `targetId` / `targetIds` 和已选行缓存。
- 内部复用 `GisRelationSelector`，不重复实现弹窗。

目标类型映射以现有设备绑定目标类型字典为准，预期覆盖：

| targetType 语义 | 选择器 target |
| --- | --- |
| 企业 | `enterprise` |
| 河道 | `river` |
| 管网 | `pipeline` |
| 排口 | `outfall` |
| 应急池 | `emergencyPool` |
| 水利设施 | `hydraulicFacility` |
| 排水节点 | `pipelineNode` |

## 数据流

### 查询区

1. 用户点击选择器打开弹窗。
2. 选择一个或多个业务对象。
3. 表单字段写入数组字段，例如 `pipelineIds`、`deviceIds`、`targetIds`。
4. 前端调用对应分页接口。
5. 后端 BO 接收数组字段。
6. Service 在单值字段为空且数组字段非空时使用 `IN` 查询。

### 新增/编辑弹窗

1. 用户点击选择器打开弹窗。
2. 选择单个业务对象。
3. 表单字段写入单值字段，例如 `pipelineId`、`deviceId`、`targetId`。
4. 保存接口沿用现有 BO 字段和校验。

### 设备绑定目标选择

1. 用户先选择 `targetType`。
2. `GisDeviceBindTargetSelector` 映射目标资源。
3. 用户选择目标对象。
4. 用户切换 `targetType` 时清空旧目标 ID，避免旧 ID 被提交到新类型。

## 测试策略

### 前端单元测试

覆盖：

- `getGisRelationResource` 能返回 8 类资源配置。
- 每类资源能按名称和编号格式化展示。
- 通用选择器继续保持单选、多选、清空、行点击、状态 Tag 逻辑。
- 页面 schema 中查询字段使用数组字段，弹窗字段使用单值字段。
- 设备绑定动态目标选择器在 `targetType` 为空时禁用，在目标类型切换时清空值。

### 后端测试

覆盖：

- 排水节点 `pipelineIds` 查询生成 `IN` 条件。
- 设备绑定 `deviceIds` 查询生成 `IN` 条件。
- 设备绑定 `targetIds` 查询生成 `IN` 条件，并与 `targetType` 组合过滤。
- 已有企业/河道数组查询不回退。

### 验证命令

计划执行：

```bash
pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__
pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
git diff --check
```

已知前端全量 typecheck 存在项目既有基线问题，验收时需要过滤并确认 `src/views/gisControl`、`src/api/gis`、`src/adapter/component` 无新增错误。

## 验收口径

- 通用选择器代码中不再内置企业和河道资源差异。
- 企业、河道、管网、设备、排口、应急池、水利设施、排水节点均可通过同一选择器弹窗选择。
- 查询区关联业务对象字段支持多选，并能通过后端数组字段正确过滤。
- 新增/编辑弹窗仍提交单个业务对象 ID。
- 排水节点不再手工输入管网 ID。
- 设备绑定不再手工输入设备 ID 和目标 ID。
- 设备绑定目标选择使用动态组件，且切换目标类型会清空旧目标值。
- 已有企业/河道选择器的单选、多选、回显、清空、行点击和状态 Tag 行为不回退。
