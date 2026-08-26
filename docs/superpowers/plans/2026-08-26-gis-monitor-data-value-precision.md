# 监测数据分钟/小时/日均值最多保留两位小数 实现计划

**Goal:** 监测数据按 `MINUTE/HOUR/DAY` 查询时，返回的指标值最多保留 2 位小数（四舍五入、去尾随零），非数值原样返回。

**Architecture:** 在服务层统一规整：`GisMonitorDataTimeAggregationSupport.formatMetricValue` 作为唯一精度收口点；历史趋势查询（TDengine 原始/聚合结果）与最新指标查询（Java 聚合/原始 latest）在返回前统一调用。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、Mockito/JUnit 5（`@Tag("dev")`）、Maven。

## Global Constraints

- 项目使用 JDK 25，Maven 测试必须使用 JDK 25（当前环境 `java -version` 为 OpenJDK 25.0.3）。
- 所有生产类与方法必须有 JavaDoc，类注释带 `@author Liu Hao`。
- Git 提交信息描述必须使用中文。
- GIS 设计变更记录到 `docs/superpowers/GIS-DESIGN-CHANGES.md`，阶段台账更新到 `docs/superpowers/gis-phase3/README.md`，复盘追加到 `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`。
- 设计依据：`docs/superpowers/specs/2026-08-26-gis-monitor-data-value-precision-design.md`。

---

### Task 1: 聚合辅助类精度收口

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisMonitorDataTimeAggregationSupport.java`

- [x] **Step 1: 新增 `formatMetricValue` 公共方法**

空值原样返回；数值用 `BigDecimal.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()` 规整；解析失败原样返回。

- [x] **Step 2: `formatAverage` 复用 `formatMetricValue`**

`String.format("%.6f", sum / count)` 中间结果交给 `formatMetricValue` 收敛到 2 位小数。

### Task 2: 历史趋势查询接入规整

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryServiceImpl.java`

- [x] **Step 1: `MINUTE` 分支规整**

`queryDeviceHistory` 的 `MINUTE` 分支在 `fillDevice/fillEnterprise` 前对 `rows` 统一调用规整。

- [x] **Step 2: `HOUR/DAY` 分支规整**

`queryDeviceAverage` 返回的 `averages` 先规整再 `GisMonitorDataTimeAggregationSupport.page` 分页。

### Task 3: 最新指标查询接入规整

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataLatestServiceImpl.java`

- [x] **Step 1: `MINUTE` 分支规整**

`queryDeviceLatest` 的 `MINUTE` 分支组装响应后统一规整 `metricValue`；`queryDevicesLatest` 复用同一路径天然覆盖。

- [x] **Step 2: `HOUR/DAY` 分支确认**

平均值已由 Task 1 的 `formatAverage` 收敛，无需额外改动。

### Task 4: 测试补充与验证

**Files:**
- Add: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/support/GisMonitorDataTimeAggregationSupportTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java`

- [x] **Step 1: 新增辅助类单测**

覆盖四舍五入（`7.126→7.13`、`7.125→7.13`）、尾随零收敛（`7.00→7`、`8.0625→8.06`）、空值和非法数值原样返回。

- [x] **Step 2: 扩展服务测试**

新增历史趋势 `MINUTE` 规整（`7.126→7.13`、`8`、`正常`）、历史趋势 `HOUR` 聚合规整（`8.0625→8.06`、`9.0→9`）、最新 `MINUTE` 规整（`7.126→7.13`）、最新 `HOUR` 平均值规整（`8.0625→8.06`）。

- [x] **Step 3: 运行聚焦测试与编译**

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dgroups=local,dev -Dtest=GisMonitorDataQueryServiceImplTest,GisMonitorDataTimeAggregationSupportTest test
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=true compile
git diff --check
```

结果：查询服务测试 21 个、辅助类测试 2 个全部通过；关联 TDengine/策略回归通过；`GisPhase3ControllerPolicyTest` 仅存在仓库已知的控制指令基线错误（`GisControlCommandController.progress` 缺失，与本次改动无关）；主代码编译与 `git diff --check` 通过。

### Task 5: 文档与台账更新

**Files:**
- Add: `docs/superpowers/specs/2026-08-26-gis-monitor-data-value-precision-design.md`
- Add: `docs/superpowers/plans/2026-08-26-gis-monitor-data-value-precision.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

- [ ] **Step 1: 全局变更记录**

追加 `GIS-CHANGE-0172`：监测数据 `MINUTE/HOUR/DAY` 查询指标值最多保留 2 位小数，服务层统一规整。

- [ ] **Step 2: 阶段台账与复盘**

三期任务台账新增一行；复盘文档四段式记录“平均值精度口径分散在 TDengine SQL 聚合与 Java 聚合两处，需统一收口”。

- [ ] **Step 3: SKILL.md 当前进度**

在“当前进度”章节顶部补录一句话结论（编号 0172）。

### Task 6: 提交（如需）

- [ ] 按仓库中文提交规范提交 `feat(gis): 监测数据分钟/小时/日均值最多保留两位小数`。
