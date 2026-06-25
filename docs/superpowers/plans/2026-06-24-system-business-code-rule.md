# System Business Code Rule Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a system-managed business code rule configuration module with preview and formal code generation APIs for other modules.

**Architecture:** Store rule metadata, ordered rule segments, and sequence state in `sys_` tables. `ruoyi-system` owns management CRUD, preview, and generate behavior; `ruoyi-api` exposes `BusinessCodeService` for other modules. `nanda-gis-web` adds the system management page using existing Vben table/modal patterns.

**Tech Stack:** JDK 25, Spring Boot, MyBatis-Plus, MapStruct Plus, RuoYi-Vue-Plus system module, Vue 3, TypeScript, Vben Admin 5, Antdv Next, Vitest.

## Global Constraints

- Tables for this feature use the `sys_` prefix and live under system management, not GIS.
- Formal number generation is exposed to other modules through `ruoyi-api`.
- `preview` must not advance sequence state.
- `generate` must advance sequence state and reject disabled rules.
- Random code segment is limited to one per rule.
- First version keeps `gap_fill_enabled` as persisted configuration but does not implement a compensation pool.
- Do not overwrite unrelated existing documentation changes.
- Backend Java code must use JDK 25-compatible syntax and project conventions.
- Frontend code lives in sibling repository `nanda-gis-web`; obtain write permission before editing it if the sandbox blocks writes.

---

## File Structure

Backend create:

- `ruoyi-api/src/main/java/org/dromara/system/api/BusinessCodeService.java`: public service API consumed by other backend modules.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/SysBusinessCodeRule.java`: rule entity.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/SysBusinessCodeSegment.java`: segment entity.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/SysBusinessCodeSequence.java`: sequence state entity.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysBusinessCodeRuleBo.java`: rule save/query BO, includes `segments`.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysBusinessCodeSegmentBo.java`: segment BO.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysBusinessCodePreviewBo.java`: preview request, includes draft rule and field values.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysBusinessCodeGenerateBo.java`: formal generation request.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/vo/SysBusinessCodeRuleVo.java`: rule VO, includes `segments`.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/vo/SysBusinessCodeSegmentVo.java`: segment VO.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/enums/SysBusinessCodeSegmentTypeEnum.java`: segment type validation.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/enums/SysBusinessCodeDateFormatEnum.java`: supported date formats.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/mapper/SysBusinessCodeRuleMapper.java`: rule mapper.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/mapper/SysBusinessCodeSegmentMapper.java`: segment mapper.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/mapper/SysBusinessCodeSequenceMapper.java`: sequence mapper with lock query.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/ISysBusinessCodeRuleService.java`: management and generation service contract.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysBusinessCodeRuleServiceImpl.java`: CRUD, validation, preview, and generate implementation.
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/controller/system/SysBusinessCodeRuleController.java`: REST controller.
- `ruoyi-modules/ruoyi-system/src/main/resources/mapper/system/SysBusinessCodeSequenceMapper.xml`: sequence row lock query using `for update`.
- `ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/SysBusinessCodeRuleServiceImplTest.java`: unit tests around validation, preview, and generation.

Backend modify:

- `script/sql/ry_vue.sql`: add three tables, menu entries, and dict data.

Frontend create in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

- `apps/web-antd/src/api/system/business-code-rule/index.ts`: API functions.
- `apps/web-antd/src/api/system/business-code-rule/model.d.ts`: TypeScript models.
- `apps/web-antd/src/views/system/business-code-rule/index.vue`: list page.
- `apps/web-antd/src/views/system/business-code-rule/business-code-rule-modal.vue`: add/edit modal with segment editor and preview.
- `apps/web-antd/src/views/system/business-code-rule/data.ts`: table/search/schema constants.
- `apps/web-antd/src/views/system/business-code-rule/__tests__/business-code-rule-schema.test.ts`: form schema and segment utility tests.

Frontend modify:

- `packages/constants/src/dict-enum.ts`: add `SYS_BUSINESS_CODE_SEGMENT_TYPE`.

---

### Task 1: Backend Generation Kernel and Tests

**Files:**
- Create: `ruoyi-api/src/main/java/org/dromara/system/api/BusinessCodeService.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/enums/SysBusinessCodeSegmentTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/enums/SysBusinessCodeDateFormatEnum.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/SysBusinessCodeRule.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/SysBusinessCodeSegment.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/SysBusinessCodeSequence.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysBusinessCodeSegmentBo.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysBusinessCodeRuleBo.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysBusinessCodePreviewBo.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysBusinessCodeGenerateBo.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/vo/SysBusinessCodeSegmentVo.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/vo/SysBusinessCodeRuleVo.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/mapper/SysBusinessCodeRuleMapper.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/mapper/SysBusinessCodeSegmentMapper.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/mapper/SysBusinessCodeSequenceMapper.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/resources/mapper/system/SysBusinessCodeSequenceMapper.xml`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/ISysBusinessCodeRuleService.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysBusinessCodeRuleServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/SysBusinessCodeRuleServiceImplTest.java`

**Interfaces:**
- Produces: `BusinessCodeService.previewCode(String businessType, Map<String, Object> fieldValues): String`
- Produces: `BusinessCodeService.generateCode(String businessType, Map<String, Object> fieldValues): String`
- Produces: `ISysBusinessCodeRuleService.previewCode(SysBusinessCodePreviewBo bo): String`
- Produces: `ISysBusinessCodeRuleService.generateCode(SysBusinessCodeGenerateBo bo): String`

- [ ] **Step 1: Write the failing generation tests**

Create `SysBusinessCodeRuleServiceImplTest.java` with tests covering draft preview, random segment validation, missing field validation, disabled rule generation, and sequence increment. Start with the following test names:

```java
@Test
void previewCodeUsesDraftSegmentsWithoutAdvancingSequence() {
    SysBusinessCodePreviewBo bo = previewBo("ENTERPRISE");
    bo.setRule(ruleBo("ENTERPRISE", "ENT_RULE", "企业编号", "-",
        List.of(constant(1, "ENT"), date(2, "yyyyMMdd"), sequence(3, 4, 1L, 1L))));

    String result = service.previewCode(bo);

    assertThat(result).startsWith("ENT-");
    assertThat(result).endsWith("-0001");
    verify(sequenceMapper, never()).insert(any());
}

@Test
void validateRejectsMultipleRandomSegments() {
    SysBusinessCodeRuleBo bo = ruleBo("MARKER", "MARKER_RULE", "标注编号", "-",
        List.of(random(1, 4), random(2, 6)));

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessageContaining("随机码段最多只能配置一个");
}

@Test
void generateCodeRejectsMissingBusinessField() {
    savedEnabledRule("OUTFALL", List.of(constant(1, "OF"), field(2, "outfallCode")));

    SysBusinessCodeGenerateBo bo = new SysBusinessCodeGenerateBo();
    bo.setBusinessType("OUTFALL");
    bo.setFieldValues(Map.of());

    assertThatThrownBy(() -> service.generateCode(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessageContaining("业务对象字段不能为空");
}

@Test
void generateCodeRejectsDisabledRule() {
    savedRule("PIPELINE", "1", List.of(constant(1, "PL")));

    SysBusinessCodeGenerateBo bo = generateBo("PIPELINE", Map.of());

    assertThatThrownBy(() -> service.generateCode(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessageContaining("编码规则已禁用");
}

@Test
void generateCodeAdvancesSequence() {
    savedEnabledRule("POOL", List.of(constant(1, "POOL"), sequence(2, 3, 5L, 2L)));
    when(sequenceMapper.selectByRuleIdForUpdate(1L, "DEFAULT")).thenReturn(null);
    when(sequenceMapper.insert(any(SysBusinessCodeSequence.class))).thenReturn(1);

    String result = service.generateCode(generateBo("POOL", Map.of()));

    assertThat(result).isEqualTo("POOL-005");
    verify(sequenceMapper).insert(argThat(sequence -> sequence.getCurrentValue().equals(5L)));
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-system -Dtest=SysBusinessCodeRuleServiceImplTest test
```

Expected: FAIL because `SysBusinessCodeRuleServiceImplTest` or production types do not exist.

- [ ] **Step 3: Add minimal domain, enum, mapper, and service implementation**

Implement the entities using `BaseEntity`, `@TableName`, `@TableId`, `@TableLogic`, Lombok `@Data`, and JavaDoc. Use segment type codes:

```java
RANDOM("RANDOM", "随机码"),
CONSTANT("CONSTANT", "常量"),
SYSTEM_DATE("SYSTEM_DATE", "系统日期"),
BUSINESS_FIELD("BUSINESS_FIELD", "业务对象字段"),
SEQUENCE("SEQUENCE", "流水号");
```

Implement date formats:

```java
YYYYMMDD("yyyyMMdd"),
YYYY_MM_DD("yyyy-MM-dd"),
YYYYMM("yyyyMM"),
YYYY("yyyy"),
YYMMDD("yyMMdd"),
YYYYMMDDHHMMSS("yyyyMMddHHmmss");
```

Implement `SysBusinessCodeRuleServiceImpl` helpers:

```java
private String buildCode(SysBusinessCodeRuleBo rule, Map<String, Object> fieldValues, boolean advanceSequence) {
    validateRule(rule);
    List<SysBusinessCodeSegmentBo> segments = normalizeSegments(rule.getSegments());
    StringBuilder builder = new StringBuilder();
    for (SysBusinessCodeSegmentBo segment : segments) {
        if (segment.getSegmentOrder() > 1) {
            builder.append(StringUtils.defaultIfBlank(segment.getCurSeparator(), rule.getDefaultSeparator()));
        }
        builder.append(resolveSegment(rule, segment, fieldValues, advanceSequence));
    }
    return builder.toString();
}
```

Use `SecureRandom` for random segments and `DateTimeFormatter.ofPattern(format).format(LocalDateTime.now())` for system date segments.

- [ ] **Step 4: Run test to verify it passes**

Run the same Maven test command.

Expected: `Tests run: 5, Failures: 0, Errors: 0`.

- [ ] **Step 5: Commit**

```bash
git add ruoyi-api/src/main/java/org/dromara/system/api/BusinessCodeService.java \
  ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system \
  ruoyi-modules/ruoyi-system/src/main/resources/mapper/system/SysBusinessCodeSequenceMapper.xml \
  ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/SysBusinessCodeRuleServiceImplTest.java
git commit -m "feat: 新增系统业务编码生成内核"
```

---

### Task 2: Backend Management CRUD, SQL, and Controller

**Files:**
- Modify: files created in Task 1 service and BO/VO classes.
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/controller/system/SysBusinessCodeRuleController.java`
- Modify: `script/sql/ry_vue.sql`
- Test: `ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/SysBusinessCodeRuleServiceImplTest.java`

**Interfaces:**
- Consumes: Task 1 service methods.
- Produces: REST endpoints under `/system/business-code-rule`.
- Produces: SQL tables `sys_business_code_rule`, `sys_business_code_segment`, `sys_business_code_sequence`.

- [ ] **Step 1: Add failing CRUD tests**

Extend `SysBusinessCodeRuleServiceImplTest.java` with:

```java
@Test
void insertByBoRejectsDuplicateRuleCode() {
    SysBusinessCodeRuleBo bo = ruleBo("ENTERPRISE", "ENT_RULE", "企业编号", "-", List.of(constant(1, "ENT")));
    when(ruleMapper.lambda()).thenReturn(ruleChain);
    when(ruleChain.eq(SysBusinessCodeRule::getRuleCode, "ENT_RULE")).thenReturn(ruleChain);
    when(ruleChain.neIfPresent(SysBusinessCodeRule::getRuleId, null)).thenReturn(ruleChain);
    when(ruleChain.exists()).thenReturn(true);

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessageContaining("规则编码已存在");
}

@Test
void deleteWithValidByIdsDeletesSegmentsBeforeRules() {
    when(ruleMapper.selectByIds(List.of(1L))).thenReturn(List.of(ruleEntity(1L, "ENT_RULE")));
    when(segmentMapper.delete(any())).thenReturn(1);
    when(ruleMapper.deleteByIds(List.of(1L))).thenReturn(1);

    Boolean result = service.deleteWithValidByIds(List.of(1L), true);

    assertThat(result).isTrue();
    verify(segmentMapper).delete(any());
    verify(ruleMapper).deleteByIds(List.of(1L));
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-system -Dtest=SysBusinessCodeRuleServiceImplTest test
```

Expected: FAIL because duplicate check or delete ordering is not implemented.

- [ ] **Step 3: Implement CRUD service and controller**

Controller methods:

```java
@SaCheckPermission("system:businessCodeRule:list")
@GetMapping("/list")
public R<PageResult<SysBusinessCodeRuleVo>> list(SysBusinessCodeRuleBo bo, PageQuery pageQuery)

@SaCheckPermission("system:businessCodeRule:query")
@GetMapping("/{ruleId}")
public R<SysBusinessCodeRuleVo> getInfo(@PathVariable Long ruleId)

@SaCheckPermission("system:businessCodeRule:add")
@Log(title = "业务编码规则", businessType = BusinessType.INSERT)
@RepeatSubmit
@PostMapping
public R<Void> add(@Validated(AddGroup.class) @RequestBody SysBusinessCodeRuleBo bo)

@SaCheckPermission("system:businessCodeRule:edit")
@Log(title = "业务编码规则", businessType = BusinessType.UPDATE)
@RepeatSubmit
@PutMapping
public R<Void> edit(@Validated(EditGroup.class) @RequestBody SysBusinessCodeRuleBo bo)

@SaCheckPermission("system:businessCodeRule:status")
@Log(title = "业务编码规则", businessType = BusinessType.UPDATE)
@PutMapping("/status")
public R<Void> status(@RequestBody SysBusinessCodeRuleBo bo)

@SaCheckPermission("system:businessCodeRule:remove")
@Log(title = "业务编码规则", businessType = BusinessType.DELETE)
@DeleteMapping("/{ruleIds}")
public R<Void> remove(@PathVariable Long[] ruleIds)

@PostMapping("/preview")
public R<String> preview(@RequestBody SysBusinessCodePreviewBo bo)

@PostMapping("/generate")
public R<String> generate(@RequestBody SysBusinessCodeGenerateBo bo)
```

Service rules:

- `businessType` and `ruleCode` are both unique.
- Insert fills default status `0`, default separator `-`, and normalized segment order.
- Update deletes old segments by rule ID and reinserts submitted segments in order.
- Delete removes segments and sequence state before deleting rule rows.

- [ ] **Step 4: Add SQL**

Append SQL to `script/sql/ry_vue.sql` near `sys_config` and `sys_menu` sections:

```sql
drop table if exists sys_business_code_rule;
create table sys_business_code_rule
(
    rule_id           bigint       not null comment '规则ID',
    business_type     varchar(64)  not null comment '业务类型',
    rule_code         varchar(64)  not null comment '规则编码',
    rule_name         varchar(128) not null comment '规则名称',
    default_separator varchar(8)   not null default '-' comment '默认段间分隔符',
    show_on_add       char(1)      not null default 'Y' comment '是否新增显示，Y是 N否',
    allow_edit        char(1)      not null default 'Y' comment '是否允许修改，Y是 N否',
    status            char(1)      not null default '0' comment '使用状态，0启用，1禁用',
    remark            varchar(500) null comment '备注',
    create_dept       bigint       null comment '创建部门',
    create_by         bigint       null comment '创建者',
    create_time       datetime     null comment '创建时间',
    update_by         bigint       null comment '更新者',
    update_time       datetime     null comment '更新时间',
    del_flag          char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (rule_id),
    unique key uk_sys_business_code_rule_type (business_type),
    unique key uk_sys_business_code_rule_code (rule_code)
) comment = '系统业务编码规则表';

drop table if exists sys_business_code_segment;
create table sys_business_code_segment
(
    segment_id        bigint       not null comment '段ID',
    rule_id           bigint       not null comment '规则ID',
    segment_order     int          not null comment '段序号',
    segment_type      varchar(32)  not null comment '段类型',
    cur_separator     varchar(8)   null comment '当前段前分隔符',
    random_length     int          null comment '随机码长度',
    constant_value    varchar(128) null comment '常量值',
    date_format       varchar(32)  null comment '日期格式',
    field_key         varchar(64)  null comment '业务对象字段名',
    sequence_length   int          null comment '流水号长度',
    sequence_start    bigint       null comment '流水号起始值',
    sequence_step     bigint       null comment '流水号步长',
    gap_fill_enabled  char(1)      not null default 'N' comment '是否断号补偿，Y是 N否',
    create_dept       bigint       null comment '创建部门',
    create_by         bigint       null comment '创建者',
    create_time       datetime     null comment '创建时间',
    update_by         bigint       null comment '更新者',
    update_time       datetime     null comment '更新时间',
    primary key (segment_id),
    key idx_sys_business_code_segment_rule_id (rule_id)
) comment = '系统业务编码规则段表';

drop table if exists sys_business_code_sequence;
create table sys_business_code_sequence
(
    sequence_id   bigint      not null comment '流水状态ID',
    rule_id       bigint      not null comment '规则ID',
    sequence_key  varchar(64) not null default 'DEFAULT' comment '流水维度键',
    current_value bigint      not null comment '当前流水值',
    create_time   datetime    null comment '创建时间',
    update_time   datetime    null comment '更新时间',
    primary key (sequence_id),
    unique key uk_sys_business_code_sequence_rule_key (rule_id, sequence_key)
) comment = '系统业务编码流水状态表';

insert into sys_menu values(1761400000000000124, '业务编码规则', 1761400000000000001, 12, 'business-code-rule', 'system/business-code-rule/index', '', 'N', 'Y', 'C', '0', '0', 'system:businessCodeRule:list', 'number', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '业务编码规则菜单');
insert into sys_menu values(1761400000000001066, '业务编码规则查询', 1761400000000000124, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:businessCodeRule:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001067, '业务编码规则新增', 1761400000000000124, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:businessCodeRule:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001068, '业务编码规则修改', 1761400000000000124, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:businessCodeRule:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001069, '业务编码规则删除', 1761400000000000124, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:businessCodeRule:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001070, '业务编码规则导出', 1761400000000000124, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:businessCodeRule:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001071, '业务编码规则状态', 1761400000000000124, 6, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:businessCodeRule:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
```

- [ ] **Step 5: Run backend verification**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-system -Dtest=SysBusinessCodeRuleServiceImplTest test
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-system -am -DskipTests=true compile
```

Expected: targeted tests pass and system module compile exits 0.

- [ ] **Step 6: Commit**

```bash
git add ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system \
  ruoyi-modules/ruoyi-system/src/main/resources/mapper/system \
  ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/SysBusinessCodeRuleServiceImplTest.java \
  script/sql/ry_vue.sql
git commit -m "feat: 新增系统业务编码规则接口"
```

---

### Task 3: Frontend System Management Page

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/system/business-code-rule/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/system/business-code-rule/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/system/business-code-rule/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/system/business-code-rule/business-code-rule-modal.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/system/business-code-rule/data.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/system/business-code-rule/__tests__/business-code-rule-schema.test.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/packages/constants/src/dict-enum.ts`

**Interfaces:**
- Consumes: Task 2 REST endpoints.
- Produces: system page component path `system/business-code-rule/index`.

- [ ] **Step 1: Write failing frontend schema tests**

Create `business-code-rule-schema.test.ts`:

```ts
import { describe, expect, it } from 'vitest';

import {
  createDefaultSegment,
  normalizeSegments,
  validateRandomSegmentCount,
} from '../data';

describe('business code rule segment helpers', () => {
  it('creates one default segment', () => {
    expect(createDefaultSegment(1)).toMatchObject({
      segmentOrder: 1,
      segmentType: 'CONSTANT',
      curSeparator: '',
    });
  });

  it('normalizes segment order after deleting a row', () => {
    const rows = normalizeSegments([
      { segmentOrder: 1, segmentType: 'CONSTANT', constantValue: 'A' },
      { segmentOrder: 3, segmentType: 'SEQUENCE', sequenceLength: 4 },
    ]);

    expect(rows.map((row) => row.segmentOrder)).toEqual([1, 2]);
  });

  it('rejects multiple random segments', () => {
    expect(
      validateRandomSegmentCount([
        { segmentOrder: 1, segmentType: 'RANDOM', randomLength: 4 },
        { segmentOrder: 2, segmentType: 'RANDOM', randomLength: 6 },
      ]),
    ).toBe('随机码段最多只能配置一个');
  });
});
```

- [ ] **Step 2: Run test to verify it fails**

Run from `nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/system/business-code-rule/__tests__/business-code-rule-schema.test.ts
```

Expected: FAIL because `../data` helpers do not exist.

- [ ] **Step 3: Implement API and models**

`model.d.ts` exports:

```ts
export interface SysBusinessCodeSegment {
  segmentId?: number;
  ruleId?: number;
  segmentOrder: number;
  segmentType: 'RANDOM' | 'CONSTANT' | 'SYSTEM_DATE' | 'BUSINESS_FIELD' | 'SEQUENCE';
  curSeparator?: string;
  randomLength?: number;
  constantValue?: string;
  dateFormat?: string;
  fieldKey?: string;
  sequenceLength?: number;
  sequenceStart?: number;
  sequenceStep?: number;
  gapFillEnabled?: string;
}

export interface SysBusinessCodeRule {
  ruleId?: number;
  businessType: string;
  ruleCode: string;
  ruleName: string;
  defaultSeparator: string;
  showOnAdd: string;
  allowEdit: string;
  status: string;
  remark?: string;
  updateTime?: string;
  segments: SysBusinessCodeSegment[];
}
```

`index.ts` follows system config API style with `businessCodeRuleList`, `businessCodeRuleInfo`, `businessCodeRuleAdd`, `businessCodeRuleUpdate`, `businessCodeRuleRemove`, `businessCodeRuleExport`, `businessCodeRuleStatus`, `businessCodeRulePreview`, and `businessCodeRuleGenerate`.

- [ ] **Step 4: Implement page helpers and modal**

`data.ts` exports:

```ts
export function createDefaultSegment(order = 1): SysBusinessCodeSegment {
  return {
    segmentOrder: order,
    segmentType: 'CONSTANT',
    curSeparator: '',
    constantValue: '',
    sequenceLength: 4,
    sequenceStart: 1,
    sequenceStep: 1,
    gapFillEnabled: 'N',
  };
}

export function normalizeSegments(rows: SysBusinessCodeSegment[]) {
  return rows.map((row, index) => ({ ...row, segmentOrder: index + 1 }));
}

export function validateRandomSegmentCount(rows: SysBusinessCodeSegment[]) {
  const count = rows.filter((row) => row.segmentType === 'RANDOM').length;
  return count > 1 ? '随机码段最多只能配置一个' : '';
}
```

`business-code-rule-modal.vue` must:

- Initialize with one segment from `createDefaultSegment(1)`.
- Add a segment with `segmentOrder = segments.length + 1`.
- Delete selected segment and call `normalizeSegments`.
- Show only the fields relevant to the selected segment type.
- Call `businessCodeRulePreview({ rule: formDataWithSegments, fieldValues })` for example preview.
- Save by calling add/update with `segments`.

- [ ] **Step 5: Run frontend test**

Run:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/system/business-code-rule/__tests__/business-code-rule-schema.test.ts
```

Expected: tests pass.

- [ ] **Step 6: Run filtered frontend type check**

Run:

```bash
pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 | rg "src/views/system/business-code-rule|src/api/system/business-code-rule|packages/constants/src/dict-enum"
```

Expected: no output for new files. Existing unrelated baseline errors may still exist outside these paths.

- [ ] **Step 7: Commit in frontend repository**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add \
  apps/web-antd/src/api/system/business-code-rule \
  apps/web-antd/src/views/system/business-code-rule \
  packages/constants/src/dict-enum.ts
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "feat: 新增业务编码规则配置页面"
```

---

### Task 4: End-to-End Verification and Documentation Update

**Files:**
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md` only if a new integration pitfall is discovered.
- Modify: `.codex/skills/gis/SKILL.md` only if GIS skill progress needs noting; this feature is system-level, so prefer no GIS progress update unless GIS files are touched.
- Inspect: backend and frontend git diffs.

**Interfaces:**
- Consumes: completed backend and frontend commits.
- Produces: verified implementation state and clear residual-risk report.

- [ ] **Step 1: Run backend targeted tests**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-system -Dtest=SysBusinessCodeRuleServiceImplTest test
```

Expected: `Failures: 0, Errors: 0`.

- [ ] **Step 2: Run backend compile**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-system -am -DskipTests=true compile
```

Expected: Maven exits 0.

- [ ] **Step 3: Run frontend targeted test**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/system/business-code-rule/__tests__/business-code-rule-schema.test.ts
```

Expected: tests pass.

- [ ] **Step 4: Run frontend filtered type check**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 | rg "src/views/system/business-code-rule|src/api/system/business-code-rule|packages/constants/src/dict-enum"
```

Expected: no output for touched paths.

- [ ] **Step 5: Inspect backend diff**

```bash
git status --short
git log --oneline -3
```

Expected: only intentional backend commits after the design and plan commits; no unrelated unstaged changes.

- [ ] **Step 6: Inspect frontend diff**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web status --short
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web log --oneline -3
```

Expected: only intentional frontend commit; no unrelated unstaged changes.

- [ ] **Step 7: Final report**

Report:

- Backend commit hash.
- Frontend commit hash.
- Exact test commands run and pass/fail status.
- Any skipped verification and reason.
- Reminder that business modules still need separate follow-up tasks to call `BusinessCodeService.generateCode(...)`.
