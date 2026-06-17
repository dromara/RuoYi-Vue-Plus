# GIS Phase 1 Basic Master Data Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 按方案 A 完成 GIS 一期第 1 步后端闭环，覆盖企业、河道、管网三类基础主数据。

**Architecture:** 在 `ruoyi-modules/ruoyi-gis` 内按 RuoYi-Plus 标准 CRUD 分层实现 SQL、枚举、Entity、BO、VO、Mapper、Service、Controller。业务校验集中在 Service，Controller 只负责权限、参数校验、日志、防重复提交和返回包装；企业坐标同步统一空间要素原为第 1 步计划内容，已在 2026-06-17 按 `GIS-CHANGE-0006` 收口移除。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、MapStruct Plus、RuoYi common modules、JUnit 5、Mockito、MySQL DDL。

---

## 总进度

状态：✅ 已完成

- ✅ 新增 GIS 通用状态、河道等级、管网类型枚举。
- ✅ 新增 `gis_enterprise`、`gis_river`、`gis_pipeline` 三张表 SQL。
- ✅ 新增企业基础信息 Entity、BO、VO、Mapper、Service、Controller。
- ✅ 新增河道基础信息 Entity、BO、VO、Mapper、Service、Controller。
- ✅ 新增管网基础信息 Entity、BO、VO、Mapper、Service、Controller。
- ✅ 企业新增/修改校验企业编号唯一、统一社会信用代码唯一、状态合法、经纬度成对填写且范围合法。
- ✅ 企业删除前校验排口、应急池、归档资料关联数量。
- ✅ 企业新增/修改完成主数据写入和校验；历史空间要素同步已在 2026-06-17 收口移除。
- ✅ 河道新增/修改校验河道编号唯一、状态合法、河道等级合法、长度和流域面积非负。
- ✅ 管网新增/修改校验管网编号唯一、状态合法、管网类型合法、总长度/管径/埋深非负。
- ✅ 控制器补齐列表、详情、新增、修改、状态修改、删除接口，并添加权限、日志和防重复提交注解。
- ✅ 补齐 JavaDoc、计划文档和 GIS 复盘文档。
- ✅ 运行 `git diff --check`。
- ✅ 运行 GIS 主模块编译验证。

## 文件结构

### SQL 与复盘文档

- `script/sql/gis.sql`：新增 `gis_enterprise`、`gis_river`、`gis_pipeline` 建表语句，使用中文表注释和字段注释，业务小数字段使用 `double`。
- `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`：按“现象 → 根因 → 解决方案 → 相关文件”记录开发复盘。
- `.codex/skills/gis/SKILL.md`：更新当前进度和已知问题，保证后续会话可从断点继续。

### 枚举

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisCommonStatusEnum.java`：GIS 通用启用/禁用状态。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisRiverLevelEnum.java`：河道等级。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisPipelineTypeEnum.java`：管网类型。

### 企业基础信息

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterprise.java`：企业基础信息实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java`：企业新增/编辑入参对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java`：企业返回对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java`：企业 Mapper 和唯一性查询。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisEnterpriseService.java`：企业服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`：企业业务校验、CRUD、状态修改和删除保护；历史空间要素同步已从一期移除。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`：企业后台接口。

### 河道基础信息

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisRiver.java`：河道实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisRiverBo.java`：河道新增/编辑入参对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisRiverVo.java`：河道返回对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisRiverMapper.java`：河道 Mapper 和唯一性查询。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisRiverService.java`：河道服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRiverServiceImpl.java`：河道业务校验、CRUD、状态修改和删除保护。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisRiverController.java`：河道后台接口。

### 管网基础信息

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisPipeline.java`：管网实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPipelineBo.java`：管网新增/编辑入参对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineVo.java`：管网返回对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineMapper.java`：管网 Mapper 和唯一性查询。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisPipelineService.java`：管网服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java`：管网业务校验、CRUD、状态修改和删除保护。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineController.java`：管网后台接口。

### 共享能力与测试

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisSpatialFeatureBo.java`：统一空间要素入参对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisSpatialFeatureService.java`：历史遗留统一空间要素接口，不纳入 GIS 一期。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisValidationSupport.java`：坐标、非负数、枚举等通用校验。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisDecimalTypePolicyTest.java`：SQL 和 Java 小数字段类型策略检查。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisEnumTypePolicyTest.java`：枚举命名与结构策略检查。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisVoDateTimeTypePolicyTest.java`：VO 日期时间类型策略检查。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`：企业服务校验测试。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisRiverServiceImplTest.java`：河道服务校验测试。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineServiceImplTest.java`：管网服务校验测试。

## 任务清单

### Task 1：建立 GIS 基础主数据 SQL

**状态：** ✅ 已完成

**文件：**

- 修改：`script/sql/gis.sql`

**步骤：**

-  ✅ Step 1：新增 `gis_enterprise` 表，字段包含企业编号、企业名称、统一社会信用代码、所属区域、联系人、排水许可、边界 JSON、中心点经纬度、经营范围、运维单位、状态、备注和审计字段。
-  ✅ Step 2：新增 `gis_river` 表，字段包含河道编号、河道名称、所属区域、河道等级、起止位置、长度、中心线 JSON、流域面积、管理单位、联系人、状态、备注和审计字段。
-  ✅ Step 3：新增 `gis_pipeline` 表，字段包含管网编号、管网名称、管网类型、所属区域、起止节点、总长度、管径、管材、埋深、流向、管线 JSON、建设/验收时间、运维单位、状态、备注和审计字段。
-  ✅ Step 4：为三张表补齐中文表注释、中文字段注释、业务编号唯一索引和逻辑删除字段。
-  ✅ Step 5：运行 SQL 类型策略检查。

运行：

```bash
rg -n "decimal|BigDecimal" script/sql/gis.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis
```

预期：不出现 GIS 非金额业务字段使用 `decimal` 或 `BigDecimal`。

### Task 2：补齐基础枚举

**状态：** ✅ 已完成

**文件：**

- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisCommonStatusEnum.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisRiverLevelEnum.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisPipelineTypeEnum.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisEnumTypePolicyTest.java`

**步骤：**

-  ✅ Step 1：新增 `GisCommonStatusEnum`，提供启用、禁用编码和 `isValid(String code)` 方法。
-  ✅ Step 2：新增 `GisRiverLevelEnum`，提供河道等级编码和 `isValid(String code)` 方法。
-  ✅ Step 3：新增 `GisPipelineTypeEnum`，提供雨水、污水、合流、小区等管网类型编码和 `isValid(String code)` 方法。
-  ✅ Step 4：为枚举类、字段和方法补齐中文 JavaDoc 与 `@author Liu Hao`。
-  ✅ Step 5：运行枚举策略测试。

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisEnumTypePolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：`GisEnumTypePolicyTest` 通过；若因历史测试源码编译失败，记录失败原因，不扩大本步开发范围。

### Task 3：实现企业基础信息闭环

**状态：** ✅ 已完成

**文件：**

- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterprise.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisEnterpriseService.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`
- 新增或修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`

**步骤：**

-  ✅ Step 1：编写企业服务测试，覆盖企业编号重复、统一社会信用代码重复、状态非法、坐标缺半、坐标越界、插入成功、状态修改、删除保护。
-  ✅ Step 2：创建企业 Entity，使用 `@TableName("gis_enterprise")`、`@TableId`、`@TableLogic`，字段类型匹配 SQL。
-  ✅ Step 3：创建企业 BO，使用 `@AutoMapper(target = GisEnterprise.class, reverseConvertGenerate = false)`，新增/编辑分组校验主键、编号、名称等字段。
-  ✅ Step 4：创建企业 VO，使用 `@AutoMapper(target = GisEnterprise.class)` 并补齐返回字段。
-  ✅ Step 5：创建企业 Mapper，继承 `BaseMapperPlus<GisEnterprise, GisEnterpriseVo>`，提供按编号、统一社会信用代码查重的默认方法。
-  ✅ Step 6：创建企业 Service 接口，提供分页、列表、详情、新增、修改、删除、状态修改方法。
-  ✅ Step 7：创建企业 ServiceImpl，完成唯一性、状态、坐标校验和删除前排口、应急池、归档资料关联校验；历史空间要素同步已在 2026-06-17 从一期收口移除。
-  ✅ Step 8：创建企业 Controller，路径为 `/gis/enterprise`，补齐 `list`、`getInfo`、`add`、`edit`、`changeStatus`、`remove` 接口和权限标识。
-  ✅ Step 9：运行企业服务目标测试。

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisEnterpriseServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：企业服务测试通过；若 Maven 先编译到后续阶段历史测试失败，记录具体失败类。

### Task 4：实现河道基础信息闭环

**状态：** ✅ 已完成

**文件：**

- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisRiver.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisRiverBo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisRiverVo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisRiverMapper.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisRiverService.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRiverServiceImpl.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisRiverController.java`
- 新增或修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisRiverServiceImplTest.java`

**步骤：**

-  ✅ Step 1：编写河道服务测试，覆盖河道编号重复、河道等级非法、状态非法、长度/流域面积为负、插入成功、状态修改、删除保护。
-  ✅ Step 2：创建河道 Entity、BO、VO、Mapper、Service 接口，字段类型与 `gis_river` 保持一致。
-  ✅ Step 3：创建河道 ServiceImpl，完成唯一性、状态、河道等级、非负数字段校验和逻辑删除。
-  ✅ Step 4：创建河道 Controller，路径为 `/gis/river`，补齐后台 CRUD 和状态接口。
-  ✅ Step 5：运行河道服务目标测试。

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisRiverServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：河道服务测试通过；若受后续阶段历史测试源码影响，记录失败原因。

### Task 5：实现管网基础信息闭环

**状态：** ✅ 已完成

**文件：**

- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisPipeline.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPipelineBo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineVo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineMapper.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisPipelineService.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineController.java`
- 新增或修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineServiceImplTest.java`

**步骤：**

-  ✅ Step 1：编写管网服务测试，覆盖管网编号重复、管网类型非法、状态非法、总长度/管径/埋深为负、插入成功、状态修改、删除保护。
-  ✅ Step 2：创建管网 Entity、BO、VO、Mapper、Service 接口，字段类型与 `gis_pipeline` 保持一致。
-  ✅ Step 3：创建管网 ServiceImpl，完成唯一性、状态、管网类型、非负数字段校验和逻辑删除。
-  ✅ Step 4：创建管网 Controller，路径为 `/gis/pipeline`，补齐后台 CRUD 和状态接口。
-  ✅ Step 5：运行管网服务目标测试。

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：管网服务测试通过；若受后续阶段历史测试源码影响，记录失败原因。

### Task 6：验证、文档和提交

**状态：** ✅ 已完成

**文件：**

- 修改：`docs/superpowers/specs/2026-06-16-gis-phase1-basic-master-data-design.md`
- 修改：`docs/superpowers/plans/2026-06-16-gis-phase1-basic-master-data.md`
- 修改：`.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- 修改：`.codex/skills/gis/SKILL.md`

**步骤：**

- ✅ Step 1：运行空白字符检查。

```bash
git diff --check
```

预期：无输出。

-  ✅ Step 2：运行 SQL 与 Java 类型策略检查。

```bash
rg -n "decimal|BigDecimal" script/sql/gis.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis
```

预期：不出现 GIS 非金额业务字段使用 `decimal` 或 `BigDecimal`。

-  ✅ Step 3：运行 GIS 主模块编译验证。

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests clean compile
```

预期：`BUILD SUCCESS`。

-  ✅ Step 4：追加 GIS 复盘文档，格式为“现象 → 根因 → 解决方案 → 相关文件”。
-  ✅ Step 5：更新 `.codex/skills/gis/SKILL.md` 的“当前进度”和“已知问题”。
-  ✅ Step 6：提交变更，提交信息使用中文描述。

```bash
git add script/sql/gis.sql ruoyi-modules/ruoyi-gis docs/superpowers .codex/skills/gis
git commit -m "feat: 完成 GIS 一期基础主数据后端闭环"
```

## 验收口径

- ✅ 三张基础主数据表 SQL 完整，表名统一使用 `gis_` 前缀。
- ✅ Entity、BO、VO、Mapper、Service、Controller 分层完整，路径位于 `ruoyi-modules/ruoyi-gis`。
- ✅ 权限标识、日志、防重复提交、逻辑删除和状态接口与 RuoYi-Plus 既有风格一致。
- ✅ 企业、河道、管网的唯一性、枚举、坐标和非负数校验已闭环。
- ✅ 企业新增/修改完成主数据写入和校验；历史空间要素同步已在 2026-06-17 从一期收口移除。
- ✅ 删除保护已预留并接入已存在关联 Mapper。
- ✅ 文档和复盘符合 GIS 项目规范。

## 已知限制

- ❌ 本步不实现 Excel 导入导出、业务变更日志、导入导出日志、完整数据权限隔离。
- ❌ 本步不实现地图图层样式、实时监测、预警、拓扑、移动标注等后续阶段能力。
- ❌ 当前 `ruoyi-gis/src/test/java` 已存在多个后续阶段测试，Maven 指定测试前会编译全部测试源码；如目标测试受后续阶段源码影响，应以记录失败原因和主代码 `clean compile` 作为本步验收依据。
