## 1. 测试约束（先行）

- [x] 1.1 扩展 `GisWaterQualityThresholdCalculatorTest`：COD 低于 0.1、电导率低于 100 的样本被剔除；剔除下界按参数取值变化；返回结果携带候选样本明细与剔除原因
- [x] 1.2 新增 `GisWaterQualityThresholdSampleDetailTest`：参与标记与剔除原因枚举的映射（无效值、超量程、低于剔除下界、贴底、超出众数区间、超出异常上界）逐一断言
- [x] 1.3 新增 `GisWaterQualityThresholdManualCalcTest`：日期范围校验、跨越上限拒绝、未指定设备时展开候选设备、手动计算写入 `calc_mode=MANUAL` 并推进 `next_calc_time`
- [x] 1.4 新增样本明细 SQL 契约测试：明细表建表语句含中文注释、字段齐全、索引与唯一键存在；阈值表加列使用守卫式迁移

## 2. 数据模型与算法参数

- [x] 2.1 `GisWaterQualityAlgorithmParams` 新增按指标参数键 `threshold_exclude_lower_bound`（默认 COD=0.1、电导率=100），以及全局参数 `manual_calc_max_devices`（默认 100）、`manual_calc_max_window_days`（默认 365）
- [x] 2.2 新增实体 `GisWaterQualityThresholdSample` 与 `del_flag` / 唯一键 `(threshold_id, sample_time)`
- [x] 2.3 阈值实体新增 `calcMode` 字段，并补 `GisWaterQualityThresholdCalcModeEnum`（AUTOMATIC / MANUAL）
- [x] 2.4 新增样本明细 Mapper（带设备/指标/时间/参与标记查询条件），阈值 Mapper 不变
- [x] 2.5 增量 SQL 脚本：新增明细表与阈值表 `calc_mode` 列，全部守卫式判重并带中文注释

## 3. 后端计算与业务

- [x] 3.1 `GisWaterQualitySampleDetail` 结果对象与剔除原因枚举落地，纯函数可测
- [x] 3.2 `GisWaterQualityThresholdCalculator` 统计前剔除低于下界的样本，并在结果中返回候选样本明细
- [x] 3.3 抽出统一计算链路 `calculateAndPersist(device, metric, windowStart, windowEnd, calcMode)`，自动路径窗口与冻结周期保持不变
- [x] 3.4 落库时写入 `calc_mode`，并覆盖写入该阈值记录的样本明细（先删后插）
- [x] 3.5 手动计算服务：入参校验、设备/指标展开、容量上限、返回成功/失败摘要
- [x] 3.6 样本明细分页查询服务：先做阈值数据权限校验，再按 `participable` 过滤

## 4. 接口与权限

- [x] 4.1 新增 `POST /gis/water-quality-threshold/manual-calculate` 接口与 `GisWaterQualityThresholdManualCalcBo`
- [x] 4.2 新增 `GET /gis/water-quality-threshold/{thresholdId}/samples` 分页接口
- [x] 4.3 新增权限码 `gis:waterQualityThreshold:manualCalc`、`gis:waterQualityThreshold:sample` 并写入 SQL/菜单脚本
- [x] 4.4 列表与详情 VO 补 `calcMode`，导出列同步

## 5. 前端

- [x] 5.1 新增/调整 `src/api/gis/water-quality-threshold` 接口与类型（手动计算、样本明细）
- [x] 5.2 阈值核查页新增「手动计算」弹窗：设备、指标、日期范围与校验
- [x] 5.3 列表新增「计算方式」列；详情新增计算方式展示
- [x] 5.4 详情弹窗新增「有效样本」查看入口与分页明细弹窗（仅有效样本/全部候选切换、剔除原因展示）
- [x] 5.5 补充前端聚焦测试（手动计算表单 schema、样本明细列契约）

## 6. 文档与验证

- [x] 6.1 更新 `docs/superpowers/GIS-DESIGN-CHANGES.md` 与阶段 README 台账
- [x] 6.2 更新 `.codex/skills/gis/SKILL.md` 当前进度与已知问题
- [x] 6.3 运行后端聚焦测试与前端聚焦测试，并记录结果
- [x] 6.4 运行 `openspec validate`，确认变更工件完整
