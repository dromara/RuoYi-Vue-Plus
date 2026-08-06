# GIS 附件业务对象双标识解析设计

**日期：** 2026-08-06

## 背景

`GisAttachmentBizResolver.resolve(String bizType, String bizId)` 当前对企业、排口、应急池、河道、水利设施、管网、管网节点、监测设备和标注点仅支持业务编码，对管网运维记录仅支持主键。调用方使用业务对象主键作为 `bizId` 时，前九类业务会被误当作编码查询并返回“业务对象不存在或无权访问”。

附件关联标识需要兼容业务编码和数据库主键，同时不能破坏已经保存的编码型 `bizId`，尤其是纯数字业务编码。

## 目标

- 保持 `resolve(String bizType, String bizId)` 公开签名不变。
- 保持 `gis_attachment.biz_id` 字段和现有接口契约不变。
- 企业等九类带业务编码的对象同时支持按编码和主键解析。
- 保留现有数据权限及标注可见范围校验。
- 保持现有异常消息和附件上下文语义兼容。

## 非目标

- 不新增 `idType`、`bizIdType` 等请求参数。
- 不统一改写存量附件的 `bizId`。
- 不为没有业务编码字段的管网运维记录新增编码。
- 不重构各 GIS 业务 Service 或 Mapper 的查询体系。

## 解析规则

### 带业务编码的九类对象

以下业务类型采用“编码优先、主键兜底”：

- `ENTERPRISE`
- `OUTFALL`
- `EMERGENCY_POOL`
- `RIVER`
- `HYDRAULIC_FACILITY`
- `PIPELINE`
- `PIPELINE_NODE`
- `MONITOR_DEVICE`
- `MARKER`

解析流程：

1. 使用现有查询 BO 的编码字段调用对应 Service 的 `queryList`。
2. 编码查询命中时直接返回第一条可访问对象，不再尝试主键查询。
3. 编码查询未命中且 `bizId` 可无损解析为 `Long` 时，调用对应 Service 的 `queryById`。
4. 编码和主键均未命中，或非数字编码未命中时，抛出 `ServiceException("业务对象不存在或无权访问")`。

编码优先可以保证纯数字业务编码仍按原有语义解析。主键查询复用现有 Service，继续经过 Mapper 数据权限；`MARKER` 还会继续经过 `GisMarkerServiceImpl.queryById` 的标注可见范围校验。

### 管网运维记录

`OPERATION_RECORD` 没有独立业务编码字段，继续按 `Long` 主键解析。非数字值仍抛出 `ServiceException("业务标识不正确")`，对象不存在或无权访问仍抛出 `ServiceException("业务对象不存在或无权访问")`。

## 返回上下文

解析成功后，`GisAttachmentBizContext.bizId` 保留调用方传入的原始文本，不转换为业务编码或主键。这样附件新增、查询、下载和删除流程仍使用附件表中实际保存的关联值，不产生隐式标识迁移。

业务名称、经纬度等上下文字段继续取自最终解析得到的 VO；只有标注点返回经纬度，其他业务类型保持现状。

## 实现范围

主要修改：

- `GisAttachmentBizResolver`：为九类编码解析增加主键兜底，并抽取只服务于该规则的内部辅助逻辑。
- `GisAttachmentBizResolverTest`：增加双标识解析和优先级回归测试。

不修改附件 Controller、`GisAttachmentServiceImpl`、数据库脚本及前端调用，因为它们继续传递字符串形式的 `bizId`。

## 错误处理

- `bizType` 非法：`附件业务类型不正确`。
- `bizId` 为空白：`业务标识不能为空`。
- 带编码业务的非数字编码未命中：`业务对象不存在或无权访问`。
- 带编码业务的数字值按编码和主键均未命中：`业务对象不存在或无权访问`。
- 运维记录传入非数字值：`业务标识不正确`。

不暴露“对象不存在”和“无权访问”的差异，避免泄露业务对象存在性。

## 测试策略

按测试驱动方式补充以下行为：

1. 业务编码命中时保持现有结果。
2. 编码未命中且 `bizId` 为合法主键时，通过 `queryById` 解析成功。
3. 纯数字编码命中时不调用 `queryById`，证明编码优先。
4. 非数字编码未命中时不调用 `queryById`。
5. 数字值按编码和主键均未命中时返回统一异常。
6. 标注点按主键解析时仍返回经纬度，并依赖现有 Service 可见范围结果。
7. 运维记录原有主键解析和异常语义保持不变。

完成后运行 `GisAttachmentBizResolverTest`，并执行 GIS 模块相关附件测试与编译检查。
