# GIS 关联对象返回设计

## 背景

GIS 一期后端已完成企业、河道、管网、排口、应急池、水利设施、排水节点、监测设备和设备绑定的标准 CRUD。当前多个业务对象在响应中只返回关联 ID，例如排口只返回 `enterpriseId`、`riverId`，应急池只返回 `enterpriseId`，排水节点只返回 `pipelineId`。前端列表和详情展示时需要额外查对象或只能展示数字 ID，不利于业务使用。

前端已经完成关联对象选择器，新增和查询仍以 ID 字段作为提交协议。本次后端增强只调整响应展示数据，不改变保存、修改、查询入参。

## 目标

- 响应中保留现有关联 ID 字段，保证前端保存、编辑回填和兼容性不受影响。
- 为关联 ID 额外返回对应业务对象字段，例如 `enterprise`、`river`、`pipeline`、`device`、`target`。
- 关联对象内容按实际业务 VO 字段返回，不使用固定的 `id/name/code` 摘要结构。
- 分页、列表、详情返回口径保持一致。
- 批量补全关联对象，避免逐条记录触发 N+1 查询。
- 嵌套对象只返回直接字段，不递归补全它自身的关联对象。

## 范围

本次覆盖 GIS 一期已落地的直接关联字段：

| 模块 | 原有关联 ID | 新增响应对象字段 | 对象来源 |
| --- | --- | --- | --- |
| 排口 | `enterpriseId` | `enterprise` | `GisEnterpriseVo` |
| 排口 | `riverId` | `river` | `GisRiverVo` |
| 应急池 | `enterpriseId` | `enterprise` | `GisEnterpriseVo` |
| 水利设施 | `riverId` | `river` | `GisRiverVo` |
| 排水节点 | `pipelineId` | `pipeline` | `GisPipelineVo` |
| 设备绑定 | `deviceId` | `device` | `GisMonitorDeviceVo` |
| 设备绑定 | `targetType` + `targetId` | `target` | 按 `targetType` 返回对应业务 VO |

设备绑定 `target` 预期支持：

| targetType 语义 | target 返回对象 |
| --- | --- |
| 企业 | `GisEnterpriseVo` |
| 河道 | `GisRiverVo` |
| 管网 | `GisPipelineVo` |
| 排口 | `GisOutfallVo` |
| 应急池 | `GisEmergencyPoolVo` |
| 水利设施 | `GisHydraulicFacilityVo` |
| 排水节点 | `GisPipelineNodeVo` |

不在本次范围：

- 不替换或删除现有 `enterpriseId`、`riverId`、`pipelineId`、`deviceId`、`targetId` 字段。
- 不改变新增、编辑、查询 BO 的字段协议。
- 不新增跨模块聚合详情接口。
- 不递归补全嵌套对象内部的关联对象。
- 不调整 Excel 导入导出字段口径。

## 方案比较

### 方案一：VO 增加实际对象字段并由 Service 批量补全

在现有业务 VO 上增加展示型字段，例如 `GisOutfallVo.enterprise`、`GisOutfallVo.river`。Service 在 `queryById`、`queryPageList`、`queryList` 返回前统一调用补全逻辑，按 ID 集合批量查询关联主数据并设置到 VO。

优点：

- 响应结构直观，前端可以直接展示完整对象字段。
- 保留 ID 字段，兼容现有表单和查询。
- 通过批量查询控制性能。
- 不需要为每个列表重写复杂联表 SQL。

缺点：

- 需要在多个 Service 返回路径中显式调用补全逻辑。
- 设备绑定 `target` 为动态类型，需要额外分组处理。

### 方案二：使用翻译字段

新增 `enterpriseName`、`riverName` 等字段，通过翻译能力把 ID 转为名称。

优点：

- 实现较轻。
- 符合项目已有 `@Translation` 能力。

缺点：

- 只能返回名称等简单字段，不满足“根据实际对象属性返回”的要求。
- 后续如果前端需要编码、状态、区域等字段，还要继续加字段。

### 方案三：Mapper 联表查询宽 VO

为排口、应急池、水利设施、排水节点等分别写联表分页和详情查询，直接从 SQL 层返回关联对象字段。

优点：

- SQL 可控。
- 对固定关联关系直观。

缺点：

- 每个模块都要重写分页、列表、详情查询。
- 设备绑定 `targetType` 动态目标不适合普通联表。
- 容易和 `BaseMapperPlus` 默认 VO 映射分裂。

推荐采用方案一。

## 架构设计

### VO 字段

业务 VO 保留原 ID 字段并新增关联对象字段：

- `GisOutfallVo`
  - `private GisEnterpriseVo enterprise;`
  - `private GisRiverVo river;`
- `GisEmergencyPoolVo`
  - `private GisEnterpriseVo enterprise;`
- `GisHydraulicFacilityVo`
  - `private GisRiverVo river;`
- `GisPipelineNodeVo`
  - `private GisPipelineVo pipeline;`
- `GisDeviceBindVo`
  - `private GisMonitorDeviceVo device;`
  - `private Object target;`

`GisDeviceBindVo.target` 使用 `Object` 承载动态目标对象，运行时按 `targetType` 返回具体 VO。文档和前端类型应明确这是 GIS 业务对象联合类型。

### 关联对象补全组件

新增 GIS 模块内部补全组件，例如 `GisRelationResponseAssembler`，负责：

- 对单个 VO、列表 VO、分页 records 做统一补全。
- 收集企业、河道、管网、设备和动态目标 ID。
- 按对象类型批量查询对应 Mapper 的 `selectVoByIds`。
- 将查询结果按主键映射回业务 VO。
- 对不存在或已删除的关联对象保持 `null`，不影响主记录返回。

补全组件只服务后端响应展示，不参与保存校验。

### 非递归补全

嵌套对象只返回对应 Mapper 直接映射出的 VO 字段，不继续调用补全逻辑。

示例：

- 排口列表返回 `enterprise` 和 `river`。
- 设备绑定的 `target` 如果是排口，返回排口自身直接字段以及 `enterpriseId`、`riverId`，但不继续返回排口内部的 `enterprise`、`river` 对象。

这样可以避免响应体无限膨胀、循环引用和性能不可控。

## 数据流

### 分页查询

1. Controller 接收原有 BO 和分页参数。
2. Service 使用现有 wrapper 查询分页 VO。
3. Service 将 `result.getRecords()` 交给补全组件。
4. 补全组件按关联 ID 批量查询对象 VO 并回填。
5. Service 返回 `PageResult.build(records, total)`。

### 列表查询

1. Service 使用现有 wrapper 查询列表 VO。
2. Service 调用补全组件处理列表。
3. Controller 返回补全后的列表。

### 详情查询

1. Service 使用现有 `selectVoById` 查询单条 VO。
2. Service 调用补全组件处理单条记录。
3. Controller 返回补全后的详情。

## 错误处理

- 主记录不存在时沿用现有查询语义。
- 关联 ID 为空时，对象字段返回 `null`。
- 关联对象不存在、被逻辑删除或无查询结果时，对象字段返回 `null`。
- 补全查询不改变主查询的权限、过滤和分页结果。

## 测试策略

后端测试覆盖：

- 排口详情、列表或分页能补全 `enterprise` 和 `river`。
- 应急池能补全 `enterprise`，公共池或空企业 ID 返回 `null`。
- 水利设施能补全 `river`。
- 排水节点能补全 `pipeline`。
- 设备绑定能补全 `device`。
- 设备绑定按不同 `targetType` 补全 `target`。
- 嵌套对象不递归补全内部关联对象。
- 关联对象缺失时主记录仍返回，对象字段为 `null`。

验证命令计划：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisRelationResponseAssemblerTest,GisOutfallServiceImplTest,GisEmergencyPoolServiceImplTest,GisHydraulicFacilityServiceImplTest,GisPipelineNodeServiceImplTest,GisDeviceBindServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
git diff --check
```

当前仓库已知目标测试可能被既有抽象测试类编译问题阻塞；若复现，应记录失败原因，并至少保证主代码编译和可运行的新增单元测试通过。

## 验收口径

- 相关接口响应保留原有关联 ID 字段。
- 相关接口响应新增对应业务对象字段，字段内容来自实际 VO，而不是固定摘要对象。
- 分页、列表、详情三个返回路径口径一致。
- 设备绑定 `target` 能根据 `targetType` 返回对应业务对象。
- 嵌套对象不递归补全关联对象。
- 空 ID、失效 ID 不导致接口失败。
- 主查询分页总数不因补全逻辑变化。
