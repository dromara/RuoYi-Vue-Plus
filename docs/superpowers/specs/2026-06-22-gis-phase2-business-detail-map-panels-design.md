# GIS 二期第 15 步核心业务详情地图辅助面板设计

## 背景

GIS 二期已经完成地图关联设施接口、地图周边设施接口，以及标注点详情中的关联设施和周边设施只读页签。前端地图展示相关代码仍按用户要求由人工处理，AI 不修改 `nanda-gis-web/apps/web-antd/src/views/gisControl/home` 和 `nanda-gis-web/apps/web-antd/src/api/gis/map`。

第 14 步只在标注点详情弹窗内接入地图辅助信息。用户确认下一步将该能力扩展到企业、排口、河道、管网等其他后台业务详情页，让后台用户不进入地图页面也能查看对象的直接关联设施和 500 米周边设施。

## 目标

- 在一期核心业务详情弹窗中新增地图辅助只读页签。
- 复用已有 `/gis/map/relations` 与 `/gis/map/nearby` 后端接口，不新增后端路由。
- 将第 14 步标注私有面板沉淀为 GIS 共享详情辅助面板，避免在 8 个业务模块中复制代码。
- 保持详情弹窗只读，不提供编辑、绑定、解绑、拓扑维护、地图跳转或定位高亮。
- 不修改 GIS 地图页、图层、搜索定位、高亮、弹窗或地图 API 前端目录。

## 方案选择

### 方案 A：每个业务模块复制一套面板

实现最直接，但企业、排口、应急池、河道、水利设施、管网、排水节点和监测设备会产生重复 API 类型、重复加载状态和重复表格字段。后续字段或错误处理调整需要多处同步，维护成本高。

### 方案 B：抽出共享地图辅助 API 和共享面板

新增 `_shared/map-helper` 类型、API 和面板组件，各业务详情弹窗只传 `bizType`、`bizId` 和可选坐标。标注点详情也可以后续迁移到共享面板。本步推荐该方案，因为它最小化重复并保持地图展示目录隔离。

### 方案 C：一次性做通用详情框架重构

把所有详情弹窗重构为统一详情容器，再插入地图辅助页签。该方案抽象更完整，但会触碰大量既有详情展示结构，回归范围过大，不适合作为第 15 步。

本步采用方案 B。

## 范围

### 包含

- 新增 GIS 共享地图辅助类型、API 封装和只读面板组件。
- 企业、排口、应急池、河道、水利设施、管网、排水节点和监测设备详情弹窗增加“基础信息 / 关联设施 / 周边设施”页签。
- 关联设施统一调用：

```text
GET /gis/map/relations?bizType={bizType}&bizId={bizId}
```

- 周边设施统一优先用详情对象坐标调用：

```text
GET /gis/map/nearby?longitude={longitude}&latitude={latitude}&radius=500
```

- 缺少点坐标时降级为源要素调用：

```text
GET /gis/map/nearby?bizType={bizType}&bizId={bizId}&radius=500
```

- 新增源码级前端测试，约束共享 API、共享组件、8 个详情弹窗页签和禁止导入地图展示目录。
- 复跑 GIS 详情相关前端测试和后端地图关联/周边目标测试。
- 同步二期台账、全局设计变更、实施计划和复盘文档。

### 不包含

- 不修改 `nanda-gis-web/apps/web-antd/src/views/gisControl/home`。
- 不修改 `nanda-gis-web/apps/web-antd/src/api/gis/map`。
- 不新增后端地图关联设施或周边设施路由。
- 不新增顶层菜单、按钮权限或菜单 SQL。
- 不接入设备绑定详情弹窗；设备绑定不是 `GisMapBizTypeEnum` 中的地图业务对象。
- 不重复实现标注点详情页签；标注点已在第 14 步完成，本步只允许后续计划中迁移复用共享面板，不作为验收必要条件。
- 不实现移动端页面、地图定位、高亮、地图跳转、测距、测面积或轻量拓扑维护。

## 业务类型映射

| 前端详情模块 | 地图业务类型 | 详情主键 | 坐标来源 |
| --- | --- | --- | --- |
| 企业详情 | `ENTERPRISE` | `enterpriseId` | `longitude`、`latitude` |
| 排口详情 | `OUTFALL` | `outfallId` | `longitude`、`latitude` |
| 应急池详情 | `EMERGENCY_POOL` | `poolId` | `longitude`、`latitude` |
| 河道详情 | `RIVER` | `riverId` | 无稳定点坐标时走源要素查询 |
| 水利设施详情 | `HYDRAULIC_FACILITY` | `facilityId` | `longitude`、`latitude` |
| 管网详情 | `PIPELINE` | `pipelineId` | 无稳定点坐标时走源要素查询 |
| 排水节点详情 | `PIPELINE_NODE` | `nodeId` | `longitude`、`latitude` |
| 监测设备详情 | `MONITOR_DEVICE` | `deviceId` | `longitude`、`latitude` |

河道和管网属于线要素，周边设施默认使用源要素方式调用。后端当前只对能解析中心点的对象返回周边结果；如果缺少中心点，前端展示“暂无可用中心点”。

## 前端结构

### 共享 API

新增 `nanda-gis-web/apps/web-antd/src/api/gis/map-helper`：

- `model.d.ts` 定义后台详情面板需要的最小地图摘要类型。
- `index.ts` 封装 `gisMapHelperRelations` 和 `gisMapHelperNearby`。

共享 API 只依赖通用 HTTP 客户端，不从 `api/gis/map` 导入类型或函数，避免触碰前端地图 API 目录。

### 共享面板

新增 `nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/map-helper-relations-panel.vue`：

- 接收 `bizType` 和 `bizId`。
- 展示源要素、可定位状态、分组关联设施表格。
- 支持 loading、空状态、失败提示和重试。

新增 `nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/map-helper-nearby-panel.vue`：

- 接收 `bizType`、`bizId`、`longitude`、`latitude`。
- 默认半径固定 `500` 米。
- 坐标完整时按显式经纬度查询；坐标缺失时按源要素查询。
- 展示中心点、半径、总数和分组周边设施表格。
- 支持 loading、空状态、缺少中心点提示、失败提示和重试。

### 详情弹窗接入

8 个详情弹窗保持现有详情字段和加载接口不变，只把 `Descriptions` 包入 `Tabs`：

1. `基础信息`
2. `关联设施`
3. `周边设施`

基础信息页签继续使用现有 `Descriptions`。两个新增页签在 `detail` 加载完成后传入当前业务类型和主键。弹窗宽度可按内容从现有 `720px` 或 `760px` 调整到 `900px`，但不改变列表页入口和新增/编辑弹窗职责。

## 权限与访问控制

- 详情弹窗仍沿用原业务详情入口权限，不新增按钮权限。
- 后端 `/gis/map/relations` 和 `/gis/map/nearby` 继续由既有地图接口权限、部门数据权限和服务层可见性策略控制。
- 前端不绕过业务详情权限，不额外调用其他业务 CRUD 接口补数据。

## 错误处理

- 关联设施和周边设施加载失败只影响当前页签，不影响基础信息展示。
- 空关联分组显示“暂无关联设施”。
- 空周边结果显示“暂无周边设施”。
- 缺少可用中心点时显示“暂无可用中心点”。
- 重试按钮只重新请求当前页签数据，不重新加载业务详情。

## 测试策略

- 新增共享 API 源码级测试，约束 `/gis/map/relations`、`/gis/map/nearby`、`radius: 500`、显式坐标优先和源要素降级逻辑。
- 新增共享面板源码级测试，约束加载、空状态、失败提示、重试、表格字段和禁止导入 `gisControl/home`、`api/gis/map`。
- 扩展业务详情源码级测试，约束 8 个详情弹窗包含 `Tabs`、`基础信息`、`关联设施`、`周边设施`、共享面板组件和正确 `bizType`。
- 运行前端目标测试：

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__ apps/web-antd/src/views/gisControl/enterprise/__tests__ apps/web-antd/src/views/gisControl/outfall/__tests__ apps/web-antd/src/views/gisControl/emergency-pool/__tests__ apps/web-antd/src/views/gisControl/river/__tests__ apps/web-antd/src/views/gisControl/hydraulic-facility/__tests__ apps/web-antd/src/views/gisControl/pipeline/__tests__ apps/web-antd/src/views/gisControl/pipeline-node/__tests__ apps/web-antd/src/views/gisControl/monitor-device/__tests__
```

- 运行后端目标回归：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

- 运行前后端空白检查：

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check
```

## 验收口径

- 8 个一期核心业务详情弹窗出现“基础信息 / 关联设施 / 周边设施”页签。
- 关联设施页签按当前业务对象的 `bizType + bizId` 查询并分组展示。
- 周边设施页签按点坐标或源要素查询 500 米范围内设施。
- 新增面板只读，不提供编辑、绑定、解绑、拓扑维护或地图跳转能力。
- 不修改 GIS 地图页和地图 API 前端目录。
- 前端目标测试、后端地图目标测试和前后端 `diff --check` 通过。
