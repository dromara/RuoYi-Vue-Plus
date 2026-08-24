# 监测设备所属园区与数据权限兼容设计

## 背景

监测设备列表查询经过 `GisMonitorDeviceMapper` 的部门数据权限拦截，权限条件会向 SQL 追加 `dept_id` 过滤。当前代码中的 `GisMonitorDevice`、`GisMonitorDeviceBo`、`GisMonitorDeviceVo`、查询包装器以及前端设备表单均已使用 `deptId/deptName`，全量建库脚本 `script/sql/gis.sql` 也已定义 `gis_monitor_device.dept_id`。

问题出现在已部署数据库：既有增量脚本没有为历史 `gis_monitor_device` 表补充 `dept_id` 字段和索引，导致启用数据权限后查询设备列表时报数据库字段不存在。与此同时，设备列表虽可查询和编辑所属园区，但未展示园区名称。

## 目标

- 为已部署的 `gis_monitor_device` 表幂等补充 `dept_id` 字段及查询索引。
- 保持监测设备查询、新增、编辑、导入导出和部门数据权限统一使用 `deptId`。
- 设备列表增加“所属园区”列，展示后端已通过部门翻译返回的 `deptName`。
- 历史设备的园区字段保持可空，不进行不可靠的自动回填。
- 不覆盖当前工作区中与本需求无关的未提交修改。

## 方案比较

### 方案 A：只修改数据权限列名

将设备数据权限改为 `create_dept` 可暂时绕开缺列错误，但创建部门不等于设备所属园区，会改变业务隔离语义，并与其他 GIS 主数据的 `dept_id` 约定不一致，因此不采用。

### 方案 B：补充 `dept_id` 并使用 `create_dept` 回填

该方案可让历史数据立即拥有值，但无法证明创建部门就是设备实际所属园区，可能造成错误授权或错误隐藏，因此不采用。

### 方案 C：幂等补列，历史值保留为空

新增可空 `dept_id` 和索引，继续复用现有前后端园区字段；历史数据由业务人员后续编辑补齐。这一方案修复 SQL 根因，同时不制造错误归属，作为本次实施方案。

## 实现设计

### 数据库迁移

新增独立 MySQL 8 增量脚本，通过 `information_schema.columns` 判断 `dept_id` 是否存在，不存在时执行：

```sql
alter table gis_monitor_device
    add column dept_id bigint null comment '所属园区ID（部门ID）' after device_id;
```

再通过 `information_schema.statistics` 判断 `idx_gis_monitor_device_dept_id` 是否存在，不存在时增加普通索引。脚本必须可重复执行，不能修改或覆盖历史设备的园区值。

全量脚本已经包含字段和索引，本次只验证其契约，不重复调整表定义。

### 后端契约

现有后端结构保持不变：

- Entity、BO 和 VO 继续使用 `deptId`。
- VO 的 `deptName` 继续通过 `DEPT_ID_TO_NAME` 翻译。
- `buildQueryWrapper` 继续支持按 `deptId` 查询。
- Mapper 数据权限继续使用 `dept_id`，不降级为 `create_dept`。

设备列表补全当前绑定关系时会查询 `gis_device_bind`。该表只保存设备与业务对象的关系，不存在 `dept_id`，绑定查询本身也不参与园区数据权限。因此 `GisDeviceBindMapper` 直接继承 `BaseMapperPlus`，不得继承 `GisDeptDataPermissionMapper` 或为查询、更新入口声明 `dept_id` 数据权限。设备可见范围仍由设备主查询的 `GisMonitorDeviceMapper` 负责过滤。

新增 SQL 策略测试，约束全量 SQL 和本次增量 SQL都包含监测设备园区字段与索引，并约束增量脚本具备字段、索引存在性检查。

### 前端展示

监测设备查询栏和新增/编辑弹窗已经使用 `parkDeptTreeSelectSchema()`，无需重复新增控件。仅在设备列表列配置中增加：

- 字段：`deptName`
- 标题：`所属园区`
- 展示：复用 `_shared/park-dept` 的 `renderDeptName`，在名称为空时按共享规则回退展示

前端模型已有 `deptId/deptName`，无需修改 API 类型。更新监测设备 schema 测试，约束查询表单、弹窗表单和列表列均保留所属园区能力。

## 数据与权限边界

- 新增和编辑设备时，所属园区继续允许为空，保持当前接口兼容性。
- 历史设备不自动从 `create_dept`、安装位置或绑定对象推断园区。
- `dept_id` 为空的数据在不同数据权限范围下是否可见，继续遵循框架现有部门数据权限 SQL 语义，本次不额外放宽权限。
- 本次不新增部门接口、菜单权限或园区主数据。

## 异常处理与部署顺序

部署时应先执行数据库增量脚本，再发布依赖 `dept_id` 数据权限查询的后端版本。若后端已先发布，应先执行增量脚本恢复设备列表查询，无需回滚代码。

脚本执行后，历史记录的 `dept_id` 为空属于预期状态，不是迁移失败；后续可通过设备编辑页面逐步补齐真实园区。

## 测试与验收

- ✅ 已确认代码层 Entity、BO、VO、Mapper、Service 和前端模型已具备 `deptId/deptName`。
- ✅ 先新增失败的后端 SQL 契约测试，确认缺少增量脚本时按预期失败。
- ✅ 新增增量 SQL 后运行 JDK 25 聚焦测试，SQL 契约、三期 SQL 和权限隔离共 18 个通过。
- ✅ 先更新前端 schema 测试，确认列表缺少园区列时按预期失败。
- ✅ 修改前端列配置后运行聚焦 Vitest，监测设备 schema 8 个测试通过。
- ✅ 修改路径 ESLint 已通过；双仓库 `git diff --check` 在最终验收步骤执行。
- ✅ 已完成 GIS 集成复盘、技能进度和三期验收台账更新。

## 非目标

- 不批量猜测或回填历史设备园区。
- 不调整部门数据权限框架。
- 不修改设备绑定关系和安装位置业务逻辑，仅纠正绑定 Mapper 的数据权限边界。
- 不重构监测设备 CRUD 页面。

@author Liu Hao
