# GIS Warning Rule Unified Scope Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** 将 GIS 预警规则扩展为统一支持指标数据预警和设备状态预警，并支持动态阈值字段与内容模板渲染。

**Architecture:** 在 `gis_warning_rule` 上增加 `ruleScope` 和 `contentTemplate`，用 `METRIC_DATA` 承载指标规则，用 `DEVICE_STATUS` 承载离线/故障等设备状态规则。指标数据仍由监测写入服务触发评估，设备状态由健康状态刷新链路按规则评估，二者共用预警记录、处置、通知和看板闭环。设备业务归属解析抽成共享服务，内容模板渲染抽成独立组件。

**Tech Stack:** JDK 25、Spring Boot、MyBatis-Plus、MapstructUtils、JUnit 5、Mockito、Vue 3、TypeScript、antdv-next、VXE Grid、Vitest、pnpm。

## Global Constraints

- GIS 相关后端变更在 `ruoyi-modules/ruoyi-gis` 中完成。
- GIS 表使用 `gis_` 前缀，SQL 表和字段注释使用中文。
- Java 类注释添加 `@author Liu Hao`，字段和方法保持 JavaDoc。
- 指标数据规则按标准 `metricCode` 匹配，不恢复 `targetType/targetId/deviceType` 作为规则匹配条件。
- 设备状态规则按 `ruleScope=DEVICE_STATUS` 和 `conditionType=OFFLINE/FAULT` 匹配，不依赖 `metricCode`。
- 设备离线持续分钟、预警等级、预警类型和预警内容模板统一来自预警规则。
- 预警记录、处置记录、通知日志、看板统计继续复用现有闭环。
- 前端使用 `nanda-gis-web` 现有 GIS 原生表单、`GisRelationSelector` 和三期 `Phase3CrudPage`，不恢复旧 adapter。
- 不修改真实 GIS 一张图、`gisControl/home`、Mars3D/Cesium 或 `components/map`。
- 每个任务完成后运行目标测试和 `git diff --check`，提交信息使用中文。

---

## File Structure

- `script/sql/gis.sql`：增加 `gis_warning_rule.rule_scope/content_template`、`gis_warning_record.warning_content`、规则范围字典和索引。
- `script/sql/update/2026-07-22-gis-warning-rule-unified-scope.sql`：已有库增量迁移脚本。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisWarningRuleScopeEnum.java`：新增规则范围枚举。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisWarningRule.java`：新增 `ruleScope/contentTemplate`。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisWarningRuleBo.java`：新增 `ruleScope/contentTemplate`。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisWarningRuleVo.java`：新增 `ruleScope/contentTemplate`。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisWarningRecord.java`：新增 `warningContent`。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisWarningRecordBo.java`：新增 `warningContent` 查询/展示承接字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisWarningRecordVo.java`：新增 `warningContent`。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisWarningRuleMapper.java`：拆分指标规则和设备状态规则查询。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisWarningRecordMapper.java`：增加设备状态开放预警查询，通知看板事件优先展示 `warningContent`。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisMonitorTargetContext.java`：新增设备业务归属上下文。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisMonitorTargetResolveService.java`：新增设备业务归属解析服务。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisWarningContentTemplateRenderer.java`：新增预警内容模板渲染器。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisDeviceStatusWarningEvaluateService.java`：新增设备状态预警评估接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceStatusWarningEvaluateServiceImpl.java`：新增设备离线/故障规则评估实现。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`：改用共享业务归属解析服务。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningEvaluateServiceImpl.java`：按 `METRIC_DATA` 规则查询并写入模板内容。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java`：状态刷新后调用设备状态预警评估服务。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`：覆盖 SQL 字段、索引和字典。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/support/GisWarningContentTemplateRendererTest.java`：覆盖模板渲染。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/support/GisMonitorTargetResolveServiceTest.java`：覆盖共享归属解析。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java`：覆盖指标规则范围和内容模板。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceStatusServiceImplTest.java`：覆盖状态刷新触发设备状态预警。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceStatusWarningEvaluateServiceImplTest.java`：覆盖离线规则生成和恢复关闭。
- `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/constants/dict-enum.ts`：增加规则范围字典常量。
- `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/_shared/options.ts`：导出规则范围字典选项。
- `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/warning-rule/model.d.ts`：新增 `ruleScope/contentTemplate`。
- `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/warning-record/model.d.ts`：新增 `warningContent`。
- `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/warning-rule/index.vue`：规则范围、动态字段、内容模板和变量提示。
- `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts`：覆盖动态 schema 契约。
- `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/warning-record/__tests__/warning-record-schema.test.ts`：新建预警记录 schema 测试目录和文件，覆盖预警内容展示。
- `docs/superpowers/GIS-DESIGN-CHANGES.md`、`docs/superpowers/gis-phase3/README.md`、`docs/superpowers/GIS-INTEGRATION-PITFALLS.md`、`.codex/skills/gis/SKILL.md`：完成后复盘和台账收口。

---

### Task 1: 后端规则范围模型、SQL 和基础查询

**Files:**
- Modify: `script/sql/gis.sql`
- Create: `script/sql/update/2026-07-22-gis-warning-rule-unified-scope.sql`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisWarningRuleScopeEnum.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisWarningRule.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisWarningRuleBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisWarningRuleVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisWarningRecord.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisWarningRecordBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisWarningRecordVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisWarningRuleMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningRuleServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java`

**Interfaces:**
- Produces: `GisWarningRuleScopeEnum.METRIC_DATA/DEVICE_STATUS`
- Produces: `GisWarningRuleMapper.selectEnabledMetricRules(String metricCode): List<GisWarningRuleVo>`
- Produces: `GisWarningRuleMapper.selectEnabledDeviceStatusRules(String conditionType): List<GisWarningRuleVo>`
- Produces: `GisWarningRecord.warningContent`

- [x] **Step 1: Write failing SQL contract test**

In `GisPhase3SqlPolicyTest`, add:

```java
@Test
void warningRuleSqlSupportsUnifiedRuleScopeAndContentTemplate() throws IOException {
    String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
    String ruleTable = tableBlock(sql, "gis_warning_rule");
    String recordTable = tableBlock(sql, "gis_warning_record");

    assertThat(ruleTable).contains("rule_scope");
    assertThat(ruleTable).contains("content_template");
    assertThat(ruleTable).contains("key idx_gis_warning_rule_metric (rule_scope, metric_code)");
    assertThat(ruleTable).contains("key idx_gis_warning_rule_scope_condition (rule_scope, condition_type)");
    assertThat(recordTable).contains("warning_content");
    assertThat(sql).contains("gis_warning_rule_scope");
    assertThat(sql).contains("'指标数据'");
    assertThat(sql).contains("'设备状态'");
}
```

- [x] **Step 2: Write failing mapper scope test**

In `GisWarningServiceImplTest`, add a mapper-focused wrapper test:

```java
@Test
void warningRuleMapperSeparatesMetricAndDeviceStatusRules() {
    GisTestMyBatisPlusUtils.initTableInfo(GisWarningRule.class);

    LambdaQueryWrapper<GisWarningRule> metricWrapper = GisWarningRuleMapper.enabledMetricRulesWrapper("COD");
    String metricSql = metricWrapper.getSqlSegment();

    assertThat(metricSql).contains("rule_scope");
    assertThat(metricSql).contains("metric_code");
    assertThat(metricSql).contains("enabled");
    assertThat(metricSql).contains("status");

    LambdaQueryWrapper<GisWarningRule> statusWrapper = GisWarningRuleMapper.enabledDeviceStatusRulesWrapper("OFFLINE");
    String statusSql = statusWrapper.getSqlSegment();

    assertThat(statusSql).contains("rule_scope");
    assertThat(statusSql).contains("condition_type");
    assertThat(statusSql).doesNotContain("metric_code");
}
```

This test fails until Step 6 adds `enabledMetricRulesWrapper(...)` and `enabledDeviceStatusRulesWrapper(...)`.

- [x] **Step 3: Run backend tests and confirm failure**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisPhase3SqlPolicyTest,GisWarningServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because SQL fields, enum, mapper methods and wrapper helpers do not exist.

- [x] **Step 4: Add rule scope enum**

Create `GisWarningRuleScopeEnum.java`:

```java
package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS预警规则范围枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWarningRuleScopeEnum {

    /** 指标数据。 */
    METRIC_DATA("METRIC_DATA", "指标数据"),

    /** 设备状态。 */
    DEVICE_STATUS("DEVICE_STATUS", "设备状态");

    /** 编码。 */
    private final String code;

    /** 说明。 */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisWarningRuleScopeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
```

- [x] **Step 5: Update Java models**

Add to `GisWarningRule`, `GisWarningRuleBo`, and `GisWarningRuleVo` after `ruleName`:

```java
/** 规则范围。 */
private String ruleScope;
```

Add before `remark`:

```java
/** 预警内容模板。 */
private String contentTemplate;
```

Add to `GisWarningRecord`, `GisWarningRecordBo`, and `GisWarningRecordVo` after `warningTitle`:

```java
/** 预警内容。 */
private String warningContent;
```

- [x] **Step 6: Update warning rule mapper**

In `GisWarningRuleMapper`, replace the existing enabled rule method with:

```java
/**
 * 构建启用指标预警规则查询条件。
 *
 * @param metricCode 指标编码
 * @return 查询条件
 */
static LambdaQueryWrapper<GisWarningRule> enabledMetricRulesWrapper(String metricCode) {
    return Wrappers.lambdaQuery(GisWarningRule.class)
        .eq(GisWarningRule::getEnabled, "0")
        .eq(GisWarningRule::getStatus, "0")
        .eq(GisWarningRule::getRuleScope, GisWarningRuleScopeEnum.METRIC_DATA.getCode())
        .eq(GisWarningRule::getMetricCode, metricCode)
        .orderByAsc(GisWarningRule::getRuleId);
}

/**
 * 查询启用的指标预警规则。
 *
 * @param metricCode 指标编码
 * @return 预警规则列表
 */
default List<GisWarningRuleVo> selectEnabledMetricRules(String metricCode) {
    return selectVoList(enabledMetricRulesWrapper(metricCode));
}

/**
 * 构建启用设备状态预警规则查询条件。
 *
 * @param conditionType 条件类型
 * @return 查询条件
 */
static LambdaQueryWrapper<GisWarningRule> enabledDeviceStatusRulesWrapper(String conditionType) {
    return Wrappers.lambdaQuery(GisWarningRule.class)
        .eq(GisWarningRule::getEnabled, "0")
        .eq(GisWarningRule::getStatus, "0")
        .eq(GisWarningRule::getRuleScope, GisWarningRuleScopeEnum.DEVICE_STATUS.getCode())
        .eq(GisWarningRule::getConditionType, conditionType)
        .orderByAsc(GisWarningRule::getRuleId);
}

/**
 * 查询启用的设备状态预警规则。
 *
 * @param conditionType 条件类型
 * @return 预警规则列表
 */
default List<GisWarningRuleVo> selectEnabledDeviceStatusRules(String conditionType) {
    return selectVoList(enabledDeviceStatusRulesWrapper(conditionType));
}
```

Add imports:

```java
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dromara.gis.enums.GisWarningRuleScopeEnum;
```

- [x] **Step 7: Update warning rule service validation and query wrapper**

In `GisWarningRuleServiceImpl`, update `validEntityBeforeSave(...)`:

```java
private void validEntityBeforeSave(GisWarningRule entity) {
    if (StringUtils.isBlank(entity.getRuleScope())) {
        entity.setRuleScope(GisWarningRuleScopeEnum.METRIC_DATA.getCode());
    }
    if (!GisWarningRuleScopeEnum.isValid(entity.getRuleScope())) {
        throw new ServiceException("预警规则范围不合法");
    }
    if (GisWarningRuleScopeEnum.METRIC_DATA.getCode().equals(entity.getRuleScope())
        && StringUtils.isBlank(entity.getMetricCode())) {
        throw new ServiceException("指标数据预警规则必须选择指标编码");
    }
    if (GisWarningRuleScopeEnum.DEVICE_STATUS.getCode().equals(entity.getRuleScope())) {
        entity.setMetricCode(null);
    }
    validConditionFields(entity);
}
```

Add helper:

```java
private void validConditionFields(GisWarningRule entity) {
    switch (entity.getConditionType()) {
        case "GT", "LT" -> {
            if (entity.getThresholdValue() == null) {
                throw new ServiceException("当前条件类型必须填写阈值");
            }
            entity.setThresholdMin(null);
            entity.setThresholdMax(null);
            entity.setDurationMinutes(null);
        }
        case "OUT_OF_RANGE" -> {
            if (entity.getThresholdMin() == null || entity.getThresholdMax() == null) {
                throw new ServiceException("区间外条件必须填写最小阈值和最大阈值");
            }
            entity.setThresholdValue(null);
            entity.setDurationMinutes(null);
        }
        case "OFFLINE" -> {
            if (entity.getDurationMinutes() == null || entity.getDurationMinutes() <= 0) {
                throw new ServiceException("设备离线规则必须填写大于0的持续分钟");
            }
            entity.setThresholdValue(null);
            entity.setThresholdMin(null);
            entity.setThresholdMax(null);
        }
        case "FAULT", "DATA_ABNORMAL" -> {
            entity.setThresholdValue(null);
            entity.setThresholdMin(null);
            entity.setThresholdMax(null);
            entity.setDurationMinutes(null);
        }
        default -> {
        }
    }
}
```

In `buildQueryWrapper(...)`, add:

```java
.eq(StringUtils.isNotBlank(query.getRuleScope()), GisWarningRule::getRuleScope, query.getRuleScope())
```

- [x] **Step 8: Update SQL**

In `script/sql/gis.sql`, add to `gis_warning_rule`:

```sql
    rule_scope       varchar(32)  not null default 'METRIC_DATA' comment '规则范围',
    content_template varchar(1000) null comment '预警内容模板',
```

Change the metric index:

```sql
    key idx_gis_warning_rule_metric (rule_scope, metric_code),
    key idx_gis_warning_rule_scope_condition (rule_scope, condition_type),
```

Add to `gis_warning_record`:

```sql
    warning_content  varchar(1000) null comment '预警内容',
```

Add dict type/data for `gis_warning_rule_scope` near other phase3 warning dicts:

```sql
delete from sys_dict_type where dict_type = 'gis_warning_rule_scope';
insert into sys_dict_type values(1762520000000000440, 'GIS预警规则范围', 'gis_warning_rule_scope', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警规则范围');
delete from sys_dict_data where dict_type = 'gis_warning_rule_scope';
insert into sys_dict_data values(1762520000000000441, 1, '指标数据', 'METRIC_DATA', 'gis_warning_rule_scope', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '指标数据');
insert into sys_dict_data values(1762520000000000442, 2, '设备状态', 'DEVICE_STATUS', 'gis_warning_rule_scope', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '设备状态');
```

Create `script/sql/update/2026-07-22-gis-warning-rule-unified-scope.sql`:

```sql
-- GIS预警规则统一规则范围和内容模板

alter table gis_warning_rule
    add column rule_scope varchar(32) not null default 'METRIC_DATA' comment '规则范围' after rule_name,
    add column content_template varchar(1000) null comment '预警内容模板' after enabled;

alter table gis_warning_rule drop index idx_gis_warning_rule_metric;

alter table gis_warning_rule
    add key idx_gis_warning_rule_metric (rule_scope, metric_code),
    add key idx_gis_warning_rule_scope_condition (rule_scope, condition_type);

alter table gis_warning_record
    add column warning_content varchar(1000) null comment '预警内容' after warning_title;

delete from sys_dict_type where dict_type = 'gis_warning_rule_scope';
insert into sys_dict_type values(1762520000000000440, 'GIS预警规则范围', 'gis_warning_rule_scope', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警规则范围');
delete from sys_dict_data where dict_type = 'gis_warning_rule_scope';
insert into sys_dict_data values(1762520000000000441, 1, '指标数据', 'METRIC_DATA', 'gis_warning_rule_scope', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '指标数据');
insert into sys_dict_data values(1762520000000000442, 2, '设备状态', 'DEVICE_STATUS', 'gis_warning_rule_scope', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '设备状态');
```

- [x] **Step 9: Run backend tests and verify pass**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisPhase3SqlPolicyTest,GisWarningServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS for SQL and rule mapper/service focused tests.

- [x] **Step 10: Commit backend model changes**

```bash
git add script/sql/gis.sql script/sql/update/2026-07-22-gis-warning-rule-unified-scope.sql \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisWarningRuleScopeEnum.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisWarningRule.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisWarningRuleBo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisWarningRuleVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisWarningRecord.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisWarningRecordBo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisWarningRecordVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisWarningRuleMapper.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningRuleServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java
git commit -m "update(gis): 扩展预警规则范围模型"
```

---

### Task 2: 共享设备归属解析和预警内容模板

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisMonitorTargetContext.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisMonitorTargetResolveService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisWarningContentTemplateRenderer.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/support/GisMonitorTargetResolveServiceTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/support/GisWarningContentTemplateRendererTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java`

**Interfaces:**
- Consumes: `GisDeviceBindMapper.selectEnabledByDeviceId(Long deviceId): List<GisDeviceBindVo>`
- Produces: `GisMonitorTargetResolveService.resolveByDeviceId(Long deviceId): GisMonitorTargetContext`
- Produces: `GisWarningContentTemplateRenderer.render(String template, Map<String, ?> variables): String`

- [x] **Step 1: Write failing target resolve test**

Create `GisMonitorTargetResolveServiceTest.java`:

```java
@Test
void resolveByDeviceIdReturnsOutfallTargetAndEnterprise() {
    GisDeviceBindVo bind = new GisDeviceBindVo();
    bind.setTargetType("OUTFALL");
    bind.setTargetId(1001L);
    GisOutfallVo outfall = new GisOutfallVo();
    outfall.setOutfallId(1001L);
    outfall.setOutfallCode("1WS68");
    outfall.setOutfallName("片区5管井编号");
    outfall.setEnterpriseId(2001L);
    GisEnterpriseVo enterprise = new GisEnterpriseVo();
    enterprise.setEnterpriseId(2001L);
    enterprise.setEnterpriseName("和桥镇");

    when(deviceBindMapper.selectEnabledByDeviceId(10L)).thenReturn(List.of(bind));
    when(outfallMapper.selectVoById(1001L)).thenReturn(outfall);
    when(enterpriseMapper.selectVoById(2001L)).thenReturn(enterprise);

    GisMonitorTargetContext result = service.resolveByDeviceId(10L);

    assertThat(result.targetType()).isEqualTo("OUTFALL");
    assertThat(result.targetId()).isEqualTo(1001L);
    assertThat(result.targetCode()).isEqualTo("1WS68");
    assertThat(result.targetName()).isEqualTo("片区5管井编号");
    assertThat(result.enterpriseId()).isEqualTo(2001L);
    assertThat(result.enterpriseName()).isEqualTo("和桥镇");
}
```

- [x] **Step 2: Write failing template renderer test**

Create `GisWarningContentTemplateRendererTest.java`:

```java
@Test
void renderReplacesKnownVariablesAndKeepsMissingVariablesEmpty() {
    GisWarningContentTemplateRenderer renderer = new GisWarningContentTemplateRenderer();

    String content = renderer.render(
        "{enterpriseName}-{targetName}（{targetCode}）({deviceCode})【{metricName}】于{triggerTime}数值异常，监测值：{metricValue}大于{thresholdValue}，缺失{missing}",
        Map.of(
            "enterpriseName", "和桥镇",
            "targetName", "片区5管井编号",
            "targetCode", "1WS68",
            "deviceCode", "8026030684",
            "metricName", "COD值",
            "triggerTime", "2026-07-09 10:57",
            "metricValue", "547",
            "thresholdValue", "500"
        )
    );

    assertThat(content).isEqualTo("和桥镇-片区5管井编号（1WS68）(8026030684)【COD值】于2026-07-09 10:57数值异常，监测值：547大于500，缺失");
}
```

- [x] **Step 3: Run support tests and confirm failure**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorTargetResolveServiceTest,GisWarningContentTemplateRendererTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because support classes do not exist.

- [x] **Step 4: Create target context record**

Create `GisMonitorTargetContext.java`:

```java
package org.dromara.gis.service.support;

/**
 * GIS监测设备业务归属上下文。
 *
 * @param targetType 业务对象类型
 * @param targetId 业务对象ID
 * @param targetCode 业务对象编码
 * @param targetName 业务对象名称
 * @param enterpriseId 企业ID
 * @param enterpriseName 企业名称
 * @author Liu Hao
 */
public record GisMonitorTargetContext(
    String targetType,
    Long targetId,
    String targetCode,
    String targetName,
    Long enterpriseId,
    String enterpriseName
) {
    /**
     * 空归属上下文。
     *
     * @return 空归属上下文
     */
    public static GisMonitorTargetContext empty() {
        return new GisMonitorTargetContext(null, null, null, null, null, null);
    }
}
```

- [x] **Step 5: Create target resolve service**

Create `GisMonitorTargetResolveService.java` with constructor-injected mappers and these methods:

```java
/**
 * 按设备ID解析当前启用绑定业务归属。
 *
 * @param deviceId 设备ID
 * @return 业务归属上下文
 */
public GisMonitorTargetContext resolveByDeviceId(Long deviceId) {
    if (deviceId == null) {
        return GisMonitorTargetContext.empty();
    }
    List<GisDeviceBindVo> binds = Optional.ofNullable(deviceBindMapper.selectEnabledByDeviceId(deviceId)).orElse(List.of());
    if (binds.isEmpty()) {
        return GisMonitorTargetContext.empty();
    }
    GisDeviceBindVo bind = binds.get(0);
    return resolveTarget(bind.getTargetType(), bind.getTargetId());
}
```

Implement `resolveTarget(...)` with explicit branches:

```java
private GisMonitorTargetContext resolveTarget(String targetType, Long targetId) {
    if (targetType == null || targetId == null) {
        return GisMonitorTargetContext.empty();
    }
    return switch (targetType) {
        case "ENTERPRISE" -> enterpriseTarget(targetId);
        case "OUTFALL" -> outfallTarget(targetId);
        case "EMERGENCY_POOL" -> emergencyPoolTarget(targetId);
        case "RIVER" -> riverTarget(targetId);
        case "HYDRAULIC_FACILITY" -> hydraulicFacilityTarget(targetId);
        case "PIPELINE" -> pipelineTarget(targetId);
        case "PIPELINE_NODE" -> pipelineNodeTarget(targetId);
        default -> new GisMonitorTargetContext(targetType, targetId, null, null, null, null);
    };
}
```

Add helper methods for every supported target type:

```java
private GisMonitorTargetContext enterpriseTarget(Long enterpriseId) {
    GisEnterpriseVo enterprise = enterpriseMapper.selectVoById(enterpriseId);
    if (enterprise == null) {
        return new GisMonitorTargetContext("ENTERPRISE", enterpriseId, null, null, enterpriseId, null);
    }
    return new GisMonitorTargetContext("ENTERPRISE", enterpriseId, enterprise.getEnterpriseCode(),
        enterprise.getEnterpriseName(), enterprise.getEnterpriseId(), enterprise.getEnterpriseName());
}

private GisMonitorTargetContext outfallTarget(Long outfallId) {
    GisOutfallVo outfall = outfallMapper.selectVoById(outfallId);
    if (outfall == null) {
        return new GisMonitorTargetContext("OUTFALL", outfallId, null, null, null, null);
    }
    GisEnterpriseVo enterprise = outfall.getEnterpriseId() == null ? null : enterpriseMapper.selectVoById(outfall.getEnterpriseId());
    return new GisMonitorTargetContext("OUTFALL", outfallId, outfall.getOutfallCode(), outfall.getOutfallName(),
        outfall.getEnterpriseId(), enterprise == null ? null : enterprise.getEnterpriseName());
}

private GisMonitorTargetContext emergencyPoolTarget(Long poolId) {
    GisEmergencyPoolVo pool = emergencyPoolMapper.selectVoById(poolId);
    if (pool == null) {
        return new GisMonitorTargetContext("EMERGENCY_POOL", poolId, null, null, null, null);
    }
    GisEnterpriseVo enterprise = pool.getEnterpriseId() == null ? null : enterpriseMapper.selectVoById(pool.getEnterpriseId());
    return new GisMonitorTargetContext("EMERGENCY_POOL", poolId, pool.getPoolCode(), pool.getPoolName(),
        pool.getEnterpriseId(), enterprise == null ? null : enterprise.getEnterpriseName());
}

private GisMonitorTargetContext riverTarget(Long riverId) {
    GisRiverVo river = riverMapper.selectVoById(riverId);
    return river == null
        ? new GisMonitorTargetContext("RIVER", riverId, null, null, null, null)
        : new GisMonitorTargetContext("RIVER", riverId, river.getRiverCode(), river.getRiverName(), null, null);
}

private GisMonitorTargetContext hydraulicFacilityTarget(Long facilityId) {
    GisHydraulicFacilityVo facility = hydraulicFacilityMapper.selectVoById(facilityId);
    return facility == null
        ? new GisMonitorTargetContext("HYDRAULIC_FACILITY", facilityId, null, null, null, null)
        : new GisMonitorTargetContext("HYDRAULIC_FACILITY", facilityId, facility.getFacilityCode(), facility.getFacilityName(), null, null);
}

private GisMonitorTargetContext pipelineTarget(Long pipelineId) {
    GisPipelineVo pipeline = pipelineMapper.selectVoById(pipelineId);
    return pipeline == null
        ? new GisMonitorTargetContext("PIPELINE", pipelineId, null, null, null, null)
        : new GisMonitorTargetContext("PIPELINE", pipelineId, pipeline.getPipelineCode(), pipeline.getPipelineName(), null, null);
}

private GisMonitorTargetContext pipelineNodeTarget(Long nodeId) {
    GisPipelineNodeVo node = pipelineNodeMapper.selectVoById(nodeId);
    return node == null
        ? new GisMonitorTargetContext("PIPELINE_NODE", nodeId, null, null, null, null)
        : new GisMonitorTargetContext("PIPELINE_NODE", nodeId, node.getNodeCode(), node.getPipelineNodeName(), null, null);
}
```

- [x] **Step 6: Create template renderer**

Create `GisWarningContentTemplateRenderer.java`:

```java
package org.dromara.gis.service.support;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GIS预警内容模板渲染器。
 *
 * @author Liu Hao
 */
@Component
public class GisWarningContentTemplateRenderer {

    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{([A-Za-z][A-Za-z0-9_]*)}");

    /**
     * 渲染预警内容模板。
     *
     * @param template 模板
     * @param variables 变量
     * @return 渲染后的内容
     */
    public String render(String template, Map<String, ?> variables) {
        if (template == null || template.isBlank()) {
            return "";
        }
        Matcher matcher = VARIABLE_PATTERN.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            Object value = variables == null ? null : variables.get(matcher.group(1));
            matcher.appendReplacement(result, Matcher.quoteReplacement(value == null ? "" : String.valueOf(value)));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
```

- [x] **Step 7: Refactor monitor data write service to use shared resolver**

In `GisMonitorDataWriteServiceImpl`, replace direct mapper dependencies for bind/enterprise/outfall/emergency pool with:

```java
private final GisMonitorTargetResolveService targetResolveService;
```

In `write(...)`:

```java
GisMonitorTargetContext target = targetResolveService.resolveByDeviceId(device.getDeviceId());
GisMonitorDataHistory history = buildHistory(bo, device, metric, raw.getRawDataId(), collectTime, target);
```

In `buildHistory(...)`, use:

```java
history.setEnterpriseId(target.enterpriseId());
history.setTargetType(target.targetType());
history.setTargetId(target.targetId());
```

Delete the private `MonitorTarget` record and private target resolver methods from this service.

- [x] **Step 8: Run support and write-service tests**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorTargetResolveServiceTest,GisWarningContentTemplateRendererTest,GisMonitorDataWriteServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [x] **Step 9: Commit support services**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisMonitorTargetContext.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisMonitorTargetResolveService.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisWarningContentTemplateRenderer.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/support/GisMonitorTargetResolveServiceTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/support/GisWarningContentTemplateRendererTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java
git commit -m "update(gis): 抽取预警归属和内容模板能力"
```

---

### Task 3: 指标数据预警接入规则范围和内容模板

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningEvaluateServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisWarningRecordMapper.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java`

**Interfaces:**
- Consumes: `GisWarningRuleMapper.selectEnabledMetricRules(String metricCode)`
- Consumes: `GisWarningContentTemplateRenderer.render(String template, Map<String, ?> variables)`
- Produces: Metric warning records with `warningContent`

- [x] **Step 1: Write failing metric content test**

In `GisWarningServiceImplTest`, add:

```java
@Test
void evaluateMetricRuleCreatesWarningContentFromTemplate() {
    GisWarningRuleVo rule = warningRule("GT", 10D, null, null, "LEVEL_2", "FLOW");
    rule.setRuleScope("METRIC_DATA");
    rule.setContentTemplate("{targetName}({deviceCode})【{metricCode}】监测值：{metricValue}大于{thresholdValue}");
    GisMonitorDataHistoryVo history = history("FLOW", "15", "NORMAL");
    history.setTargetType("OUTFALL");
    history.setTargetId(1001L);

    when(ruleMapper.selectEnabledMetricRules("FLOW")).thenReturn(List.of(rule));
    when(recordMapper.selectOpenByRuleAndDeviceMetric(1L, 10L, "FLOW", "OUTFALL", 1001L)).thenReturn(null);
    when(recordMapper.insert(ArgumentMatchers.<GisWarningRecord>any())).thenAnswer(invocation -> {
        GisWarningRecord record = invocation.getArgument(0);
        record.setWarningId(100L);
        return 1;
    });
    when(notificationLogMapper.insert(ArgumentMatchers.<GisNotificationLog>any())).thenReturn(1);

    service.evaluateMonitorData(history);

    verify(ruleMapper).selectEnabledMetricRules("FLOW");
    verify(recordMapper).insert(ArgumentMatchers.<GisWarningRecord>argThat(record ->
        record.getWarningContent() != null
            && record.getWarningContent().contains("监测值：15大于10.0")
    ));
    verify(notificationLogMapper).insert(ArgumentMatchers.<GisNotificationLog>argThat(log ->
        log.getContent() != null && log.getContent().contains("监测值：15大于10.0")
    ));
}
```

- [x] **Step 2: Run test and confirm failure**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisWarningServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because evaluator still calls old mapper method or does not write `warningContent`.

- [x] **Step 3: Inject template renderer**

Change constructor dependencies in `GisWarningEvaluateServiceImpl`:

```java
private static final DateTimeFormatter WARNING_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

private final GisWarningContentTemplateRenderer templateRenderer;
```

Add import:

```java
import java.time.format.DateTimeFormatter;
```

Update test `TestConfig` constructor call accordingly:

```java
return new GisWarningEvaluateServiceImpl(ruleMapper, recordMapper, notificationLogMapper, new GisWarningContentTemplateRenderer());
```

- [x] **Step 4: Use metric rule query**

In `evaluateMonitorData(...)`, replace:

```java
List<GisWarningRuleVo> rules = ruleMapper.selectEnabledRules(history.getMetricCode());
```

with:

```java
List<GisWarningRuleVo> rules = ruleMapper.selectEnabledMetricRules(history.getMetricCode());
```

- [x] **Step 5: Render warning content**

In `createWarning(...)`, build variables and set content:

```java
String warningContent = warningContent(rule, history, triggerTime);
record.setWarningContent(warningContent);
```

Add helper:

```java
private String warningContent(GisWarningRuleVo rule, GisMonitorDataHistoryVo history, LocalDateTime triggerTime) {
    String template = StringUtils.blankToDefault(rule.getContentTemplate(),
        "{targetName}({deviceCode})【{metricName}】于{triggerTime}数值异常，监测值：{metricValue}{conditionText}{thresholdDesc}");
    return templateRenderer.render(template, warningVariables(rule, history, triggerTime));
}
```

Add variables helper using existing fields on `history`; if a variable has no current source, set empty string:

```java
private Map<String, Object> warningVariables(GisWarningRuleVo rule, GisMonitorDataHistoryVo history, LocalDateTime triggerTime) {
    return Map.ofEntries(
        Map.entry("ruleName", value(rule.getRuleName())),
        Map.entry("warningLevel", value(rule.getWarningLevel())),
        Map.entry("warningType", value(rule.getWarningType())),
        Map.entry("triggerTime", WARNING_TIME_FORMATTER.format(triggerTime)),
        Map.entry("enterpriseName", ""),
        Map.entry("targetType", value(history.getTargetType())),
        Map.entry("targetName", ""),
        Map.entry("targetCode", ""),
        Map.entry("deviceName", ""),
        Map.entry("deviceCode", ""),
        Map.entry("metricName", value(history.getMetricName())),
        Map.entry("metricCode", value(history.getMetricCode())),
        Map.entry("metricValue", value(history.getMetricValue())),
        Map.entry("thresholdValue", value(rule.getThresholdValue())),
        Map.entry("thresholdMin", value(rule.getThresholdMin())),
        Map.entry("thresholdMax", value(rule.getThresholdMax())),
        Map.entry("thresholdDesc", thresholdDesc(rule)),
        Map.entry("conditionText", conditionText(rule.getConditionType()))
    );
}
```

Add:

```java
private String value(Object value) {
    return value == null ? "" : String.valueOf(value);
}

private String conditionText(String conditionType) {
    return switch (conditionType) {
        case "GT" -> "大于";
        case "LT" -> "小于";
        case "OUT_OF_RANGE" -> "区间外";
        case "DATA_ABNORMAL" -> "数据异常";
        default -> StringUtils.blankToDefault(conditionType, "");
    };
}
```

Use `record.getWarningContent()` for notification log:

```java
log.setContent(StringUtils.blankToDefault(record.getWarningContent(), record.getWarningTitle()));
```

- [x] **Step 6: Update open warning dashboard event content**

In `GisWarningRecordMapper.selectRecentEvents(...)`, replace the content argument:

```java
StringUtils.blankToDefault(record.getWarningContent(), record.getThresholdDesc())
```

Use:

```java
.map(record -> event("WARNING", record.getWarningTitle(), StringUtils.blankToDefault(record.getWarningContent(), record.getThresholdDesc()),
    record.getWarningLevel(), record.getTriggerTime(), record.getWarningId()))
```

- [x] **Step 7: Run metric warning tests**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisWarningServiceImplTest,GisDashboardServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [x] **Step 8: Commit metric evaluator changes**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningEvaluateServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisWarningRecordMapper.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java
git commit -m "update(gis): 指标预警接入内容模板"
```

---

### Task 4: 设备状态规则评估和离线恢复关闭

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisDeviceStatusWarningEvaluateService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceStatusWarningEvaluateServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDeviceMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisWarningRecordMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceStatusWarningEvaluateServiceImplTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceStatusServiceImplTest.java`

**Interfaces:**
- Consumes: `GisWarningRuleMapper.selectEnabledDeviceStatusRules(String conditionType)`
- Consumes: `GisMonitorTargetResolveService.resolveByDeviceId(Long deviceId)`
- Produces: `IGisDeviceStatusWarningEvaluateService.evaluateOfflineRules(LocalDateTime now): int`
- Produces: `IGisDeviceStatusWarningEvaluateService.handleDeviceOnline(Long deviceId, LocalDateTime recoverTime): int`

- [x] **Step 1: Write failing offline rule evaluation test**

Create `GisDeviceStatusWarningEvaluateServiceImplTest.java`:

```java
@Test
void evaluateOfflineRulesCreatesWarningWhenDeviceExceedsRuleDuration() {
    LocalDateTime now = LocalDateTime.of(2026, 7, 22, 10, 0);
    GisWarningRuleVo rule = new GisWarningRuleVo();
    rule.setRuleId(9L);
    rule.setRuleName("设备离线预警");
    rule.setRuleScope("DEVICE_STATUS");
    rule.setConditionType("OFFLINE");
    rule.setDurationMinutes(5);
    rule.setWarningLevel("LEVEL_2");
    rule.setWarningType("DEVICE_OFFLINE");
    rule.setContentTemplate("设备({deviceCode})于{triggerTime}离线，最近上报时间：{lastCollectTime}");
    GisMonitorDeviceVo device = new GisMonitorDeviceVo();
    device.setDeviceId(10L);
    device.setDeviceCode("8026030684");
    device.setDeviceName("COD监测仪");
    device.setDeptId(100L);
    device.setLastCollectTime(now.minusMinutes(6));
    GisMonitorTargetContext target = new GisMonitorTargetContext("OUTFALL", 1001L, "1WS68", "片区5管井编号", 2001L, "和桥镇");

    when(ruleMapper.selectEnabledDeviceStatusRules("OFFLINE")).thenReturn(List.of(rule));
    when(monitorDeviceMapper.selectDevicesLastCollectBefore(now.minusMinutes(5))).thenReturn(List.of(device));
    when(targetResolveService.resolveByDeviceId(10L)).thenReturn(target);
    when(recordMapper.selectOpenDeviceStatusWarning(9L, 10L, "DEVICE_OFFLINE", "OUTFALL", 1001L)).thenReturn(null);
    when(recordMapper.insert(ArgumentMatchers.<GisWarningRecord>any())).thenAnswer(invocation -> {
        GisWarningRecord record = invocation.getArgument(0);
        record.setWarningId(900L);
        return 1;
    });
    when(notificationLogMapper.insert(ArgumentMatchers.<GisNotificationLog>any())).thenReturn(1);

    int created = service.evaluateOfflineRules(now);

    assertThat(created).isEqualTo(1);
    verify(recordMapper).insert(ArgumentMatchers.<GisWarningRecord>argThat(record ->
        "DEVICE_OFFLINE".equals(record.getWarningType())
            && record.getMetricCode() == null
            && "OFFLINE".equals(record.getMetricValue())
            && Long.valueOf(2001L).equals(record.getEnterpriseId())
            && record.getWarningContent().contains("设备(8026030684)于2026-07-22 10:00离线")
    ));
}
```

- [x] **Step 2: Write failing online recovery close test**

In the same test class:

```java
@Test
void handleDeviceOnlineClosesOpenOfflineWarnings() {
    LocalDateTime recoverTime = LocalDateTime.of(2026, 7, 22, 10, 10);
    GisWarningRecord open = new GisWarningRecord();
    open.setWarningId(900L);
    open.setTriggerCount(2);
    when(recordMapper.selectOpenOfflineWarningsByDeviceId(10L)).thenReturn(List.of(open));
    when(recordMapper.updateById(ArgumentMatchers.<GisWarningRecord>any())).thenReturn(1);

    int closed = service.handleDeviceOnline(10L, recoverTime);

    assertThat(closed).isEqualTo(1);
    verify(recordMapper).updateById(ArgumentMatchers.<GisWarningRecord>argThat(update ->
        Long.valueOf(900L).equals(update.getWarningId())
            && "CLOSED".equals(update.getWarningStatus())
            && recoverTime.equals(update.getCloseTime())
            && "设备恢复在线自动关闭".equals(update.getRemark())
    ));
}
```

- [x] **Step 3: Run device status warning tests and confirm failure**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisDeviceStatusWarningEvaluateServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because service and mapper methods do not exist.

- [x] **Step 4: Add service interface**

Create `IGisDeviceStatusWarningEvaluateService.java`:

```java
package org.dromara.gis.service;

import java.time.LocalDateTime;

/**
 * GIS设备状态预警评估服务。
 *
 * @author Liu Hao
 */
public interface IGisDeviceStatusWarningEvaluateService {

    /**
     * 评估设备离线预警规则。
     *
     * @param now 当前时间
     * @return 新增或更新的预警数量
     */
    int evaluateOfflineRules(LocalDateTime now);

    /**
     * 设备恢复在线后关闭未闭环离线预警。
     *
     * @param deviceId 设备ID
     * @param recoverTime 恢复时间
     * @return 关闭数量
     */
    int handleDeviceOnline(Long deviceId, LocalDateTime recoverTime);
}
```

- [x] **Step 5: Add mapper methods**

In `GisMonitorDeviceMapper`, add:

```java
/**
 * 查询超过指定采集时间的启用设备。
 *
 * @param thresholdTime 离线阈值时间
 * @return 设备列表
 */
default List<GisMonitorDeviceVo> selectDevicesLastCollectBefore(LocalDateTime thresholdTime) {
    return selectVoList(Wrappers.lambdaQuery(GisMonitorDevice.class)
        .eq(GisMonitorDevice::getStatus, "0")
        .and(wrapper -> wrapper
            .isNull(GisMonitorDevice::getLastCollectTime)
            .or()
            .lt(GisMonitorDevice::getLastCollectTime, thresholdTime))
        .orderByAsc(GisMonitorDevice::getDeviceId));
}
```

In `GisWarningRecordMapper`, add:

```java
/**
 * 查询同规则、设备和状态类型下未终结的设备状态预警。
 */
default GisWarningRecord selectOpenDeviceStatusWarning(Long ruleId, Long deviceId, String warningType, String targetType, Long targetId) {
    return selectOne(Wrappers.lambdaQuery(GisWarningRecord.class)
        .eq(GisWarningRecord::getRuleId, ruleId)
        .eq(GisWarningRecord::getDeviceId, deviceId)
        .eq(GisWarningRecord::getWarningType, warningType)
        .eq(targetType != null, GisWarningRecord::getTargetType, targetType)
        .eq(targetId != null, GisWarningRecord::getTargetId, targetId)
        .in(GisWarningRecord::getWarningStatus, List.of("PENDING", "PROCESSING", "PROCESSED"))
        .last("limit 1"));
}

/**
 * 查询设备未闭环离线预警。
 */
default List<GisWarningRecord> selectOpenOfflineWarningsByDeviceId(Long deviceId) {
    return selectList(Wrappers.lambdaQuery(GisWarningRecord.class)
        .eq(GisWarningRecord::getDeviceId, deviceId)
        .eq(GisWarningRecord::getWarningType, "DEVICE_OFFLINE")
        .in(GisWarningRecord::getWarningStatus, List.of("PENDING", "PROCESSING", "PROCESSED")));
}
```

- [x] **Step 6: Implement device status warning service**

Create `GisDeviceStatusWarningEvaluateServiceImpl.java` with dependencies:

```java
private final GisWarningRuleMapper ruleMapper;
private final GisMonitorDeviceMapper monitorDeviceMapper;
private final GisWarningRecordMapper recordMapper;
private final GisNotificationLogMapper notificationLogMapper;
private final GisMonitorTargetResolveService targetResolveService;
private final GisWarningContentTemplateRenderer templateRenderer;
```

Add imports used by the implementation:

```java
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisNotificationLog;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.enums.GisNotificationChannelEnum;
import org.dromara.gis.enums.GisNotificationSendStatusEnum;
import org.dromara.gis.enums.GisWarningStatusEnum;
import org.dromara.gis.service.support.GisMonitorTargetContext;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
```

Add formatter constant:

```java
private static final DateTimeFormatter WARNING_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
```

Implement `evaluateOfflineRules(...)`:

```java
@Override
@Transactional(rollbackFor = Exception.class)
public int evaluateOfflineRules(LocalDateTime now) {
    LocalDateTime current = now == null ? LocalDateTime.now() : now;
    int changedCount = 0;
    for (GisWarningRuleVo rule : ruleMapper.selectEnabledDeviceStatusRules("OFFLINE")) {
        if (rule.getDurationMinutes() == null || rule.getDurationMinutes() <= 0) {
            continue;
        }
        LocalDateTime thresholdTime = current.minusMinutes(rule.getDurationMinutes());
        for (GisMonitorDeviceVo device : monitorDeviceMapper.selectDevicesLastCollectBefore(thresholdTime)) {
            changedCount += createOrUpdateOfflineWarning(rule, device, current);
        }
    }
    return changedCount;
}
```

Implement `createOrUpdateOfflineWarning(...)`:

```java
private int createOrUpdateOfflineWarning(GisWarningRuleVo rule, GisMonitorDeviceVo device, LocalDateTime triggerTime) {
    GisMonitorTargetContext target = targetResolveService.resolveByDeviceId(device.getDeviceId());
    GisWarningRecord open = recordMapper.selectOpenDeviceStatusWarning(
        rule.getRuleId(), device.getDeviceId(), "DEVICE_OFFLINE", target.targetType(), target.targetId());
    if (open != null) {
        GisWarningRecord update = new GisWarningRecord();
        update.setWarningId(open.getWarningId());
        update.setMetricValue("OFFLINE");
        update.setLatestTriggerTime(triggerTime);
        update.setTriggerCount(open.getTriggerCount() == null ? 1 : open.getTriggerCount() + 1);
        recordMapper.updateById(update);
        return 1;
    }

    GisWarningRecord record = new GisWarningRecord();
    record.setWarningCode("WRN-" + System.currentTimeMillis());
    record.setWarningTitle(rule.getRuleName());
    record.setWarningLevel(rule.getWarningLevel());
    record.setWarningType("DEVICE_OFFLINE");
    record.setRuleId(rule.getRuleId());
    record.setDeviceId(device.getDeviceId());
    record.setTargetType(target.targetType());
    record.setTargetId(target.targetId());
    record.setDeptId(device.getDeptId());
    record.setEnterpriseId(target.enterpriseId());
    record.setMetricCode(null);
    record.setMetricValue("OFFLINE");
    record.setThresholdDesc("持续超过" + rule.getDurationMinutes() + "分钟未上报");
    record.setTriggerTime(triggerTime);
    record.setLatestTriggerTime(triggerTime);
    record.setTriggerCount(1);
    record.setWarningStatus(GisWarningStatusEnum.PENDING.getCode());
    record.setWarningContent(offlineWarningContent(rule, device, target, triggerTime));
    recordMapper.insert(record);

    GisNotificationLog log = new GisNotificationLog();
    log.setBizType("WARNING");
    log.setBizId(record.getWarningId());
    log.setNotifyChannel(GisNotificationChannelEnum.SYSTEM.getCode());
    log.setContent(StringUtils.blankToDefault(record.getWarningContent(), record.getWarningTitle()));
    log.setSendStatus(GisNotificationSendStatusEnum.PENDING.getCode());
    notificationLogMapper.insert(log);
    return 1;
}
```

Add content helper methods:

```java
private String offlineWarningContent(GisWarningRuleVo rule, GisMonitorDeviceVo device,
                                     GisMonitorTargetContext target, LocalDateTime triggerTime) {
    String template = StringUtils.blankToDefault(rule.getContentTemplate(),
        "{enterpriseName}-{targetName}（{targetCode}）设备({deviceCode})于{triggerTime}离线，最近上报时间：{lastCollectTime}");
    return templateRenderer.render(template, Map.ofEntries(
        Map.entry("ruleName", value(rule.getRuleName())),
        Map.entry("warningLevel", value(rule.getWarningLevel())),
        Map.entry("warningType", "DEVICE_OFFLINE"),
        Map.entry("enterpriseName", value(target.enterpriseName())),
        Map.entry("targetType", value(target.targetType())),
        Map.entry("targetName", value(target.targetName())),
        Map.entry("targetCode", value(target.targetCode())),
        Map.entry("deviceName", value(device.getDeviceName())),
        Map.entry("deviceCode", value(device.getDeviceCode())),
        Map.entry("healthStatus", "OFFLINE"),
        Map.entry("triggerTime", WARNING_TIME_FORMATTER.format(triggerTime)),
        Map.entry("lastCollectTime", device.getLastCollectTime() == null ? "无" : WARNING_TIME_FORMATTER.format(device.getLastCollectTime())),
        Map.entry("durationMinutes", value(rule.getDurationMinutes()))
    ));
}

private String value(Object value) {
    return value == null ? "" : String.valueOf(value);
}
```

Implement `handleDeviceOnline(...)`:

```java
@Override
@Transactional(rollbackFor = Exception.class)
public int handleDeviceOnline(Long deviceId, LocalDateTime recoverTime) {
    if (deviceId == null) {
        return 0;
    }
    LocalDateTime closeTime = recoverTime == null ? LocalDateTime.now() : recoverTime;
    int closedCount = 0;
    for (GisWarningRecord open : recordMapper.selectOpenOfflineWarningsByDeviceId(deviceId)) {
        GisWarningRecord update = new GisWarningRecord();
        update.setWarningId(open.getWarningId());
        update.setWarningStatus(GisWarningStatusEnum.CLOSED.getCode());
        update.setCloseTime(closeTime);
        update.setLatestTriggerTime(closeTime);
        update.setRemark("设备恢复在线自动关闭");
        recordMapper.updateById(update);
        closedCount++;
    }
    return closedCount;
}
```

- [x] **Step 7: Wire monitor device status refresh**

In `GisMonitorDeviceServiceImpl`, inject:

```java
private final IGisDeviceStatusWarningEvaluateService deviceStatusWarningEvaluateService;
```

In `refreshAllHealthStatus()`, after the loop:

```java
deviceStatusWarningEvaluateService.evaluateOfflineRules(now);
```

In `updateHealthStatusWithoutDataPermission(...)`, when status changes to `ONLINE`, call:

```java
deviceStatusWarningEvaluateService.handleDeviceOnline(device.getDeviceId(), LocalDateTime.now());
```

Keep status log writing unchanged.

- [x] **Step 8: Run device status tests**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisDeviceStatusWarningEvaluateServiceImplTest,GisDeviceStatusServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [x] **Step 9: Commit device status warning changes**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisDeviceStatusWarningEvaluateService.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceStatusWarningEvaluateServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDeviceMapper.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisWarningRecordMapper.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceStatusWarningEvaluateServiceImplTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceStatusServiceImplTest.java
git commit -m "update(gis): 增加设备状态规则预警"
```

---

### Task 5: 前端规则配置动态表单和预警内容展示

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/constants/dict-enum.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/_shared/options.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/warning-rule/model.d.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/warning-record/model.d.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/warning-rule/index.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/warning-record/__tests__/warning-record-schema.test.ts`

**Interfaces:**
- Consumes: `GisWarningRuleVO.ruleScope/contentTemplate`
- Consumes: `GisWarningRecordVO.warningContent`
- Produces: Warning rule form with dynamic fields by `ruleScope` and `conditionType`

- [x] **Step 1: Write failing warning rule schema test**

In `warning-rule-schema.test.ts`, add:

```ts
it('supports unified rule scope, dynamic threshold fields, and content template', () => {
  const source = readFileSync(viewPath, 'utf8');

  expect(source).toContain("fieldName: 'ruleScope'");
  expect(source).toContain('gisWarningRuleScopeOptions');
  expect(source).toContain('metricFieldDependencies');
  expect(source).toContain('thresholdValueDependencies');
  expect(source).toContain('thresholdRangeDependencies');
  expect(source).toContain('durationMinutesDependencies');
  expect(source).toContain("fieldName: 'contentTemplate'");
  expect(source).toContain('预警内容模板');
  expect(source).toContain('{enterpriseName}');
  expect(source).toContain('{metricValue}');
  expect(source).toContain('{lastCollectTime}');
});
```

Update the existing metric selector test:

```ts
expect(source).toContain("target: 'deviceMetricConfig'");
expect(source).toContain("valueField: 'metricCode'");
expect(source).toContain("ruleScope: 'METRIC_DATA'");
```

- [x] **Step 2: Write failing warning record schema test**

Create or update `warning-record-schema.test.ts`:

```ts
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

import { describe, expect, it } from 'vitest';

const viewPath = resolve(__dirname, '../index.vue');
const modelPath = resolve(__dirname, '../../../../api/gis/warning-record/model.d.ts');

describe('warning record schema', () => {
  it('shows rendered warning content', () => {
    const model = readFileSync(modelPath, 'utf8');
    const view = readFileSync(viewPath, 'utf8');

    expect(model).toContain('warningContent?: string');
    expect(view).toContain('warningContent');
    expect(view).toContain('预警内容');
  });
});
```

- [x] **Step 3: Run frontend tests and confirm failure**

Run in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
pnpm exec vitest run --dom src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts src/views/gisControl/warning-record/__tests__/warning-record-schema.test.ts
```

Expected: FAIL because fields and dynamic dependencies do not exist.

- [x] **Step 4: Add frontend types and dict enum**

In `src/constants/dict-enum.ts`, add:

```ts
GIS_WARNING_RULE_SCOPE = 'gis_warning_rule_scope',
```

In `src/api/gis/warning-rule/model.d.ts`, add:

```ts
ruleScope?: string;
contentTemplate?: string;
```

In `src/api/gis/warning-record/model.d.ts`, add:

```ts
warningContent?: string;
```

- [x] **Step 5: Update warning rule page imports and options**

In `src/views/gisControl/_shared/options.ts`, add:

```ts
export const gisWarningRuleScopeOptions = getDictOptions(DictEnum.GIS_WARNING_RULE_SCOPE);
```

In `warning-rule/index.vue`, import rule scope options from `_shared/options`:

```ts
gisWarningRuleScopeOptions,
```

- [x] **Step 6: Add dynamic dependency helpers**

In `warning-rule/index.vue`, add:

```ts
const METRIC_DATA = 'METRIC_DATA';
const DEVICE_STATUS = 'DEVICE_STATUS';

function isMetricRule(model: Record<string, any>) {
  return (model.ruleScope || METRIC_DATA) === METRIC_DATA;
}

function isDeviceStatusRule(model: Record<string, any>) {
  return model.ruleScope === DEVICE_STATUS;
}

const metricFieldDependencies = {
  show: isMetricRule,
  triggerFields: ['ruleScope'],
};

const thresholdValueDependencies = {
  show: (model: Record<string, any>) =>
    isMetricRule(model) && ['GT', 'LT', 'CONTINUOUS_EXCEEDED', 'DURATION_EXCEEDED'].includes(model.conditionType),
  triggerFields: ['ruleScope', 'conditionType'],
};

const thresholdRangeDependencies = {
  show: (model: Record<string, any>) => isMetricRule(model) && model.conditionType === 'OUT_OF_RANGE',
  triggerFields: ['ruleScope', 'conditionType'],
};

const durationMinutesDependencies = {
  show: (model: Record<string, any>) =>
    (isDeviceStatusRule(model) && model.conditionType === 'OFFLINE')
    || (isMetricRule(model) && ['CONTINUOUS_EXCEEDED', 'DURATION_EXCEEDED'].includes(model.conditionType)),
  triggerFields: ['ruleScope', 'conditionType'],
};
```

- [x] **Step 7: Update warning rule form schema**

Add rule scope field before metric code:

```ts
{ component: 'RadioGroup', componentProps: { buttonStyle: 'solid', options: gisWarningRuleScopeOptions, optionType: 'button' }, defaultValue: 'METRIC_DATA', fieldName: 'ruleScope', label: '规则范围', rules: 'selectRequired' },
```

Update metric field:

```ts
{ component: 'GisRelationSelector', componentProps: metricCodeSelectorProps, dependencies: metricFieldDependencies, fieldName: 'metricCode', label: '指标编码', rules: 'selectRequired' },
```

Update threshold fields:

```ts
{ component: 'InputNumber', dependencies: thresholdValueDependencies, fieldName: 'thresholdValue', label: '阈值' },
{ component: 'InputNumber', dependencies: thresholdRangeDependencies, fieldName: 'thresholdMin', label: '最小阈值' },
{ component: 'InputNumber', dependencies: thresholdRangeDependencies, fieldName: 'thresholdMax', label: '最大阈值' },
{ component: 'InputNumber', dependencies: durationMinutesDependencies, fieldName: 'durationMinutes', label: '持续分钟' },
```

Add content template textarea before remark:

```ts
{
  component: 'Textarea',
  componentProps: {
    rows: 4,
    placeholder: '{enterpriseName}-{targetName}（{targetCode}）({deviceCode})【{metricName}】于{triggerTime}数值异常，监测值：{metricValue}{conditionText}{thresholdDesc}',
  },
  fieldName: 'contentTemplate',
  formItemClass: 'col-span-2 items-start',
  label: '预警内容模板',
},
{
  component: 'Textarea',
  componentProps: {
    disabled: true,
    rows: 3,
    value: '通用：{enterpriseName} {targetName} {targetCode} {deviceName} {deviceCode} {triggerTime}\\n指标：{metricName} {metricCode} {metricValue} {thresholdValue} {thresholdMin} {thresholdMax} {conditionText} {thresholdDesc}\\n设备：{healthStatus} {lastCollectTime} {durationMinutes}',
  },
  dependencies: { show: () => true, triggerFields: [''] },
  fieldName: '__templateVariables',
  formItemClass: 'col-span-2 items-start',
  label: '模板变量',
},
```

- [x] **Step 8: Update columns and detail fields**

Add columns:

```ts
{ field: 'ruleScope', formatter: formatGisOption(gisWarningRuleScopeOptions), minWidth: 120, title: '规则范围' },
```

Add detail fields:

```ts
{ field: 'ruleScope', formatter: (value) => renderGisOption(gisWarningRuleScopeOptions, value), label: '规则范围' },
{ field: 'contentTemplate', label: '预警内容模板', span: 2 },
```

Keep the existing `metricCode` detail item unchanged; device status rules display it as an empty value.

- [x] **Step 9: Update warning record page**

In `warning-record/index.vue`, add `warningContent` to the detail fields:

```ts
{ field: 'warningContent', label: '预警内容', span: 2 },
```

Keep the existing `warningTitle` list column unchanged and do not add a wide `warningContent` list column.

- [x] **Step 10: Run frontend tests and type filter**

Run:

```bash
pnpm exec vitest run --dom src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts src/views/gisControl/warning-record/__tests__/warning-record-schema.test.ts src/views/gisControl/phase3/__tests__/phase3-contract.test.ts
set +e
output=$(pnpm exec vue-tsc --noEmit --skipLibCheck --pretty false --ignoreDeprecations 6.0 2>&1 | rg "src/(views/gisControl/warning-rule|views/gisControl/warning-record|api/gis/warning-rule|api/gis/warning-record|constants/dict-enum)")
rc=$?
printf '%s' "$output"
if [ "$rc" -eq 1 ]; then exit 0; fi
exit "$rc"
git diff --check
```

Expected: Vitest PASS, type filter empty, `git diff --check` no output.

- [x] **Step 11: Commit frontend changes**

```bash
git add src/constants/dict-enum.ts \
  src/views/gisControl/_shared/options.ts \
  src/api/gis/warning-rule/model.d.ts \
  src/api/gis/warning-record/model.d.ts \
  src/views/gisControl/warning-rule/index.vue \
  src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts \
  src/views/gisControl/warning-record/index.vue \
  src/views/gisControl/warning-record/__tests__/warning-record-schema.test.ts
git commit -m "update(gis): 优化预警规则动态配置"
```

---

### Task 6: 综合验证、复盘和台账收口

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/plans/2026-07-22-gis-warning-rule-unified-scope.md`

**Interfaces:**
- Consumes: Task 1-5 commits and verification output.
- Produces: `GIS-CHANGE-0102` 状态收口，三期台账记录实现提交和验证命令。

- [x] **Step 1: Run combined backend verification**

Run in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisPhase3SqlPolicyTest,GisWarningServiceImplTest,GisMonitorDataWriteServiceImplTest,GisDeviceStatusServiceImplTest,GisDeviceStatusWarningEvaluateServiceImplTest,GisDashboardServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS. Record number of tests run.

- [x] **Step 2: Run backend compile and static checks**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
git diff --check
rg -n "selectEnabledRules\\(" ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis /dev/null
```

Expected: compile PASS, `git diff --check` no output, old mapper method scan no output.

- [x] **Step 3: Run combined frontend verification**

Run in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
pnpm exec vitest run --dom src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts src/views/gisControl/warning-record/__tests__/warning-record-schema.test.ts src/views/gisControl/phase3/__tests__/phase3-contract.test.ts
set +e
output=$(pnpm exec vue-tsc --noEmit --skipLibCheck --pretty false --ignoreDeprecations 6.0 2>&1 | rg "src/(views/gisControl/warning-rule|views/gisControl/warning-record|api/gis/warning-rule|api/gis/warning-record|constants/dict-enum)")
rc=$?
printf '%s' "$output"
if [ "$rc" -eq 1 ]; then exit 0; fi
exit "$rc"
git diff --check
```

Expected: Vitest PASS, typecheck filtered output empty, `git diff --check` no output.

- [x] **Step 4: Update GIS design change record**

In `docs/superpowers/GIS-DESIGN-CHANGES.md`, change `GIS-CHANGE-0102` result and status to:

```md
已完成统一预警规则范围、设备状态规则评估、预警内容模板、前端动态字段和预警内容展示；指标数据规则继续按标准指标编码匹配，设备离线按设备状态规则的持续分钟触发；后端与前端目标测试通过
```

Status: `✅ 已处理`.

- [x] **Step 5: Update phase3 ledger**

In `docs/superpowers/gis-phase3/README.md`, update or add a `预警增强` row:

```md
| 预警增强 | 统一规则范围和内容模板 | 预警规则统一支持指标数据和设备状态，设备离线按规则持续分钟触发，预警内容按模板变量渲染，规则页面按条件动态展示阈值字段 | [设计](../specs/2026-07-22-gis-warning-rule-unified-scope-design.md) / [计划](../plans/2026-07-22-gis-warning-rule-unified-scope.md) / [GIS-CHANGE-0102](../GIS-DESIGN-CHANGES.md) | 后端本轮提交；前端仓库本轮提交 | 后端目标测试、前端聚焦测试、类型过滤和前后端 `git diff --check` 通过 | ✅ 已完成 |
```

Append one validation row under `验收记录` with commands and results from Steps 1-3.

- [x] **Step 6: Append pitfall record**

Append to `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`:

```md
## 2026-07-22 设备状态预警不能伪造成指标预警

**现象**：设备离线由定时任务根据 `lastCollectTime` 判断，和具体指标编码无关。如果强行把离线塞进指标规则，会导致规则页面展示指标编码和阈值等无关字段，且离线持续时间无法按规则配置。

**根因**：预警规则最初只围绕监测数据写入后的指标评估设计，设备健康状态刷新链路只写状态日志，没有进入规则评估模型。

**解决方案**：预警规则增加 `ruleScope` 区分指标数据和设备状态。指标数据规则继续按 `metricCode` 匹配；设备离线按 `DEVICE_STATUS + OFFLINE` 规则和 `durationMinutes` 判断。两类规则共用预警记录、内容模板、通知和处置闭环。

**相关文件**：`GisWarningRuleMapper.java`、`GisWarningEvaluateServiceImpl.java`、`GisDeviceStatusWarningEvaluateServiceImpl.java`、`GisMonitorDeviceServiceImpl.java`、`warning-rule/index.vue`
```

- [x] **Step 7: Update GIS skill progress**

In `.codex/skills/gis/SKILL.md`, append current progress:

```md
- 2026-07-22：GIS 三期预警规则统一范围完成；`ruleScope=METRIC_DATA` 规则按标准指标编码触发，`ruleScope=DEVICE_STATUS` 规则按设备状态触发，设备离线持续分钟和预警内容模板均由规则配置决定。
```

Append known issue:

```md
- 设备离线、故障等设备本身预警不能伪造成指标规则；必须通过 `DEVICE_STATUS` 规则范围评估，指标规则仍只按 `METRIC_DATA + metricCode` 匹配。
```

- [x] **Step 8: Mark plan checklist complete and commit docs**

Mark all plan checkboxes complete after verification. Then run:

```bash
git diff --check
git status --short
git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase3/README.md docs/superpowers/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md docs/superpowers/plans/2026-07-22-gis-warning-rule-unified-scope.md
git commit -m "docs(gis): 收口统一预警规则范围台账"
```

---

## Final Verification Checklist

- [x] `gis_warning_rule` 包含 `rule_scope/content_template`。
- [x] `gis_warning_record` 包含 `warning_content`。
- [x] 指标规则查询只匹配 `METRIC_DATA + metricCode`。
- [x] 设备状态规则查询只匹配 `DEVICE_STATUS + conditionType`。
- [x] 设备离线按规则 `durationMinutes` 触发预警。
- [x] 设备恢复在线会关闭未闭环离线预警。
- [x] 指标预警和设备状态预警都渲染 `warningContent`。
- [x] 前端规则页按规则范围和条件类型动态展示字段。
- [x] 前端预警记录详情展示预警内容。
- [x] 后端目标测试通过。
- [x] 前端聚焦 Vitest 通过。
- [x] 前端触达路径 typecheck 过滤无诊断。
- [x] 前后端 `git diff --check` 通过。
