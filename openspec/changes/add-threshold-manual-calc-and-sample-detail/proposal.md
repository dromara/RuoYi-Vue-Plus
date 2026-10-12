## Why

阈值核查页当前只能在 30 天滚动窗口上被动等待自动重算，运维在排查数据质量或验证算法口径时无法用指定日期范围复算；同时现有有效性判定只剔除了 COD 贴底值与电导率 0 值，未按业务口径剔除「电导率低于 100」的低值样本，也没有任何地方能回答「本次阈值到底用了哪些样本」。这三点直接阻碍了阈值结果的可解释性与可核查性。

## What Changes

- 阈值核查页新增**手动计算**入口：用户指定设备范围、指标与日期范围，后端按该窗口即时复算阈值并落库；自动计算的 30 天滚动窗口与冻结周期逻辑保持不变。
- 自动计算与手动计算统一引入**异常值剔除**口径：电导率低于 100、COD 低于 0.1 的样本不纳入阈值统计；剔除下界按指标参数化，可通过现有算法口径参数配置调整。
- 新增`gis_water_quality_threshold_sample`表，记录每次计算窗口内的候选采样点及其参与标记与剔除原因，使「按阈值查看本次有效样本」成为可查询能力。
- 阈值主表新增计算方式标识（自动/手动），前端列表与详情可区分两种来源。
- 前端阈值核查页新增手动计算弹窗、计算方式列与有效样本查看入口（含有效样本明细表）。

## Capabilities

### New Capabilities

- `water-quality-threshold-sample-detail`: 阈值计算样本明细的落库与查询——记录窗口内候选采样点的值、时间、是否参与计算与剔除原因，并支持按阈值记录查看参与计算的有效样本。

### Modified Capabilities

- `water-quality-adaptive-threshold`: 在既有自动派生能力上新增手动指定日期范围复算、按指标剔除异常低值样本、记录本次计算样本明细三项要求；自动计算窗口与冻结周期语义保持不变。

## Impact

- 后端（`ruoyi-modules/ruoyi-gis`，包 `org.dromara.gis`）：
  - `GisWaterQualityThresholdCalculator` 与阈值计算链路新增剔除下界判定，并返回可落库的样本明细。
  - `GisWaterQualityAlgorithmParams` 新增按指标的剔除下界参数键与默认值（COD=0.1、电导率=100）。
  - `IGisWaterQualityThresholdService` / `GisWaterQualityThresholdServiceImpl` / `GisWaterQualityThresholdController` 新增手动计算接口与样本明细查询接口。
  - 新增实体、BO、VO、Mapper：阈值样本明细。
- 数据库：新增 `gis_water_quality_threshold_sample` 表；扩展 `gis_water_quality_threshold` 新增计算方式列；新增幂等增量脚本 `script/sql/update/`。
- 前端（`nanda-gis-web`）：阈值核查页新增手动计算弹窗与有效样本明细查看；新增/调整 `src/api/gis/water-quality-threshold` 接口与类型。
- 字典/权限：新增手动计算与样本明细的权限码；计算方式字段如需字典展示则新增字典取值。
- 兼容性：自动计算行为除剔除口径收紧外保持不变；已落库的存量阈值记录不回溯重算，待下次到期或手动计算时按新口径产出。
