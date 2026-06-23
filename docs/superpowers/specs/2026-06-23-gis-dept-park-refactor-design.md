# GIS 所属园区字段收口设计

## 背景

GIS 一期核心业务表已使用 `dept_id` 接入 RuoYi-Plus 部门数据权限，但页面和部分模型仍以“所属区域”表达业务归属，并保留 `region_name` 或 `region_id` 字段。用户确认本轮需要把 GIS 业务数据中的“所属区域”统一调整为“所属园区”，含义仍为部门 ID，字段名按最终口径继续使用 `deptId/dept_id`，不引入 `parkId`。

## 目标

- GIS 业务归属统一使用 `deptId/dept_id`，语义为“所属园区ID（部门ID）”。
- 前端 GIS 查询表单和新增/编辑表单将“所属区域”替换为“所属园区”部门下拉。
- 部门下拉参考新增用户表单的 `TreeSelect`，仅展示部门类别编码为 `region` 的部门，不展示其他类别的下级部门。
- 后端 Entity、BO、VO、查询条件、Excel 表头、地图摘要和 SQL 初始化脚本统一收口到 `deptId/dept_id`。
- 保持现有部门数据权限能力继续基于 `dept_id`，不新增企业授权表，不新增 `park_id` 字段。

## 非目标

- 不设计新的园区表或区域表。
- 不新增 `parkId/park_id` 字段。
- 不修改 GIS 前端地图展示目录 `gisControl/home` 或地图 API 前端目录。
- 不自动按旧 `region_name` 字符串匹配部门 ID；存量字符串映射需要人工迁移。
- 不改变 RuoYi 系统部门管理的部门类别模型。

## 后端设计

### 字段模型

9 类 GIS 核心业务对象和标注点的业务归属字段统一为 `deptId`，数据库列统一为 `dept_id`：

- 企业、河道、管网。
- 排口、应急池、水利设施、排水节点。
- 监测设备、设备绑定。
- 标注点、拓扑边等已使用部门归属的二期对象。

旧字段处理：

- 删除或停止使用 `regionName/region_name` 作为业务归属字段。
- 删除或停止使用监测设备 `regionId/region_id`。
- JavaDoc 和 Excel 表头中的“部门ID”调整为“所属园区ID（部门ID）”。

### 查询和数据权限

- 查询 BO 使用 `deptId` 过滤所属园区。
- Service 查询 wrapper 移除 `regionName` 和 `regionId` 条件，统一保留 `deptId` 条件。
- 现有 Mapper 数据权限注解继续使用 `dept_id`，因为业务归属字段和权限字段收口为同一列。
- 状态修改、删除、导入、导出继续复用已有受数据权限约束的服务链路。

### 展示字段

接口提交字段仍为 `deptId`。列表、详情、导出和地图摘要需要展示园区名称时，优先补充只读字段 `deptName`，由后端按部门 ID 批量翻译或由现有部门翻译能力填充。若某个路径暂未补充 `deptName`，允许先回退展示 `deptId`，但页面文案仍为“所属园区”。

### 地图和辅助接口

`GisMapFeatureAssembler`、`GisMapServiceImpl` 中原“所属区域”摘要统一改为“所属园区”。标注点搜索不再以 `regionName` 匹配，改为按标注名称、编号、描述、园区 ID 或园区名称匹配，具体实现以可获得字段为准。

## 前端设计

### 部门下拉

新增 GIS 共享园区部门树能力：

- 复用新增用户表单的 `TreeSelect` 交互、`fieldNames`、`treeNodeFilterProp` 和 `treeNodeLabelProp` 方式。
- 扩展系统用户部门树 API 封装，使 `getDeptTree` 可接收查询参数。
- GIS 页面请求部门树时传 `deptCategory: 'region'`，后端只返回类别编码匹配 `region` 的部门。
- 对返回树再做前端保护性过滤，只保留 `deptCategory === 'region'` 的节点，避免非园区部门被展示。
- 如果某个 `region` 部门的父节点不是 `region`，允许该部门作为多根树节点展示；非 `region` 子节点不展示。

### 页面替换范围

以下页面的查询表单、新增/编辑表单、列表列和详情项统一替换文案和字段：

- `enterprise`
- `river`
- `pipeline`
- `outfall`
- `emergency-pool`
- `hydraulic-facility`
- `pipeline-node`
- `monitor-device`
- `marker`

替换规则：

- 查询字段：`regionName` / `regionId` -> `deptId`。
- 新增/编辑字段：输入框或数字输入框 -> `TreeSelect`，提交 `deptId`。
- 列表展示：标题改为“所属园区”，优先展示 `deptName`，回退 `deptId`。
- 详情展示：标签改为“所属园区”，优先展示 `deptName`，回退 `deptId`。
- 前端类型文件移除 `regionName/regionId`，补充可选只读字段 `deptName`。

### 关联选择器

`GisRelationSelector` 资源配置中原区域检索和区域列展示需要同步调整：

- 不再构造 `regionName` 查询参数。
- 资源表格中的区域列改为“所属园区”，字段优先使用 `deptName`，回退 `deptId`。
- 搜索区如果保留园区筛选，应使用同一个园区部门树并提交 `deptId`。

## SQL 和迁移设计

### 初始化脚本

`script/sql/gis.sql` 调整：

- `dept_id` 字段注释统一为 `所属园区ID（部门ID）`。
- 删除 `region_name` 字段。
- 删除监测设备 `region_id` 字段和 `idx_gis_monitor_device_region_id` 索引。
- 保留或补齐 `dept_id` 索引，索引名继续使用 `idx_xxx_dept_id`。

### 存量数据迁移

已有库建议按下面策略迁移：

1. 已有 `dept_id` 原值直接保留。
2. 监测设备若历史 `region_id` 存的是部门 ID，可在 `dept_id` 为空时迁入 `dept_id`。
3. `region_name` 是字符串，不能可靠自动映射到部门 ID；如需迁移，应由运维按 `sys_dept.dept_name` 和 `dept_category='region'` 人工确认后执行。
4. 迁移完成后再删除旧 `region_name` / `region_id` 字段。

## 测试设计

后端：

- 更新服务单测，移除 `setRegionName` / `setRegionId`，改为 `setDeptId`。
- 更新地图摘要相关测试，断言“所属园区”。
- 更新权限策略测试，确认数据权限仍绑定 `dept_id`。
- 更新 SQL 策略测试，确认 GIS 业务表不再包含 `region_name` / `region_id` 归属字段。

前端：

- 新增或更新 GIS 共享部门下拉测试，确认请求参数包含 `deptCategory=region`，非 `region` 节点不会展示。
- 更新各页面 schema 测试，确认所属园区字段为 `deptId` 且使用 `TreeSelect`。
- 更新关联选择器测试，确认区域相关查询参数被移除或切换为 `deptId`。

验证命令按实现影响范围选择：

- 后端：`mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=... test`，以及 `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests=true compile`。
- 前端：`pnpm exec vitest run --dom apps/web-antd/src/views/gisControl/...`。
- 空白检查：后端和前端仓库分别执行 `git diff --check`。

## 风险和处理

- **旧字段删除影响导入模板**：导入表头同步改为“所属园区ID（部门ID）”，历史模板需要重新下载。
- **部门名称不唯一**：不按 `region_name` 自动迁移，避免误映射。
- **接口字段变化影响前端**：前后端同轮切换，前端不再提交 `regionName/regionId`。
- **数据权限回归风险**：字段名保持 `dept_id`，并保留权限策略测试作为防线。
