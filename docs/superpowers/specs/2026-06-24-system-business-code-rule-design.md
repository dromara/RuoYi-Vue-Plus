# 系统业务编码规则配置设计

## 背景

当前系统内各业务模块需要可配置的业务编号生成能力。编号规则应由系统管理统一维护，其他模块在新增业务数据时按业务类型获取编号，避免各模块各自实现随机码、日期、常量和流水号拼接逻辑。

本设计将业务编码规则作为系统公共能力建设，数据表使用 `sys_` 前缀，管理页面放在系统管理下。规则配置负责定义编码结构，正式取号接口负责按规则生成唯一编号并推进流水号状态。

## 目标

- 在系统管理下新增“业务编码规则配置”页面。
- 支持基础信息：业务类型、规则编码、规则名称、默认段间分隔符、是否新增显示、是否允许修改、使用状态。
- 支持编码段配置，页面默认显示编码一段，可新增和删除编码段。
- 每段支持随机码、常量、系统日期、业务对象字段、流水号五类段类型。
- 随机码段支持长度配置，且同一规则内最多只能配置一个随机码段。
- 常量段支持固定值配置。
- 系统日期段支持下拉选择日期格式。
- 业务对象字段段支持配置字段名，取号时从调用方传入字段 Map 中取值。
- 流水号段支持长度、起始值、步长、是否断号补偿配置。
- 支持编码示例预览，不推进流水号。
- 对其他模块开放正式取号 API，正式取号时推进流水号。
- 后端保证同一规则下流水号并发取号安全。

## 不在本轮范围

- 不为每个业务模块自动接入编号字段；本轮先提供公共规则配置和取号能力。
- 不实现复杂断号补偿池。第一版保留 `gap_fill_enabled` 配置字段，正式取号仍按单调递增推进；补偿池后续单独设计。
- 不实现按租户、部门、园区维度拆分编号规则。
- 不实现自定义脚本段、表达式段或外部服务取值段。
- 不实现对历史业务数据的编号回填。

## 推荐方案

采用“规则主表 + 段明细表 + 流水状态表”的系统公共能力方案。

### 数据模型

新增 `sys_business_code_rule`：

| 字段 | 说明 |
| --- | --- |
| `rule_id` | 规则ID |
| `business_type` | 业务类型，供业务模块取号使用，系统内唯一 |
| `rule_code` | 规则编码，系统内唯一 |
| `rule_name` | 规则名称 |
| `default_separator` | 默认段间分隔符，支持 `-`、`@`、`#`、`$`、`%`、`&`、`*` 等 |
| `show_on_add` | 是否新增显示 |
| `allow_edit` | 是否允许修改 |
| `status` | 使用状态，`0` 启用，`1` 禁用 |
| `remark` | 备注 |
| `create_dept/create_by/create_time/update_by/update_time/del_flag` | 通用审计字段 |

新增 `sys_business_code_segment`：

| 字段 | 说明 |
| --- | --- |
| `segment_id` | 段ID |
| `rule_id` | 规则ID |
| `segment_order` | 段序号，从 1 开始 |
| `segment_type` | 段类型：随机码、常量、系统日期、业务对象字段、流水号 |
| `cur_separator` | 当前段前分隔符；Java/API 字段为 `curSeparator`，数据库物理列为 `cur_separator`；为空时使用规则默认分隔符 |
| `random_length` | 随机码长度 |
| `constant_value` | 常量值 |
| `date_format` | 日期格式 |
| `field_key` | 业务对象字段名 |
| `sequence_length` | 流水号长度 |
| `sequence_start` | 流水号起始值 |
| `sequence_step` | 流水号步长 |
| `gap_fill_enabled` | 是否断号补偿 |

新增 `sys_business_code_sequence`：

| 字段 | 说明 |
| --- | --- |
| `sequence_id` | 流水状态ID |
| `rule_id` | 规则ID |
| `sequence_key` | 流水维度键，第一版使用规则ID固定键 |
| `current_value` | 当前流水值 |
| `update_time` | 更新时间 |

### 后端接口

管理接口放在 `ruoyi-modules/ruoyi-system`：

- `GET /system/business-code-rule/list`：分页查询规则。
- `POST /system/business-code-rule/export`：导出规则。
- `GET /system/business-code-rule/{ruleId}`：规则详情，包含编码段。
- `POST /system/business-code-rule`：新增规则和段。
- `PUT /system/business-code-rule`：修改规则和段。
- `PUT /system/business-code-rule/status`：修改启停状态。
- `DELETE /system/business-code-rule/{ruleIds}`：删除规则。
- `POST /system/business-code-rule/preview`：按草稿规则和字段值预览编码示例，不推进流水号。
- `POST /system/business-code-rule/generate`：按已保存业务类型正式生成编号，推进流水号。

权限码：

- `system:businessCodeRule:list`
- `system:businessCodeRule:query`
- `system:businessCodeRule:add`
- `system:businessCodeRule:edit`
- `system:businessCodeRule:remove`
- `system:businessCodeRule:export`
- `system:businessCodeRule:status`

### 对外服务接口

在 `ruoyi-api` 新增系统 API：

```java
package org.dromara.system.api;

import java.util.Map;

public interface BusinessCodeService {

    String previewCode(String businessType, Map<String, Object> fieldValues);

    String generateCode(String businessType, Map<String, Object> fieldValues);
}
```

`SysBusinessCodeRuleServiceImpl` 实现该接口，其他模块可通过注入 `BusinessCodeService` 获取编号。HTTP `generate` 接口用于前端或跨边界调用，服务接口用于后端模块内部调用。

## 编码生成规则

### 段拼接

后端按 `segment_order` 升序生成每个段值。第一段不添加前置分隔符；第二段开始使用段级 `curSeparator`，段级为空时使用规则 `default_separator`。

示例：规则默认分隔符为 `-`，段为常量 `GIS`、日期 `yyyyMMdd`、流水号 `0001`，结果为 `GIS-20260624-0001`。

### 随机码

随机码由大写字母和数字组成，长度来自 `random_length`。同一规则最多允许一个随机码段，新增和修改时后端强校验。

### 常量

常量段直接输出 `constant_value`。常量值不能为空。

### 系统日期

系统日期段使用服务器当前日期时间格式化，日期格式从后端允许列表中选择。第一版允许：

- `yyyyMMdd`
- `yyyy-MM-dd`
- `yyyyMM`
- `yyyy`
- `yyMMdd`
- `yyyyMMddHHmmss`

### 业务对象字段

业务对象字段段从调用方传入的 `fieldValues` 中读取 `field_key` 对应值。正式生成时字段缺失或值为空则返回业务异常，避免生成半截编号。

### 流水号

流水号段读取 `sys_business_code_sequence` 的当前值。若规则首次取号，则使用 `sequence_start` 作为第一笔流水值；后续每次正式取号按 `sequence_step` 增加。输出时按 `sequence_length` 左侧补零，超过长度时直接输出完整数字，不截断。

正式取号必须在事务内锁定当前规则的流水状态记录。第一版以数据库行锁或原子更新保证并发下不会生成重复流水号。

### 预览和正式取号

`preview` 接收规则基础信息、编码段和字段值，可用于新增、编辑弹窗中的草稿规则预览，不写入 `sys_business_code_sequence`。流水号段预览使用 `sequence_start` 或当前值加步长推导下一值，仅用于展示。

`generate` 会校验规则存在、状态启用、段配置完整，并推进流水状态。禁用规则不能正式取号。

## 前端页面

页面放在 `nanda-gis-web/apps/web-antd/src/views/system/business-code-rule`，菜单组件路径为 `system/business-code-rule/index`。

列表页字段：

- 业务类型
- 规则编码
- 规则名称
- 默认段间分隔符
- 是否新增显示
- 是否允许修改
- 使用状态
- 更新时间

弹窗表单分为基础信息和编码设置两块。编码设置默认展示“编码一段”，点击新增后展示“编码二段”，依次类推。每段选择类型后只展示对应配置项：

- 随机码：长度。
- 常量：设置值。
- 系统日期：显示格式下拉。
- 业务对象字段：字段名。
- 流水号：长度、起始值、步长、是否断号补偿。

页面提供“编码示例”区域，调用后端预览接口生成示例。新增未保存规则时，将当前表单中的基础信息和编码段作为草稿规则提交给预览接口；保存后仍使用同一预览接口，避免前端和后端生成逻辑分叉。

## 校验规则

- 业务类型不能为空，建议使用大写英文、数字和下划线。
- 业务类型不能为空且全局唯一。
- 规则编码不能为空且全局唯一。
- 规则名称不能为空。
- 默认分隔符必须是允许列表中的单字符。
- 每个规则至少保留一个编码段。
- 段序号必须连续，保存时后端按提交顺序重新归一化。
- 随机码段最多一个。
- 常量段常量值不能为空。
- 日期段格式必须在允许列表中。
- 业务对象字段段字段名不能为空。
- 流水号段长度、起始值、步长必须为正整数。

## 测试计划

后端目标测试：

- 新增和修改规则时保存主表与段明细。
- 规则编码唯一性校验。
- 随机码段最多一个校验。
- 每种段类型的生成结果。
- `preview` 不推进流水号。
- `generate` 推进流水号且按长度补零。
- 禁用规则不能正式取号。
- 业务对象字段缺失时返回业务异常。

前端目标测试：

- 默认展示一段编码设置。
- 点击新增后出现编码二段，删除后段序号重新展示。
- 选择不同段类型时展示对应字段。
- 多个随机码段时表单校验失败。
- 保存请求包含基础信息和段明细。
- 预览接口参数包含业务类型和字段值。

## 交付边界

本轮完成系统公共编号规则配置、管理页面、预览接口、正式取号接口和后端服务接口。各业务模块是否在新增时自动调用 `BusinessCodeService.generateCode(...)`，由后续业务接入任务逐个完成。
