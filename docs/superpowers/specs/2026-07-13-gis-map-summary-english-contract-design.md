# GIS 地图 Summary 英文契约统一设计

## 背景

GIS 地图搜索、图层、详情、关联、周边和收藏响应中的 `summary` 当前存在两套键名风格：

- `GisMapFeatureAssembler` 大量使用“企业名称”“节点类型”等中文键。
- `GisMapServiceImpl` 的降级摘要大部分也使用中文键，标注点部分字段已使用英文键。

中文键把接口数据结构与页面文案绑定，前端需要使用 `summary['节点类型']` 读取数据，不利于类型约束和跨端复用。用户确认将全部 GIS 地图 `summary` 键统一为英文 camelCase，并同步修改后端和前端，不保留中文键兼容。

## 目标

- 所有 GIS 地图 `summary` 只返回英文 camelCase 键。
- 有空间要素和无空间要素两条数据路径使用相同字段语义。
- 地图搜索、图层、详情、关联、周边和收藏复用统一契约。
- 前端不再读取任何中文 summary 键。
- 更新后端与前端测试，防止中文键重新出现。

## 非目标

- 不新增 Summary DTO，不改变 `summary` 的 `Map<String, Object>` / `Record<string, unknown>` 外层类型。
- 不修改业务实体、数据库表、业务详情 VO 或地图接口路径。
- 不调整 summary 字段值、字典原始值或权限逻辑。
- 不修改真实地图渲染行为和模拟弹窗其他列。

## 契约映射

### 企业

- `企业名称` → `enterpriseName`
- `所属园区` → `deptName`
- `所属行业` → `industry`
- 降级摘要中的 `企业编号` → `enterpriseCode`

### 排口

- `排口名称` → `outfallName`
- `所属企业` → `enterpriseName`
- `接入河道` → `riverName`
- 降级摘要中的 `排口编号` → `outfallCode`

### 应急池

- `应急池名称` → `poolName`
- `所属企业` → `enterpriseName`
- `总容量` → `totalCapacity`
- 降级摘要中的 `应急池编号` → `poolCode`

### 河道

- `河道名称` → `riverName`
- `所属园区` → `deptName`
- `河道长度` → `length`
- 降级摘要中的 `河道编号` → `riverCode`

### 水利设施

- `设施名称` → `facilityName`
- `所属河道` → `riverName`
- `设施类型` → `facilityType`
- 降级摘要中的 `设施编号` → `facilityCode`

### 管网

- `管网名称` → `pipelineName`
- `管网类型` → `pipelineType`
- `总长度` → `totalLength`
- 降级摘要中的 `管网编号` → `pipelineCode`

### 排水节点

- `节点名称` → `pipelineNodeName`
- `节点类型` → `nodeType`
- 降级摘要中的 `节点编号` → `nodeCode`

### 监测设备 / 实测点

- `设备名称` → `deviceName`
- `设备类型` → `deviceType`
- `健康状态` → `healthStatus`
- 降级摘要中的 `设备编号` → `deviceCode`

### 用户标注点

- `标注名称` → `markerName`
- `标注类型` → `markerType`
- `处理状态` → `processStatus`
- `可见范围` → `visibilityScope`
- `所属园区` → `deptName`
- 保留现有英文降级字段：`deptId`、`description`

## 后端设计

### 地图要素装配器

修改 `GisMapFeatureAssembler` 中九类业务对象的 `summary(...)` 调用，所有键替换为上述英文字段名。值来源保持不变，例如 `deptName` 仍使用 `displayDept(...)` 的现有回退逻辑。

### 地图服务降级摘要

修改 `GisMapServiceImpl` 中企业、排口、应急池、河道、水利设施、管网、排水节点和监测设备的所有 `searchSummary(...)` 调用。详情、检索和关联摘要均使用相同英文名称与编号字段。

`markerSummary(...)` 已使用英文键，保持字段集合不变；装配器侧改为相同英文风格。

### 统一性约束

不在响应中同时返回中英文两份键。所有新增或修改的地图摘要只能使用 Java 领域字段对应的 camelCase 名称。

## 前端设计

`nanda-gis-web` 的 `formatPipelineNodeType` 改为只读取：

```text
record.summary.nodeType
```

删除对 `record.summary['节点类型']` 的兼容读取。管网节点专用列表列、字典转换和空值 `-` 兜底保持不变。

实施时保留前端工作区中用户尚未提交的弹窗标签文案和 `vite.config.ts` 修改，提交不得混入这些内容。

## 兼容性

本次是明确的不向后兼容键名切换：

- 旧消费者若读取中文键，需要同步迁移到英文键。
- 当前仓库内已确认的前端中文键消费者只有模拟弹窗节点类型格式化逻辑，将在同一变更中迁移。
- `summary` 外层结构、值类型和接口路径不变。

## 测试与验证

### 后端

- 更新 `GisMapFeatureAssemblerTest`，断言各业务类型使用英文键。
- 更新 `GisMapServiceImplTest` 中详情或摘要断言。
- 新增静态契约测试或扩展现有策略测试，扫描 `GisMapFeatureAssembler.java` 和 `GisMapServiceImpl.java` 的 summary 生成区域，禁止已知中文键重新出现。
- 运行地图装配器、地图服务、关联、收藏、搜索和周边相关目标测试。

### 前端

- 修改节点类型格式化测试，只使用 `summary.nodeType`。
- 增加源码约束，确认不再出现 `summary?.['节点类型']`。
- 运行模拟弹窗和共享字典聚焦测试。
- 使用项目既有 GIS 路径类型过滤方式，确认无本次路径诊断。

### 差异检查

- 后端业务变更仅涉及 GIS 地图 summary 生成与相关测试。
- 前端业务变更仅涉及模拟弹窗 summary 读取与相关测试。
- `git diff --check` 无输出。
- 用户已有未提交前端修改保持未暂存，不进入本次提交。

## 验收标准

- 所有 GIS 地图响应的 `summary` 键均为英文 camelCase。
- 管网节点关系摘要返回 `pipelineNodeName` 和 `nodeType`。
- 模拟弹窗节点类型正常显示中文字典标签，且前端不依赖中文键。
- 后端与前端目标测试通过。
- 不修改数据库、业务 VO、地图接口路径和用户未提交的前端内容。
