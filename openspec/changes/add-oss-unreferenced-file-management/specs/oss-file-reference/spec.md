## ADDED Requirements

### Requirement: 引用点集中登记

系统 SHALL 集中登记所有引用 `sys_oss.oss_id` 的业务表与列，并对逻辑删除表显式声明删除标志列。

#### Scenario: 登记表包含全部已知引用点

- **WHEN** 读取引用点注册表
- **THEN** 包含 `gis_attachment.oss_id`、`gis_attachment.thumbnail_oss_id`、`gis_layer.oss_id`、`sys_user.avatar`
- **AND** `gis_attachment`、`sys_user` 的引用点声明了 `deleteColumn = del_flag`

#### Scenario: 新增引用未登记被测试拦截

- **WHEN** 业务代码新增了保存 `oss_id` 的列但未在注册表登记
- **THEN** 引用点契约测试失败并提示补充登记

### Requirement: 无引用判定

系统 SHALL 基于业务表实时反查判定某 `oss_id` 是否被引用；逻辑删除业务表仅统计 `del_flag` 为正常的记录。

#### Scenario: 无任何业务引用

- **WHEN** 某 `oss_id` 不在任何引用表中（或仅在已逻辑删除的记录中）
- **THEN** 判定该 `oss_id` 为无引用

#### Scenario: 存在业务引用

- **WHEN** 某 `oss_id` 被 `gis_attachment.oss_id`、`gis_attachment.thumbnail_oss_id`、`gis_layer.oss_id`、`sys_user.avatar` 中任一处引用
- **THEN** 判定该 `oss_id` 为已引用
- **AND** 返回引用来源（引用点编码与条数）

#### Scenario: 弱绑定字段不参与判定

- **WHEN** 某 `oss_id` 的 `ext1.refId` / `ext1.refType` 非空但无任何业务表引用
- **THEN** 仍判定为无引用

### Requirement: 文件管理引用状态查询

系统文件管理 SHALL 支持按引用状态筛选文件列表，并可仅查询无引用文件。

#### Scenario: 筛选无引用文件

- **WHEN** 以 `refStatus = UNREFERENCED` 请求文件列表
- **THEN** 仅返回无引用的 `oss_id` 记录，支持分页与按归属服务、创建时间过滤

#### Scenario: 默认返回全部

- **WHEN** 未传 `refStatus`
- **THEN** 返回全部文件，行为与现状一致

### Requirement: 引用来源展示

系统 SHALL 为已引用的 `oss_id` 返回引用来源，包含引用点名称与引用条数，并在可解析时附带引用记录摘要。

#### Scenario: 查询单个文件的引用来源

- **WHEN** 请求某已引用 `ossId` 的引用来源
- **THEN** 返回引用点列表，每项包含引用点编码、展示名与引用条数
- **AND** 在可解析时附带引用记录摘要（如附件文件名、用户昵称）

#### Scenario: 无引用文件的来源为空

- **WHEN** 请求某无引用 `ossId` 的引用来源
- **THEN** 返回空列表，不返回任何引用点

#### Scenario: 列表附带来源摘要

- **WHEN** 以 `refStatus=REFERENCED` 请求文件列表
- **THEN** 每条已引用文件附带引用点与引用条数
- **AND** 引用条数按文件批量查询，不产生逐文件查询

### Requirement: 删除保护

删除 OSS 文件时，系统 SHALL 校验引用；存在业务引用时拒绝删除并返回引用来源。

#### Scenario: 删除在用文件被拒绝

- **WHEN** 以 `isValid = true` 删除一个仍被业务引用的 `oss_id`
- **THEN** 抛出业务异常，消息包含引用来源与条数
- **AND** 存储与 `sys_oss` 记录均不被删除

#### Scenario: 删除无引用文件成功

- **WHEN** 以 `isValid = true` 删除一个无引用的 `oss_id`
- **THEN** 删除对象存储中的实际文件并删除 `sys_oss` 记录

#### Scenario: 内部级联清理跳过校验

- **WHEN** 业务删除流程先移除业务记录、再以 `isValid = true` 清理关联 OSS（此时业务引用已不存在）
- **THEN** 校验通过并正常清理，不破坏现有级联删除链路

## MODIFIED Requirements

无。
