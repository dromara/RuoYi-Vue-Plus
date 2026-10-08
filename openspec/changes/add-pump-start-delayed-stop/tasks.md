## 1. 测试约束（先行）

- [x] 1.1 扩展 `GisMqttDeviceControlAdapterTest`：可选成员有值时按 JSON 字面量展开且与 `remote_open` 同报文；缺失时整段省略且不产生 `null`；值为 `0` 不被当作缺失；字符串值无法逃逸 JSON 结构
- [x] 1.2 保留既有 `{param.<名>}` 断言（缺失渲染为 `null`）不改，确保是增量语法而非语义变更
- [x] 1.3 新增 `GisPumpStartDelayedStopSqlPolicyTest`：模板占位符形态、Schema 可选整数下限 0 且无上限、不新增动作码/执行指令、脚本幂等
- [x] 1.4 扩展前端 `execute-param-schema.test.ts`：PUMP_START 形状的 Schema（可选整数、`minimum=0`、无 `maximum`）渲染为下界 0、无上界的非必填数字输入；留空不携带 `actionParams`；显式 `0` 保留；弹窗不硬编码动作

## 2. 后端：可选参数成员占位符

- [x] 2.1 `GisMqttDeviceControlAdapter` 的占位符模式扩展为 `{#param.<名>}` 与 `{param.<名>}` 二选一，单次遍历完成替换（避免渲染结果被二次替换）
- [x] 2.2 `{#param.<名>}` 有值展开为 `"<名>":<JSON字面量>,`；缺失或为 `null` 展开为空串；取值复用 `renderJsonLiteral`，转义规则与 `{param.*}` 完全一致
- [x] 2.3 既有 `{param.<名>}`/`{deviceCode}`/`{uuid}`/`{timestamp}` 行为零改动；无占位符模板仍走原样返回的快捷路径
- [x] 2.4 Javadoc 写明可选成员只能排在对象内其它成员之前（占位符自带尾随逗号）

## 3. 数据：扩展 PUMP_START 动作配置

- [x] 3.1 新增增量脚本 `script/sql/update/2026-10-08-gis-pump-start-delayed-stop.sql`：按唯一键 `action_code='PUMP_START'` 更新 `request_template`（引入 `{#param.delayed_pump_stop_time}`）与 `parameter_schema`（可选 `integer`、`minimum=0`、无 `maximum`、`additionalProperties=false`）
- [x] 3.2 不新增动作配置、不新增执行指令、不改表结构；脚本注释写明留空语义、`0` 语义归属与「不设上限」的风险提示
- [x] 3.3 确认无需新增字典项与菜单权限

## 4. 前端：执行指令弹窗链路

- [x] 4.1 核对 `control-command-execute-modal.vue` 与 `execute-param-schema.ts`：弹窗已是 Schema 驱动，`PUMP_START` 获得 Schema 后自动出现「延迟关闭时间（分钟）」数字输入，生产代码无需改动
- [x] 4.2 只在 `control-command/__tests__/execute-param-schema.test.ts` 补契约测试锁定 4.1 的行为
- [x] 4.3 不改大屏 `details.tsx`、`pump-start-confirm-modal.vue`、`pump-start-params.ts` 等其它页面

## 5. 验证

- [x] 5.1 后端聚焦测试：`GisMqttDeviceControlAdapterTest`、`GisPumpStartDelayedStopSqlPolicyTest` 及既有 `GisPumpDelayedStopControlSqlPolicyTest`、`FboxJsonMqttProtocolAdapterTest`、`GisDeviceControlActionParameterValidatorTest` 全部通过
- [x] 5.2 前端聚焦测试：`execute-param-schema.test.ts` 通过
- [x] 5.3 红绿逆向校验：让可选成员缺失分支改回输出 `null`、让 `buildActionParams` 丢弃 `0`，对应断言必须转红
- [x] 5.4 `ruoyi-gis` 全量测试与既有基线逐项比对，确认无新增失败：全量 1223 项 / 7 失败 + 1 错误；把本次生产代码改动临时回退后跑同 6 个失败类，结果同为 34 项 / 7 失败 + 1 错误，逐项一致
- [x] 5.5 gofmt/等价格式检查：`git diff --check` 无输出

## 6. 文档与台账

- [x] 6.1 本变更 openspec 提案（proposal / design / spec / tasks）
- [x] 6.2 `docs/superpowers/GIS-DESIGN-CHANGES.md` 新增 `GIS-CHANGE-0200`
- [x] 6.3 `docs/superpowers/gis-phase3/README.md` 台账补一行并链接本变更
- [x] 6.4 `.codex/skills/gis/SKILL.md` 更新「当前进度/已知问题」，`GIS-INTEGRATION-PITFALLS.md` 追加复盘（现象→根因→解决方案→相关文件）
