## 1. 测试约束

- [x] 1.1 新增「`GisDeviceTypeEnum` 取值 → 全量脚本 `gis_device_type` 字典行」的反查校验（断言前剥行注释）
- [x] 1.2 新增企业监测设备类型的全量/增量脚本断言，以及迁移语句的判据与幂等断言
- [x] 1.3 红检查：注释掉 `gis.sql` 字典行、去掉迁移语句的 `<>` 守卫后，两个测试均失败；恢复后全绿

## 2. 设备类型实现

- [x] 2.1 在 `GisDeviceTypeEnum` 新增 `ENTERPRISE_MONITOR`（企业监测设备）
- [x] 2.2 同步 `GisMonitorDeviceBo#deviceType` 的枚举值 JavaDoc（并补齐此前遗漏的 `ELECTRIC_CABINET`）
- [x] 2.3 在 `script/sql/gis.sql` 新增字典行（`dict_code = 1762520000000000109`，`dict_sort = 11`）
- [x] 2.4 新增 `script/sql/update/2026-09-16-gis-enterprise-monitor-device-type.sql`：幂等写入字典行 + 按 `protocol_type = 'PMC'` 迁移设备类型

## 3. 验证

- [x] 3.1 运行 `GisPhase3SqlPolicyTest` 目标测试
- [x] 3.2 对 dev 库执行增量脚本，核对字典行唯一、49 台 PMC 设备类型已迁移、重复执行影响 0 行
- [x] 3.3 运行 `ruoyi-gis` 模块回归，确认失败清单与既有基线一致（6 类 / 7 失败 + 1 错误，逐类一致）
- [x] 3.4 运行 `openspec validate add-enterprise-monitor-device-type --strict` 与 `git diff --check`
- [x] 3.5 清理 Redis `sys_dict` 的 `gis_device_type` 字段，使新字典项对运行中的应用生效

## 4. 偏差记录

- 3.2 实测：`ENTERPRISE_MONITOR` 49 台、`WATER_QUALITY` 剩 12 台（自建河道点位，`protocol_type='HTTP'`）。
- 3.2 幂等实测：第二次执行 `update` 影响 0 行，字典行仍为 1 条。
- 后端为 IDE 调试进程，`GisDeviceTypeEnum` 属于编译期常量，**需重启后端**后设备保存校验才会接受新类型；字典项无需重启（缓存已清）。

