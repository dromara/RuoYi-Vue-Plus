# 设备上报记录精简设备响应设计

## 背景

设备上报记录响应中的 `device` 当前使用完整 `GisMonitorDeviceVo`，携带部门、品牌型号、接入配置、绑定对象、经纬度、地址和运维信息等字段。上报记录页面实际只展示设备编码和设备名称，而监测数据接口已经使用 `GisMonitorDeviceBriefVo` 返回精简设备信息。

## 目标

- 设备上报记录的 `device` 与监测数据的 `device` 使用同一个 `GisMonitorDeviceBriefVo` 响应类型。
- 精简设备对象只保留 `deviceId`、`deviceCode`、`deviceName`、`deviceType`、`healthStatus`、`lastCollectTime`。
- 保留设备上报记录顶层 `deviceId`，不调整查询条件、数据库结构和设备管理接口。
- 前端页面现有设备编码、设备名称展示保持不变。

## 实现设计

`GisDeviceRawDataVo.device` 类型从 `GisMonitorDeviceVo` 调整为 `GisMonitorDeviceBriefVo`。查询服务继续按设备 ID 批量查询完整设备 VO，随后统一调用 `GisMonitorDeviceBriefVo.from(...)` 转换并回填，避免额外数据库查询和重复定义精简模型。

前端 `GisDeviceRawDataVO.device` 复用监测数据模块已有的 `GisMonitorDeviceBriefVO`。本次不迁移共享类型文件，避免扩大变更范围；后续若更多接口复用该类型，可再独立收口公共设备模型位置。

## 兼容与边界

- 设备上报记录的列表和详情接口都会使用精简设备对象。
- 未识别设备或设备 ID 为空时，`device` 继续保持为空。
- 设备管理接口仍返回完整 `GisMonitorDeviceVo`，不受本次调整影响。
- `accessConfigId/accessConfigName`、协议、原始内容、解析状态和错误信息等上报记录字段不变。

## 测试验收

- 后端测试覆盖六个精简字段的转换，并确认响应对象不是完整设备 VO。
- 前端 schema 测试约束设备上报记录模型使用 `GisMonitorDeviceBriefVO`，不再导入完整 `GisMonitorDeviceVO`。
- 运行 JDK 25 后端聚焦/全量测试、Reactor 编译、前端聚焦 Vitest、修改路径 ESLint 和双仓库差异检查。

@author Liu Hao
