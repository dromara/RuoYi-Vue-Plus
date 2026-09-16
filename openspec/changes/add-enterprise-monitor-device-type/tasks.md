## 1. 测试约束（先行）

> 把 spec 的 Scenario 逐条翻成断言点，先写测试再改实现。

- [x] 1.1 新增 `GisPhase3SqlPolicyTest#everyDeviceTypeEnumHasMatchingDictionaryEntry`：遍历 `GisDeviceTypeEnum.values()`，断言每个取值的 `'<getInfo()>', '<getCode()>', 'gis_device_type'` 三元组出现在 `script/sql/gis.sql`（**断言前剥行注释**）
  - 对应 Scenario：枚举取值都在字典中有对应项
- [x] 1.2 新增 `GisPhase3SqlPolicyTest#enterpriseMonitorDeviceTypeIsDefinedInAllSqlScripts`：断言字典行同时出现在全量脚本与增量脚本；`where not exists` 判重存在
  - 对应 Scenario：字典加载企业监测设备 / 升级脚本幂等
- [x] 1.3 同一测试断言迁移语句形态：可执行文本中 `update gis_monitor_device` 恰好 1 处、含 `set device_type = 'ENTERPRISE_MONITOR'`、`where protocol_type = 'PMC'`、`device_type <> 'ENTERPRISE_MONITOR'`、且**不含** `'WATER_QUALITY'`
  - 对应 Scenario：迁移按协议判定而非设备清单 / 自建河道点位设备类型不受影响
- [x] 1.4 红检查（必须先做，否则断言可能假绿）：把 `gis.sql` 字典行整行注释掉、把迁移语句的判据换成 `= 'WATER_QUALITY'` 后跑测，**两个测试都必须失败**；恢复后必须全绿
- [x] 1.5 新增 `stripLineComments(String)` helper（按行砍掉 `--` 之后内容）放在测试类底部辅助方法区，供上述断言复用

## 2. 数据模型与种子数据

- [x] 2.1 `script/sql/gis.sql` 的 `gis_device_type` 段新增字典行：`dict_code = 1762520000000000109`（查 `sys_dict_data.dict_code` / `sys_dict_type.dict_id` / `script/sql/` 三处均未占用）、`dict_sort = 11`、`dict_label = '企业监测设备'`、`dict_value = 'ENTERPRISE_MONITOR'`
- [x] 2.2 新增 `script/sql/update/2026-09-16-gis-enterprise-monitor-device-type.sql`（增量脚本，**必须幂等**）：
  - `insert into sys_dict_data ... select ... from dual where not exists (...)` 写字典行
  - `update gis_monitor_device set device_type = 'ENTERPRISE_MONITOR' where protocol_type = 'PMC' and (device_type is null or device_type <> 'ENTERPRISE_MONITOR')` 迁移设备
  - 脚本头注释写明判据选协议的理由、幂等条件、以及「预警引擎不按 device_type 取设备」这一影响面核实结论

## 3. 后端实现

- [x] 3.1 `GisDeviceTypeEnum` 新增 `ENTERPRISE_MONITOR("ENTERPRISE_MONITOR", "企业监测设备")`（放在 `MICRO_WATER_QUALITY` 之后），带 JavaDoc 说明「外部平台批量接入的企业排口设备，与自建 `WATER_QUALITY` 独立」
- [x] 3.2 同步 `GisMonitorDeviceBo#deviceType` 的枚举值 JavaDoc，并补齐此前遗漏的 `ELECTRIC_CABINET`

## 4. 验证

- [x] 4.1 跑目标测试：`mvn -pl ruoyi-modules/ruoyi-gis -am test -Dmaven.test.skip=false -Dtest=GisPhase3SqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false` → 18 项 / 0 失败
- [x] 4.2 在 dev 库执行增量脚本两遍，核对：字典行 1 条、`protocol_type='PMC'` 且 `device_type='ENTERPRISE_MONITOR'` 49 台、`protocol_type='HTTP'` 的 `WATER_QUALITY` 12 台、**第二遍 `update` 影响 0 行**
- [x] 4.3 跑全量回归 `mvn -pl ruoyi-modules/ruoyi-gis -am test -Dmaven.test.skip=false`，**比对既有失败基线（不要要求全绿）**：基线为 `GisDeptParkFieldPolicyTest`×2、`GisPipelineExcelImportPolicyTest`×2、`GisMqttCommentPolicyTest`×1、`GisRelationObjectVoPolicyTest`×1、`GisControlReplyRuleEvaluatorTest`×1 失败 + `GisPhase3ControllerPolicyTest` 1 错误（共 7 失败 + 1 错误）→ 实测逐类一致
- [x] 4.4 `openspec validate add-enterprise-monitor-device-type --strict` 输出 `is valid`；`openspec validate --all --strict` 确认没弄坏别的变更
- [x] 4.5 `git add -N openspec/changes/add-enterprise-monitor-device-type && git diff --check && git reset -q <路径>`（`git diff --check` 对未跟踪文件无效，必须先 `add -N`）

## 5. 运维交接

- [x] 5.1 删除 Redis `sys_dict` 的 `gis_device_type` 字段使字典缓存失效（该 hash 永不过期、按需加载）；前端整页刷新（pinia `useDictStore` 另有一层缓存）
- [x] 5.2 明确告知：`GisDeviceTypeEnum` 是**编译期常量，需重启后端**（8081）设备保存校验才会接受新类型；字典项本身不需重启
- [x] 5.3 书面记录本次**有意保留的行为变化**：大屏「水质监测」面板与地图定位不再包含 49 台企业设备（用户确认不改，该文件含禁改区 `flyToPoint`）

## 实施偏差记录

| 项 | 计划 | 实际 | 原因 |
|---|---|---|---|
| 1.1 / 1.2 断言方式 | 直接对 SQL 原文 `contains` | 改为先 `stripLineComments()` 再断言 | 红检查发现：把字典行整行注释掉后 `contains` 仍命中注释文本、断言**假绿**。属预期外的自测缺陷，已连同测试补修（对应 design D6） |
| 4.1 首次运行 | 期望一次通过 | 首次 18/18 绿（未剥注释版）；红检查暴露假绿后修正，复跑仍 18/18 绿 | 同上 |
| 4.3 回归项数 | 基线约 1112 项 | 实测 1127 项 / 7 失败 + 1 错误（失败清单逐类一致） | 项数含本变更新增测试 2 项及此前会话新增测试；按基线规则**只比对失败清单** |
| 2.1 字典 ID | 计划取设备类型组内下一空位 | 取 `1762520000000000109` | 与计划一致；三处占用排查结果记入 design 的 Context 与 D4 |
| 现状澄清 | proposal 初稿写「49 台」 | 补充 `WATER_QUALITY` 实为 61 台的构成拆分（49 企业 + 12 自建点位） | 首次核查只数了 PMC，未拆出同类型里的自建点位；补进 Why 表格后「为什么必须独立类型」的论证才成立 |
