# 接入配置关联响应精简设计

## 背景

监测设备和设备上报记录响应目前通过 `accessConfig` 返回完整的 `GisDeviceAccessConfigVo`。前端实际只使用 `configName` 做展示，完整对象中的认证配置、地址、重试参数和运行状态等字段没有展示需求，也不应随关联查询暴露。

## 目标

- 监测设备和设备上报记录响应保留 `accessConfigId`，新增 `accessConfigName`。
- 移除上述关联响应中的 `accessConfig` 嵌套对象，避免返回无用和敏感字段。
- 接入配置管理自身的列表、详情、编辑接口继续返回完整 `GisDeviceAccessConfigVo`，不改变配置管理能力。
- 服务内部协议解析、认证、留存策略等链路继续使用完整接入配置对象，不改变业务语义。

## 响应设计

`GisMonitorDeviceVo` 和 `GisDeviceRawDataVo` 的关联字段调整为：

```text
accessConfigId: Long
accessConfigName: String
```

查询服务仍按关联 ID 批量查询接入配置，但只构造 `configId -> configName` 映射并写入响应。配置不存在时 `accessConfigName` 保持为空，`accessConfigId` 保留原值，便于前端识别数据不完整情况。

## 前端兼容

设备管理、设备上报记录和监测数据展示统一读取 `accessConfigName`；名称为空时继续回退显示 `accessConfigId`。前端模型删除 `accessConfig?: GisDeviceAccessConfigVO`，接入配置管理页面继续使用独立的完整模型。

## 安全与兼容边界

- 不调整数据库字段和接入配置管理 API。
- 不调整协议适配器、缓存服务和写入服务的完整 VO 使用。
- 只收窄监测设备、设备上报记录及其前端展示响应，减少响应体和认证配置泄露面。
- 保留 `accessConfigId`，避免已有筛选、编辑回显和关联查询失去主键。

## 测试验收

- 后端服务测试断言设备和 raw 响应填充 `accessConfigName`，且不再填充 `accessConfig`。
- 前端 schema 测试断言模型声明 `accessConfigName`，页面读取该字段，不再读取 `accessConfig.configName`。
- 运行后端聚焦测试、GIS 主代码编译、前端聚焦 Vitest、触达路径 ESLint/typecheck 和双仓库 `git diff --check`。

@author Liu Hao
