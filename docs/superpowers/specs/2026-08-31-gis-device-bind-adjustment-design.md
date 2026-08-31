# GIS 设备管理绑定关系调整设计

## 1. 目标

调整设备管理与设备绑定的职责边界，共三点：

1. **设备新增/修改移除绑定逻辑**：设备表单不再提供“位置类型”“安装位置”字段，设备与业务对象的绑定关系完全由设备绑定管理控制。
2. **设备详情返回多个绑定对象**：设备详情/列表响应由单值“当前绑定”改为绑定对象列表，每项包含绑定对象类型、绑定对象 ID、绑定对象名称。
3. **绑定状态改回启用时清空解绑时间**：设备绑定状态改为启用（`bindStatus=true`）后，`unbind_time` 必须被置空。

涉及后端 `ruoyi-gis` 与前端 `nanda-gis-web`，不修改数据库表结构、菜单权限和字典。

## 2. 现状与问题

### 2.1 设备新增/修改耦合绑定（问题 1）

- `GisMonitorDeviceBo` 携带可选字段 `bindTargetType`/`bindTargetId`，`GisMonitorDeviceServiceImpl.insertByBo/updateByBo` 通过 `validOptionalBind` 校验并调用 `syncOptionalDeviceBind` 同步“当前启用绑定”（无则新增、变化则按原 `bindId` 更新）。
- 前端设备表单提供“位置类型”“安装位置”两个字段，形成设备管理与设备绑定管理两个入口同时写绑定关系，职责交叉。

### 2.2 设备响应只有单值绑定（问题 2）

- `GisMonitorDeviceVo` 只有 `currentBindId`/`bindTargetType`/`bindTargetId`/`bindTargetName` 单值字段；`enrichCurrentBinds` 按绑定时间倒序只取每个设备**第一条**启用绑定。
- 实际业务中一台设备可同时启用绑定多个业务对象，单值字段表达不了。

### 2.3 解绑时间无法清空（问题 3）

- `GisDeviceBindServiceImpl.updateStatus` 中 `unbindTime = 启用 ? null : now`，但随后走 MyBatis-Plus `updateById`；**`updateById` 默认忽略 null 字段**，启用时 `unbind_time` 根本不会被更新，历史解绑时间残留。

## 3. 方案

### 3.1 移除设备新增/修改的绑定逻辑

- `GisMonitorDeviceBo` 删除 `bindTargetType`/`bindTargetId` 字段。
- `GisMonitorDeviceServiceImpl` 删除 `validOptionalBind`、`syncOptionalDeviceBind` 及其调用；绑定关系的增删改全部收敛到设备绑定管理（`GisDeviceBindServiceImpl`）。
- 前端设备表单删除“位置类型”“安装位置”两个字段及其联动组件 `GisDeviceBindTargetSelector` 的引用。

### 3.2 设备响应返回绑定对象列表

- 新增 `GisDeviceBindTargetVo`：`targetType`（绑定对象类型）、`targetId`（绑定对象 ID）、`targetName`（绑定对象名称）、`targetCode`（绑定对象编码）。
- `GisMonitorDeviceVo` 删除单值 `currentBindId`/`bindTargetType`/`bindTargetId`/`bindTargetName`，新增 `@ExcelIgnore private List<GisDeviceBindTargetVo> bindTargets`。
- `enrichCurrentBinds` 改为：批量查询设备集合的**全部启用绑定**（`bindStatus=启用`，按 `bind_time`/`bind_id` 倒序），经 `GisRelationResponseAssembler.enrichDeviceBinds` 补全 `targetName` 与 `targetCode` 后按 `deviceId` 分组填入 `bindTargets`；无启用绑定时为空列表。
- `GisDeviceBindVo` 新增响应专用 `targetCode` 字段，由装配器 `targetCodeOf` 按目标 VO 类型解析（企业/河道/管网/排口/应急池/水利设施/节点各自的业务编码）。
- 前端：
  - 列表“安装位置”列改为 `bindTargets` 的 `targetName` 拼接（顿号分隔），无绑定时显示空。
  - 详情弹窗“安装位置”改为绑定对象列表展示，每项格式为 `名称(编码)`，多个用逗号分隔；编码为空时仅展示名称。
  - Excel 导出“当前绑定对象”单值列随单值字段删除，绑定关系导出由设备绑定管理承担。

### 3.3 绑定状态启用时清空解绑时间

- `GisDeviceBindServiceImpl.updateStatus` 改用 `LambdaUpdateWrapper` 显式 `set`：
  - 启用（`bindStatus=1`）：`set unbind_time = null`。
  - 解绑（`bindStatus=0`）：`set unbind_time = now`。
- 其余校验（绑定 ID 非空、状态合法、记录存在、启用时同设备同点位唯一）保持不变。

## 4. 兼容性与影响范围

- 数据库无表结构变更、无增量 SQL；`gis_device_bind`、`gis_monitor_device` 均不改表。
- 设备监控、监测写入链路按“启用绑定”读取绑定关系的逻辑不受影响（仍按 `bindStatus=启用` 过滤）。
- API 兼容性：设备新增/修改不再接收 `bindTargetType/bindTargetId`（字段删除）；设备查询响应移除单值绑定字段、新增 `bindTargets` 列表——属破坏性响应变更，前端同步调整。
- 历史已解绑绑定不返回到设备详情/列表（口径：只返回启用绑定，绑定历史在设备绑定管理页查看）。

## 5. 测试计划

### 后端（JDK 25 聚焦测试）

- `GisMonitorDeviceServiceImplTest`：
  - 删除可选绑定（`bindTargetType/bindTargetId`）相关用例。
  - 新增：多条启用绑定全部进入 `bindTargets`（按绑定时间倒序）；已解绑绑定不出现在 `bindTargets`；无绑定返回空列表。
- `GisDeviceBindServiceImplTest`：
  - 新增/调整：状态改为启用时更新语句显式置空 `unbind_time`；解绑时写入当前时间。

### 前端（聚焦 Vitest）

- `monitor-device-schema.test.ts`：表单不再包含“位置类型/安装位置”字段；列表安装位置列改为绑定对象名称拼接；详情字段调整。

## 6. 验收口径

- 设备新增/修改提交体不含绑定字段且后端不再写绑定关系；绑定关系只随设备绑定管理变化。
- 设备详情接口对绑定多个对象的设备返回全部启用绑定对象（类型/ID/名称）。
- 设备绑定管理把状态切回启用后，列表/详情中解绑时间为空。
