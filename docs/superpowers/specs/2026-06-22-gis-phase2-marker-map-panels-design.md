# GIS 二期第 14 步标注详情地图辅助面板设计

## 背景

GIS 二期已经完成地图关联设施接口、地图周边设施接口、标注点后台 CRUD 和标注详情子资源页签。前端 GIS 地图展示相关代码已按用户要求转人工处理，AI 后续不修改 `nanda-gis-web/apps/web-antd/src/views/gisControl/home` 和 `nanda-gis-web/apps/web-antd/src/api/gis/map` 的地图展示逻辑。

第 13 步已经在标注点详情弹窗中接入处理记录和图片附件。第 14 步继续沿用这个后台详情入口，将已完成的 `/gis/map/relations` 和 `/gis/map/nearby` 能力以只读页签方式接入标注点详情，让后台用户不进入地图页面也能查看标注点周边和关联设施信息。

## 目标

- 在标注点详情弹窗中新增地图辅助信息页签。
- 复用已有地图关联设施和周边设施后端接口，不新增后端路由。
- 以只读方式展示关联设施和周边设施摘要。
- 保持第 12、13 步标注后台页面模式一致。
- 不修改 GIS 地图页、图层、定位、高亮、弹窗或地图 API 前端目录。

## 范围

### 包含

- 扩展 `nanda-gis-web/apps/web-antd/src/api/gis/marker`，增加标注详情内使用的关联设施和周边设施 API 封装。
- 在 `nanda-gis-web/apps/web-antd/src/views/gisControl/marker` 下新增关联设施面板和周边设施面板。
- 修改 `marker-detail-modal.vue`，在现有基础信息、处理记录、图片附件页签后增加关联设施和周边设施页签。
- 增加前端源码级测试，约束 API 路径、页签、组件引用和禁止导入地图展示目录。
- 复跑已有标注点前端测试和后端地图/标注目标测试。
- 同步二期台账、全局设计变更、实施计划和复盘文档。

### 不包含

- 不修改 `nanda-gis-web/apps/web-antd/src/views/gisControl/home`。
- 不修改 `nanda-gis-web/apps/web-antd/src/api/gis/map`。
- 不实现地图定位、高亮、地图弹窗、地图点选、图层联动或测量工具。
- 不新增顶层菜单。
- 不新增后端关联设施或周边设施路由。
- 不在本步扩展企业、排口、河道、管网等其他业务详情弹窗。
- 不实现关联设施编辑、绑定、解绑、拓扑维护或导航跳转。

## 页面设计

### 标注详情页签

`marker-detail-modal.vue` 在现有页签基础上追加：

- `关联设施`
- `周边设施`

最终页签顺序为：

1. 基础信息
2. 处理记录
3. 图片附件
4. 关联设施
5. 周边设施

两个新增页签只在详情弹窗内展示，不影响标注点列表、新增/编辑弹窗和处理状态操作。

### 关联设施面板

关联设施面板调用：

```text
GET /gis/map/relations?bizType=MARKER&bizId={markerId}
```

展示方式：

- 顶部展示源要素名称、业务类型和是否可定位。
- 下方按后端返回的分组展示关联对象。
- 每个分组使用表格展示摘要字段：
  - 名称
  - 编号
  - 业务类型
  - 状态
  - 图层编码
  - 经度
  - 纬度

空数据时显示空状态，不提示错误。接口失败时显示加载失败提示并保留重试按钮。

### 周边设施面板

周边设施面板优先以当前标注点坐标作为中心点调用：

```text
GET /gis/map/nearby?longitude={longitude}&latitude={latitude}&radius=500
```

如果标注点缺少经纬度，则改用源要素方式调用：

```text
GET /gis/map/nearby?bizType=MARKER&bizId={markerId}&radius=500
```

展示方式：

- 顶部展示查询中心点和半径。
- 默认半径固定为 `500` 米，不在本步提供半径输入控件。
- 下方按业务类型分组展示附近设施。
- 每个分组使用表格展示摘要字段：
  - 名称
  - 编号
  - 业务类型
  - 状态
  - 距离
  - 经度
  - 纬度

后端返回结果中如果包含当前标注点自身，前端不做额外过滤；是否排除自身由后端地图服务策略负责。

## 数据契约

### 前端类型

在 `api/gis/marker/model.d.ts` 中补充详情面板需要的最小类型：

- `GisMarkerMapSummaryVO`
- `GisMarkerMapRelationGroupVO`
- `GisMarkerMapRelationsVO`
- `GisMarkerMapNearbyGroupVO`
- `GisMarkerMapNearbyVO`

类型只描述面板展示所需字段，不复制地图模块全部类型，避免让标注后台页面依赖地图展示目录。

### API 封装

在 `api/gis/marker/index.ts` 中新增：

```ts
export function markerMapRelations(markerId: ID)
export function markerMapNearby(marker: Pick<GisMarkerVO, 'markerId' | 'longitude' | 'latitude'>)
```

`markerMapRelations` 固定提交 `bizType=MARKER` 和当前 `markerId`。

`markerMapNearby` 当经纬度完整时提交显式坐标和 `radius=500`；经纬度不完整时提交 `bizType=MARKER`、`bizId=markerId` 和 `radius=500`。

## 权限与访问控制

- 标注详情弹窗仍沿用标注点详情入口权限，不新增按钮权限。
- 后端 `/gis/map/relations`、`/gis/map/nearby` 继续由既有地图接口权限和服务层可见性策略控制。
- 前端不绕过标注点详情权限，不直接调用其他业务 CRUD 详情接口补数据。

## 错误处理

- 加载中显示表格 loading 状态。
- 空数据显示空状态。
- 接口失败时显示简短错误提示，并提供重试按钮。
- 标注点缺少坐标时，周边设施面板仍尝试源要素查询；后端如返回缺少中心点错误，前端展示“暂无可用中心点”。
- 关联设施和周边设施失败不影响基础信息、处理记录和图片附件页签。

## 测试策略

- 扩展 `marker-api.test.ts`，约束新增 API 函数、路径和 `MARKER` 业务类型参数。
- 扩展 `marker-schema.test.ts`，约束详情弹窗新增两个页签、引用两个面板组件、没有导入 `gisControl/home` 或 `api/gis/map`。
- 新增面板源码级测试，约束关联设施面板和周边设施面板包含加载、空状态、重试和表格字段。
- 运行标注点前端测试：

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts
```

- 运行后端目标回归：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisMarkerPolicyTest,GisMarkerServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

- 运行前后端空白检查：

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check
```

## 验收口径

- 标注点详情弹窗出现“关联设施”和“周边设施”两个页签。
- 关联设施页签能按标注点 `MARKER + markerId` 查询并分组展示结果。
- 周边设施页签能按标注点坐标或源要素查询 `500` 米范围结果。
- 新增面板只读，不提供编辑、绑定、解绑或地图跳转能力。
- 不修改 GIS 地图页和地图 API 前端目录。
- 前端标注相关测试、后端地图/标注目标测试和前后端 `diff --check` 通过。
