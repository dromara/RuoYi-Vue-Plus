# 设备绑定删除功能设计

## 背景

设备绑定管理当前保留“绑定状态”开关，用户可以将绑定关系在启用和解除之间切换。现需增加“删除绑定”功能，语义与状态解除分开：状态解除保留历史记录，删除绑定移除绑定记录。

## 范围

- 后端 `ruoyi-gis` 增加 `DELETE /gis/device-bind/{bindIds}` 接口。
- 后端新增 `gis:device-bind:remove` 权限校验和删除审计日志。
- 后端服务层新增批量删除方法，删除前校验主键非空。
- 前端 `nanda-gis-web` 设备绑定 API 增加删除封装。
- 前端设备绑定列表增加批量删除和行内删除入口，按钮权限使用 `gis:device-bind:remove`。
- SQL 菜单初始化增加“设备绑定删除”权限。
- 更新测试，明确删除入口允许存在，且状态开关仍保留。

## 非范围

- 不移除现有绑定状态开关。
- 不把删除按钮实现为解除绑定。
- 不改变设备绑定查询、详情、新增、导入、导出和按设备/目标查询接口。
- 不新增编辑绑定功能。

## 后端设计

`GisDeviceBindController` 在新增接口之后增加标准删除接口：

- 路径：`DELETE /gis/device-bind/{bindIds}`
- 权限：`gis:device-bind:remove`
- 日志：`BusinessType.DELETE`
- 行为：删除传入 ID 对应的绑定记录。

`IGisDeviceBindService` 增加 `deleteWithValidByIds(Collection<Long> ids)`。`GisDeviceBindServiceImpl` 使用 mapper 批量删除，空 ID 集合抛出 `ServiceException("绑定ID不能为空")`。删除是记录删除，不写 `unbind_time`，不修改 `bind_status`。

删除审计记录沿用 `GisMonitorDeviceController` 等 GIS 控制器写法：删除前按 ID 查询 VO 列表，删除成功后逐条调用 `GisAuditLogService.recordChange`，`operationType` 使用 `GisChangeOperationTypeEnum.DELETE`，`beforeContent` 传删除前 VO，`afterContent` 传 `null`。

## 前端设计

`src/api/gis/device-bind/index.ts` 增加：

- `deviceBindRemove(bindIds: ID | ID[])`
- 实现调用 `alovaInstance.deleteWithMsg<void>(`${Api.root}/${bindIds}`)`

`src/views/gisControl/device-bind/index.vue` 增加：

- 批量删除按钮：读取 VXE 当前页和 reserve 选中行，确认后调用删除 API，清理选中并刷新。
- 行内删除按钮：位于操作列“详情”旁，使用 `Popconfirm` 二次确认。
- 权限码均为 `gis:device-bind:remove`。

设备绑定操作列宽度可从 `160` 调整到 `200`，仍保持紧凑。状态列继续使用 `ApiSwitch` 和 `deviceBindChangeStatus`。

## 数据和权限

`script/sql/gis.sql` 在设备绑定权限下增加：

- 菜单名：设备绑定删除
- 权限标识：`gis:device-bind:remove`
- 排序：位于状态和导入之间，后续导入、导出排序顺延

## 测试

后端：

- `GisDeviceBindServiceImplTest` 增加批量删除成功用例。
- `GisDeviceBindServiceImplTest` 增加空 ID 删除失败用例。
- 运行 GIS 目标测试。

前端：

- 更新 `action-column.test.ts` 中设备绑定断言，要求保留 `ApiSwitch` 和 `deviceBindChangeStatus`，同时允许 `deviceBindRemove` 与 `gis:device-bind:remove`。
- 增加断言覆盖页面存在批量删除或行内删除入口。
- 运行设备绑定相关单测和共享 action-column 单测。

## 验收标准

- 拥有 `gis:device-bind:remove` 权限的用户可以删除单条或多条设备绑定记录。
- 没有删除权限的用户看不到删除入口。
- 状态开关仍能启用或解除绑定，且不调用删除接口。
- 删除后列表刷新，被删除记录不再出现在设备绑定列表中。
