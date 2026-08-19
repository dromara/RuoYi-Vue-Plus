## 1. 测试约束

- [x] 1.1 扩展设备服务测试，先断言 `MICRO_WATER_QUALITY` 单值及多类型组合可通过校验
- [x] 1.2 扩展 SQL 契约测试，先断言全量和升级 SQL 均包含唯一的微水质仪字典值及幂等判重

## 2. 设备类型实现

- [x] 2.1 在 `GisDeviceTypeEnum` 新增 `MICRO_WATER_QUALITY=微水质仪`，并同步设备类型 JavaDoc
- [x] 2.2 在 `script/sql/gis.sql` 的 `gis_device_type` 字典中新增微水质仪初始化数据
- [x] 2.3 新增 `script/sql/update/2026-08-19-gis-micro-water-quality-device-type.sql`，幂等写入存量数据库字典

## 3. 验证

- [x] 3.1 运行 GIS 枚举契约、设备服务和 SQL 契约目标测试
- [x] 3.2 运行 `openspec validate add-micro-water-quality-device-type --strict` 和 `git diff --check`
