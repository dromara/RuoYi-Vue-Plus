## 1. 测试约束（先行）

- [x] 1.1 扩展 `GisMqttDeviceControlAdapterTest`：`{param.*}` 数值渲染为裸数字、字符串自带引号与转义、含引号/反斜杠的输入无法逃逸 JSON 结构、缺失参数渲染为 `null`、既有三占位符语义不变
- [x] 1.2 扩展 `FboxJsonMqttProtocolAdapterTest`：写值报文（无 `remote_*`）通过；含两个 `remote_*` 仍拒绝；`{"remote_open":0}` 仍拒绝；既有开关报文行为不变
- [x] 1.3 扩展 `GisDeviceControlActionParameterValidatorTest`：`maximum`/`minimum` 越界拒绝、`integer` 拒绝 `"5"` 与 `5.5`、合法值通过、未声明关键字（`pattern`/`enum`）被忽略
- [x] 1.4 新增前端契约测试：执行弹窗按 `parameter_schema` 渲染数字输入并应用 min/max、提交组装 `actionParams`、无 schema 不显示参数区、schema 异常回退 JSON

## 2. 后端：模板参数插值

- [x] 2.1 `GisMqttDeviceControlAdapter` 新增 `{param.<name>}` 渲染：解析 `actionParams` 为 `Map`，按 JSON 字面量语义替换（字符串经 `jsonMapper.writeValueAsString`、数值/布尔原样、对象/数组序列化、缺失为 `null`）
- [x] 2.2 `replaceVariables` 保持既有 `{deviceCode}`/`{uuid}`/`{timestamp}` 先序替换，`{param.*}` 后置替换，确保既有模板零回归
- [x] 2.3 `actionParams` 为空或非法 JSON 时按空参数集处理（不抛异常），保证无参数动作的既有行为不变

## 3. 后端：FBOX 写值报文支持

- [x] 3.1 `FboxJsonMqttProtocolAdapter#buildCommand` 改为条件校验：无 `remote_*` 字段时跳过 `remote` 动作校验，存在时保持原严格规则（恰好一个且值为 1）
- [x] 3.2 校验错误信息保持可读，仍明确指向「remote 动作字段」规则

## 4. 后端：Schema 类型与范围校验

- [x] 4.1 `GisDeviceControlActionParameterValidator` 增加 `type` 校验（`string`/`integer`/`number`/`boolean`/`object`/`array`），`integer` 拒绝小数
- [x] 4.2 增加 `minimum`/`maximum` 数值区间校验，仅对数值型生效，对非数值声明忽略
- [x] 4.3 未声明关键字（`pattern`/`enum`/`oneOf` 等）一律忽略，不引入第三方 schema 库
- [x] 4.4 错误信息包含参数名与失败原因，便于运维定位

## 5. 数据：动作配置与执行指令

- [x] 5.1 新增增量脚本 `script/sql/update/2026-09-22-gis-pump-delayed-stop-control.sql`，写入 `PUMP_SET_DELAYED_STOP` 动作配置（作用域 `PUMP_STATION` + FBOX 接入配置 + `FLEXEM`/`FBOX_PUMP`，适配器 `FBOX_JSON`，`state_confirmation_required='1'`，`parameter_schema` 为 integer/0–120/required/additionalProperties=false，`request_template` 使用 `{param.delayed_pump_stop_time}` 并显式声明 `flexem_message_id`/`flexem_timestamp`）
- [x] 5.2 同一增量脚本写入两台存量水泵设备（`SN1787118957`、`SN1787124341`）对应的执行指令，`auth_status='PASSED'`；**不改 `gis.sql`**——该文件按既有惯例（`GIS-CHANGE-0129`）只承载表结构、字典与菜单，FBOX 业务种子数据（设备、指标、动作）一律落在增量脚本
- [x] 5.3 脚本幂等：动作配置按唯一键 `action_code`、执行指令按唯一键 `(device_id, action_code)` 使用 `on duplicate key update`，指标配置按 `(品牌, 型号, 来源字段)` 使用 `where not exists`，可在存量库重复执行；脚本内注释写明三处代码缺口的对应关系与 `{param.*}` 不加引号的约定
- [x] 5.4 确认无需新增字典项与菜单权限（复用既有 `gis_device_type`/`gis_device_model`/`FBOX_JSON` 取值与既有控制指令菜单权限）

## 6. 前端：执行弹窗参数表单

- [x] 6.1 `control-command-execute-modal.vue` 的「动作编码」改为动作配置选择器（`GisRelationSelector`，`target: 'deviceControlAction'`，`valueField: 'actionCode'`），选中行取 `parameterSchema`
- [x] 6.2 解析 `parameterSchema.properties`，用 `updateSchema` 动态注入参数控件（`integer`/`number` → `InputNumber` 带 min/max；`string` → `Input`；`boolean` → `Switch`），字段名加固定前缀避免与既有字段冲突
- [x] 6.3 提交时剥离前缀，把控件值组装为 `actionParams` JSON；数字与布尔保持原生类型
- [x] 6.4 三态区分解耦：动作**未声明** `parameterSchema` 时不显示参数区且提交不携带 `actionParams`；**声明了但无法可视化**（非法 JSON / 非 object / 嵌套对象等不支持类型）时回退 JSON 文本输入，不静默丢参、不阻断执行（初版把两态混为一谈，已在自查中修正）
- [x] 6.5 切换动作时清理上一动作残留的参数值，避免跨动作参数串写

## 7. 验证

- [x] 7.1 运行后端聚焦测试：`GisMqttDeviceControlAdapterTest`、`FboxJsonMqttProtocolAdapterTest`、`GisDeviceControlActionParameterValidatorTest`、控制指令服务既有回归（`GisControlCommandServiceFboxTest`、`GisControlCommandServiceExecuteTest`）全部通过（JDK 25）
- [x] 7.2 运行前端聚焦测试与改动路径 ESLint，确认无新增诊断
- [x] 7.3 逆向验证：故意破坏实现（移除 JSON 转义、恢复无条件 remote 校验、移除 min/max 校验、跳过参数组装）确认对应测试变红
- [x] 7.4 数据验证（**降级为静态契约**）：增量脚本因沙箱数据库不可达**未做真机幂等执行**；改用 `GisPumpDelayedStopControlSqlPolicyTest` 校验脚本内容（动作配置齐全、`{param.*}` 不加引号、`flexem_*` 显式声明、类型与范围、幂等语句齐备），4 项通过。真机两遍幂等验证待可达环境补做
- [ ] 7.5 运行期验证：对 `SN1787118957` 执行 `PUMP_SET_DELAYED_STOP`（`delayed_pump_stop_time=5`），确认下发报文含该字段、且执行状态可达 `SUCCESS`。**未完成**——本环境数据库（192.168.1.171:3306）与 MQTT broker 均不可达，无法执行增量脚本与真机下发；7.4 的幂等验证同样未完成，已改用 `GisPumpDelayedStopControlSqlPolicyTest` 做静态契约校验，需在可达环境补做
- [x] 7.6 `openspec validate add-pump-delayed-stop-control --strict` 与 `git diff --check` 通过

## 8. 文档与收尾

- [x] 8.1 回填本文件勾选状态，并如实记录与计划的偏差
- [x] 8.2 按规范登记 `docs/superpowers/GIS-DESIGN-CHANGES.md`（新增 GIS-CHANGE 编号）与 `docs/superpowers/gis-phase3/README.md`
- [x] 8.3 按规范复盘并追加 `GIS-INTEGRATION-PITFALLS.md`

## 9. 与计划的偏差（如实记录）

- **7.4 / 7.5 未完成真机验证**：沙箱环境无法连接开发库与 MQTT broker（`mysql` 与 MCP 数据库工具均连接失败），因此增量脚本未做「连续执行两遍、行数不变」的实机幂等验证，也未做真机下发。
  已用静态契约测试（`GisPumpDelayedStopControlSqlPolicyTest` 4 项）覆盖脚本内容正确性，但**不能替代真机幂等验证**。需在可达环境执行脚本两遍并观察行数、再对 `SN1787118957` 实测一次下发。
- **SQL 落点修正**：原计划写「全量 `gis.sql` 增加动作配置与执行指令」，核查后改为**只写增量脚本**——`gis.sql` 按既有惯例（`GIS-CHANGE-0129`）只承载表结构、字典与菜单，FBOX 业务种子数据（设备、指标、动作）一律落在增量脚本。
- **指标判重改用来源字段**：「延迟关闭时间」指标按 `(device_brand, device_model, source_field)` 判重而非 `metric_code`，避免某环境指标编码与本次不同（例如页面上已手工建成 `PUMP_STOP_TIME`）时重复插入同一设备字段。
- **前端参数表单字段名前缀**：实现时用固定前缀 `param_` 隔离动作参数与弹窗自身字段，提交时剥离；切换动作时只清理上一动作的参数字段而不整体 `resetFields`，否则会把已选动作一起清掉。
