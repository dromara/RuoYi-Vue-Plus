# 设备指标历史数据记录开关实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为 GIS 设备指标配置增加默认开启的历史数据记录开关，并让统一监测写入链路在关闭时只保留最新指标，同时同步更新前端配置表单、列表和详情。

**Architecture:** 复用现有 `0=是、1=否` 状态语义，在 Entity/BO/VO 与 MySQL 表增加 `historyEnabled/history_enabled`。统一写入服务以该字段决定是否写入 TDengine，latest 更新改为不区分数据状态但继续按采集时间防乱序覆盖；前端继续使用原生 GIS 表单、VXE 列表和现有状态选项。

**Tech Stack:** JDK 25、Spring Boot、MyBatis-Plus、TDengine Taos Store、JUnit 5/AssertJ/Mockito、Vue 3、TypeScript、Vitest、pnpm。

## Global Constraints

- GIS 业务表使用 `gis_` 前缀，字段和表注释使用中文。
- GIS 后端代码位于 `ruoyi-modules/ruoyi-gis`，前端代码位于相邻仓库 `nanda-gis-web`。
- Java 保持中文 JavaDoc 与 `@author Liu Hao` 规范。
- 项目使用 JDK 25，Maven 测试使用 JDK 25。
- 前端使用 Vue 3 + antdv-next 原生表单和 VXE Grid，不回退旧 adapter。
- `history_enabled` 默认 `0`：`0` 记录历史，`1` 只保留最新。
- 关闭历史时不写 MySQL 历史表，也不改变 raw、latest、设备采集时间和预警链路。
- `NORMAL`、`EXCEEDED`、`ABNORMAL` 都可更新 latest；旧采集时间仍不能覆盖较新的 latest。
- GIS 增量 SQL 放在 `script/sql/update/`。

---

### Task 1: 指标配置模型、默认值与数据库字段

**Files:**
- Modify: `script/sql/gis.sql` 的 `gis_device_metric_config` 建表段
- Create: `script/sql/update/2026-08-21-gis-device-metric-history-retention.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisDeviceMetricConfig.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceMetricConfigBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceMetricConfigVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceMetricConfigServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceConfigServiceImplTest.java`

**Interfaces:**
- Consumes: 现有 BO 到 Entity MapStruct、`GisValidationSupport.validStatus` 和 SQL 策略测试。
- Produces: 三个配置模型的 `historyEnabled` 字段，默认 `"0"`，供写入服务和前端使用。

- [ ] **Step 1: Write the failing test**

在 SQL 策略测试增加：

```java
assertThat(block).contains("history_enabled char(1) not null default '0' comment '是否记录历史数据，0是，1否'");
```

在配置服务测试增加：未传 `historyEnabled` 时断言插入 Entity 为 `"0"`；传入 `"2"` 时断言抛出“通用状态值不合法”。

- [ ] **Step 2: Run test to verify it fails**

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) PATH="$JAVA_HOME/bin:$PATH" mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisPhase3SqlPolicyTest,GisDeviceConfigServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 新增断言因字段、默认值和校验尚未实现而失败。

- [ ] **Step 3: Write minimal implementation**

在 Entity/BO/VO 增加带 JavaDoc 的 `String historyEnabled`。在 `validEntityBeforeSave` 中先将空值设为 `"0"`，再调用 `GisValidationSupport.validStatus`。全量 SQL 增加 `history_enabled char(1) not null default '0' comment '是否记录历史数据，0是，1否'`；增量脚本安全增加同名字段并将空值更新为 `'0'`。

- [ ] **Step 4: Run test to verify it passes**

重复 Step 2 命令，Expected: 两个测试类通过；随后运行 `git diff --check`。

- [ ] **Step 5: Commit**

```bash
git add script/sql/gis.sql script/sql/update/2026-08-21-gis-device-metric-history-retention.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceMetricConfigServiceImpl.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceConfigServiceImplTest.java
git commit -m "feat(gis): 增加指标历史记录配置字段"
```

### Task 2: 统一监测写入与 latest 行为

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java`

**Interfaces:**
- Consumes: Task 1 的 `GisDeviceMetricConfigVo.historyEnabled`。
- Produces: `write(GisMonitorDataWriteBo)` 在关闭历史时跳过 TDengine，所有状态进入 latest upsert，并继续设备时间和预警。

- [ ] **Step 1: Write the failing test**

增加关闭历史测试：配置 `historyEnabled="1"`、指标值超范围，断言不调用 `tdengineStore.insertBatch`，仍调用 latest 插入、设备采集时间更新和预警评估。增加异常值测试，断言 TDengine 写入且 latest 的 `dataStatus="ABNORMAL"`。将现有超范围测试改为断言 latest 写入 `EXCEEDED`。

- [ ] **Step 2: Run test to verify it fails**

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) PATH="$JAVA_HOME/bin:$PATH" mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataWriteServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 旧实现仍无条件写历史，且非正常状态不更新 latest。

- [ ] **Step 3: Write minimal implementation**

把无条件历史写入改为：

```java
if (!"1".equals(metric.getHistoryEnabled())) {
    writeHistory(history, device.getDeviceCode());
}
upsertLatest(history);
```

不增加 MySQL fallback，不修改 latest 内部的采集时间比较、并发冲突重查和无数据权限更新。

- [ ] **Step 4: Run test to verify it passes**

运行 Task 2 聚焦测试，再运行 `GisMonitorDataWriteServiceImplTest,GisDeviceConfigServiceImplTest`；Expected: 全部通过且 `git diff --check` 无输出。

- [ ] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java
git commit -m "feat(gis): 按指标配置控制历史写入"
```

### Task 3: 前端指标配置表单、列表和详情

**Files:**
- Modify: `../nanda-gis-web/src/api/gis/device-metric-config/model.d.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/device-metric-config/index.vue`
- Test: `../nanda-gis-web/src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts`

**Interfaces:**
- Consumes: 后端 `historyEnabled`、`gisCommonStatusOptions` 和 `renderDict`。
- Produces: 表单默认 `historyEnabled='0'`，列表显示“记录历史”，详情显示“记录历史数据”，权限和 API 路由不变。

- [ ] **Step 1: Write the failing test**

在 schema 测试断言模型包含 `historyEnabled?: string`，页面包含 `defaultValue: '0', fieldName: 'historyEnabled'`、`label: '记录历史数据'`、`field: 'historyEnabled'`、`title: '记录历史'`，以及详情通过 `DictEnum.GIS_COMMON_STATUS` 格式化。

- [ ] **Step 2: Run test to verify it fails**

```bash
cd ../nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts
```

Expected: 新增断言因模型和页面尚未包含字段而失败。

- [ ] **Step 3: Write minimal implementation**

在模型增加 `historyEnabled?: string`；在表单的展示策略字段附近增加 RadioGroup，复用 `gisCommonStatusOptions`、`optionType: 'button'`、默认值 `'0'`；在列表和详情增加同一字段并通过 `renderDict(..., DictEnum.GIS_COMMON_STATUS)` 展示。

- [ ] **Step 4: Run test to verify it passes**

```bash
pnpm exec vitest run --dom src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts
pnpm exec eslint src/api/gis/device-metric-config/model.d.ts src/views/gisControl/device-metric-config/index.vue
pnpm exec prettier --check src/api/gis/device-metric-config/model.d.ts src/views/gisControl/device-metric-config/index.vue
```

Expected: 聚焦测试、ESLint 和格式检查通过；触达路径 `vue-tsc` 不出现本次文件诊断。

- [ ] **Step 5: Commit**

```bash
git add src/api/gis/device-metric-config/model.d.ts src/views/gisControl/device-metric-config/index.vue src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts
git commit -m "feat(gis): 补充指标历史记录配置表单"
```

### Task 4: 全量验证、复盘与台账收口

**Files:**
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`

**Interfaces:**
- Consumes: Tasks 1-3 实现和测试输出。
- Produces: 四段式复盘、三期验收记录和最终状态。

- [ ] **Step 1: Run backend focused regression**

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) PATH="$JAVA_HOME/bin:$PATH" mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisPhase3SqlPolicyTest,GisDeviceConfigServiceImplTest,GisMonitorDataWriteServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

- [ ] **Step 2: Run backend compilation**

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) PATH="$JAVA_HOME/bin:$PATH" mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

- [ ] **Step 3: Run frontend focused regression and static checks**

```bash
cd ../nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts
pnpm exec eslint src/api/gis/device-metric-config/model.d.ts src/views/gisControl/device-metric-config/index.vue
git diff --check
cd ../nanda-gis
git diff --check
```

- [ ] **Step 4: Update retrospective and ledgers**

在 `GIS-INTEGRATION-PITFALLS.md` 追加“现象→根因→解决方案→相关文件”：关闭历史配置只门控 TDengine history；latest、raw、设备采集时间和预警职责独立；所有状态更新 latest 且保留时间保护。更新 `.codex/skills/gis/SKILL.md` 当前进度，补齐 `GIS-CHANGE-0146` 和三期台账实际提交、测试结果及真实 TDengine 未联调说明。

- [ ] **Step 5: Requirements checklist and commit**

逐项核对默认记录历史、关闭只跳过 TDengine、raw/latest/设备时间/预警继续、三种状态更新 latest、乱序保护、前端表单/列表/详情、全量/增量 SQL、JDK 25 测试和编译。最后执行：

```bash
git add docs/superpowers/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase3/README.md
git commit -m "docs(gis): 收口指标历史记录开关验收"
```


