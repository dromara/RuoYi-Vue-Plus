# GIS Phase 1 Associated Data Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增排口、应急池、河道水利设施、排水节点四类关联数据的后端 CRUD，并强化企业、河道、管网删除保护。

**Architecture:** 沿用 `ruoyi-gis` 第 1 步的单表 CRUD 分层，按 SQL、枚举、Entity、BO、VO、Mapper、Service、Controller 和测试逐步推进。查询、唯一性、枚举、坐标、非负数校验放在 Service，Controller 只负责权限、参数校验、日志、防重复提交和返回包装。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、MapStruct Plus、RuoYi common modules、JUnit 5、Mockito、MySQL DDL。

---

## 总进度

状态：✅ 已完成

- ✅ 新增排口、应急池、河道水利设施、排水节点四类关联数据 SQL。
- ✅ 新增 6 个 GIS 业务枚举，枚举类均以 `Enum` 结尾。
- ✅ 新增四类关联数据 Entity、BO、VO、Mapper、Service、Controller。
- ✅ 补齐四类关联数据唯一性、枚举、坐标、非负数和状态校验。
- ✅ 企业应急池校验 `enterprise_id` 必填，公共应急池允许为空。
- ✅ 企业删除前校验排口、应急池、归档资料关联数量。
- ✅ 河道删除前校验排口、水利设施关联数量。
- ✅ 管网删除前校验排水节点关联数量。
- ✅ 删除第 1 步遗留的 `GisEnterpriseOutfallMapper` 预留概念，统一使用真实 `GisOutfallMapper`。
- ✅ 运行 `git diff --check`。
- ✅ 运行 SQL 与 Java 类型策略检查。
- ✅ 运行 GIS 主模块编译验证。
- ✅ 更新 GIS 复盘文档和技能进度。

## 文件结构

### SQL 与复盘文档

- `script/sql/gis.sql`：追加 `gis_outfall`、`gis_emergency_pool`、`gis_hydraulic_facility`、`gis_pipeline_node` 建表语句。
- `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`：记录第 2 步开发复盘。
- `.codex/skills/gis/SKILL.md`：更新第 2 步当前进度和已知问题。

### 枚举

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisOutfallTypeEnum.java`：排口类型。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisOutfallDischargeTypeEnum.java`：排放类型。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisEmergencyPoolOwnerTypeEnum.java`：应急池归属类型。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisEmergencyPoolAvailableStatusEnum.java`：应急池可用状态。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisHydraulicFacilityTypeEnum.java`：河道水利设施类型。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisPipelineNodeTypeEnum.java`：排水节点类型。

### 排口

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisOutfall.java`：排口实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisOutfallBo.java`：排口新增/编辑入参对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisOutfallVo.java`：排口返回对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisOutfallMapper.java`：排口 Mapper、唯一性查询、企业/河道关联计数。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisOutfallService.java`：排口服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisOutfallServiceImpl.java`：排口业务校验和 CRUD。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisOutfallController.java`：排口后台接口。

### 应急池

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEmergencyPool.java`：应急池实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEmergencyPoolBo.java`：应急池新增/编辑入参对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyPoolVo.java`：应急池返回对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEmergencyPoolMapper.java`：应急池 Mapper、唯一性查询、企业关联计数。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisEmergencyPoolService.java`：应急池服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImpl.java`：应急池业务校验和 CRUD。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEmergencyPoolController.java`：应急池后台接口。

### 河道水利设施

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisHydraulicFacility.java`：河道水利设施实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisHydraulicFacilityBo.java`：河道水利设施新增/编辑入参对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisHydraulicFacilityVo.java`：河道水利设施返回对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisHydraulicFacilityMapper.java`：河道水利设施 Mapper、唯一性查询、河道关联计数。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisHydraulicFacilityService.java`：河道水利设施服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHydraulicFacilityServiceImpl.java`：河道水利设施业务校验和 CRUD。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisHydraulicFacilityController.java`：河道水利设施后台接口。

### 排水节点

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisPipelineNode.java`：排水节点实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPipelineNodeBo.java`：排水节点新增/编辑入参对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineNodeVo.java`：排水节点返回对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineNodeMapper.java`：排水节点 Mapper、唯一性查询、管网关联计数。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisPipelineNodeService.java`：排水节点服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImpl.java`：排水节点业务校验和 CRUD。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineNodeController.java`：排水节点后台接口。

### 主数据删除保护与测试

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`：使用 `GisOutfallMapper`、`GisEmergencyPoolMapper`、`GisEnterpriseArchiveMapper` 校验企业删除保护。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRiverServiceImpl.java`：使用 `GisOutfallMapper`、`GisHydraulicFacilityMapper` 校验河道删除保护。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java`：使用 `GisPipelineNodeMapper` 校验管网删除保护。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisEnumTypePolicyTest.java`：补充新枚举策略断言。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallServiceImplTest.java`：排口服务测试。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImplTest.java`：应急池服务测试。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisHydraulicFacilityServiceImplTest.java`：河道水利设施服务测试。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImplTest.java`：排水节点服务测试。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`：企业删除保护测试更新。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisRiverServiceImplTest.java`：河道删除保护测试更新。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineServiceImplTest.java`：管网删除保护测试更新。

## 任务清单

### Task 1：测试先行

**状态：** ✅ 已完成

**文件：**

- 修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisEnumTypePolicyTest.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallServiceImplTest.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImplTest.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisHydraulicFacilityServiceImplTest.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImplTest.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisRiverServiceImplTest.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineServiceImplTest.java`

**步骤：**

-  ✅ Step 1：补充枚举策略断言，覆盖 `GisOutfallTypeEnum`、`GisOutfallDischargeTypeEnum`、`GisEmergencyPoolOwnerTypeEnum`、`GisEmergencyPoolAvailableStatusEnum`、`GisHydraulicFacilityTypeEnum`、`GisPipelineNodeTypeEnum`。
-  ✅ Step 2：新增排口服务测试，覆盖编号重复、排口类型非法、排放类型非法、坐标缺半、坐标越界、管径/高程/排放量为负、插入成功、企业/河道关联计数。
-  ✅ Step 3：新增应急池服务测试，覆盖编号重复、归属类型非法、企业应急池缺少 `enterprise_id`、容量/液位为负、插入成功、企业关联计数。
-  ✅ Step 4：新增河道水利设施服务测试，覆盖编号重复、设施类型非法、启闭高度/设计流量为负、插入成功、河道关联计数。
-  ✅ Step 5：新增排水节点服务测试，覆盖编号重复、节点类型非法、管径/井深/连接管数量为负、插入成功、管网关联计数。
-  ✅ Step 6：更新企业服务测试，断言企业删除前改用真实 `GisOutfallMapper` 统计排口关联。
-  ✅ Step 7：更新河道服务测试，断言河道存在排口或水利设施时禁止删除。
-  ✅ Step 8：更新管网服务测试，断言管网存在排水节点时禁止删除。
-  ✅ Step 9：运行目标测试并确认生产代码补齐前失败，失败原因应指向缺失类、缺失方法或未实现校验。

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisEnumTypePolicyTest,GisOutfallServiceImplTest,GisEmergencyPoolServiceImplTest,GisHydraulicFacilityServiceImplTest,GisPipelineNodeServiceImplTest,GisEnterpriseServiceImplTest,GisRiverServiceImplTest,GisPipelineServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：生产代码补齐前测试失败；生产代码补齐后目标测试通过或只受后续阶段历史测试源码影响。

### Task 2：实现排口后端闭环

**状态：** ✅ 已完成

**文件：**

- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisOutfallTypeEnum.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisOutfallDischargeTypeEnum.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisOutfall.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisOutfallBo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisOutfallVo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisOutfallMapper.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisOutfallService.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisOutfallServiceImpl.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisOutfallController.java`

**步骤：**

-  ✅ Step 1：新增排口类型和排放类型枚举，提供 `code`、`info`、`isValid(String code)`。
-  ✅ Step 2：新增 `gis_outfall` SQL，包含排口编号、名称、企业 ID、河道 ID、区域、排口类型、排放类型、排放去向、河道桩号、管径、管底高程、设计排放量、许可排放量、经纬度、运维单位、联系人、状态、备注和审计字段。
-  ✅ Step 3：创建排口 Entity、BO、VO、Mapper、Service 接口。
-  ✅ Step 4：在 Mapper 中提供按排口编号查重、按企业 ID 统计、按河道 ID 统计的方法。
-  ✅ Step 5：在 ServiceImpl 中实现分页、列表、详情、新增、修改、状态修改和逻辑删除。
-  ✅ Step 6：在 ServiceImpl 中实现编号唯一、状态、排口类型、排放类型、坐标成对、坐标范围和非负数校验。
-  ✅ Step 7：创建排口 Controller，路径为 `/gis/outfall`，权限标识使用 `gis:outfall:*`。
-  ✅ Step 8：运行排口服务测试。

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisOutfallServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：`GisOutfallServiceImplTest` 通过；若受后续阶段历史测试源码影响，记录失败原因。

### Task 3：实现应急池后端闭环

**状态：** ✅ 已完成

**文件：**

- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisEmergencyPoolOwnerTypeEnum.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisEmergencyPoolAvailableStatusEnum.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEmergencyPool.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEmergencyPoolBo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyPoolVo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEmergencyPoolMapper.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisEmergencyPoolService.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImpl.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEmergencyPoolController.java`

**步骤：**

-  ✅ Step 1：新增应急池归属类型和可用状态枚举，提供 `code`、`info`、`isValid(String code)`。
-  ✅ Step 2：新增 `gis_emergency_pool` SQL，包含应急池编号、名称、归属类型、企业 ID、区域、地址、经纬度、总容量、可用容量、当前液位、可用状态、运维单位、联系人、状态、备注和审计字段。
-  ✅ Step 3：创建应急池 Entity、BO、VO、Mapper、Service 接口。
-  ✅ Step 4：在 Mapper 中提供按应急池编号查重、按企业 ID 统计的方法。
-  ✅ Step 5：在 ServiceImpl 中实现分页、列表、详情、新增、修改、状态修改和逻辑删除。
-  ✅ Step 6：在 ServiceImpl 中实现编号唯一、状态、归属类型、可用状态、企业应急池归属、坐标和非负数校验。
-  ✅ Step 7：创建应急池 Controller，路径为 `/gis/emergencyPool`，权限标识使用 `gis:emergencyPool:*`。
-  ✅ Step 8：运行应急池服务测试。

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisEmergencyPoolServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：`GisEmergencyPoolServiceImplTest` 通过；若受后续阶段历史测试源码影响，记录失败原因。

### Task 4：实现河道水利设施后端闭环

**状态：** ✅ 已完成

**文件：**

- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisHydraulicFacilityTypeEnum.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisHydraulicFacility.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisHydraulicFacilityBo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisHydraulicFacilityVo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisHydraulicFacilityMapper.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisHydraulicFacilityService.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHydraulicFacilityServiceImpl.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisHydraulicFacilityController.java`

**步骤：**

-  ✅ Step 1：新增河道水利设施类型枚举，提供 `code`、`info`、`isValid(String code)`。
-  ✅ Step 2：新增 `gis_hydraulic_facility` SQL，包含设施编号、名称、设施类型、河道 ID、区域、位置描述、经纬度、启闭高度、设计流量、建设时间、运维单位、联系人、状态、备注和审计字段。
-  ✅ Step 3：创建河道水利设施 Entity、BO、VO、Mapper、Service 接口。
-  ✅ Step 4：在 Mapper 中提供按设施编号查重、按河道 ID 统计的方法。
-  ✅ Step 5：在 ServiceImpl 中实现分页、列表、详情、新增、修改、状态修改和逻辑删除。
-  ✅ Step 6：在 ServiceImpl 中实现编号唯一、状态、设施类型、坐标和非负数校验。
-  ✅ Step 7：创建河道水利设施 Controller，路径为 `/gis/hydraulicFacility`，权限标识使用 `gis:hydraulicFacility:*`。
-  ✅ Step 8：运行河道水利设施服务测试。

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisHydraulicFacilityServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：`GisHydraulicFacilityServiceImplTest` 通过；若受后续阶段历史测试源码影响，记录失败原因。

### Task 5：实现排水节点后端闭环

**状态：** ✅ 已完成

**文件：**

- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisPipelineNodeTypeEnum.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisPipelineNode.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPipelineNodeBo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineNodeVo.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineNodeMapper.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisPipelineNodeService.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImpl.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineNodeController.java`

**步骤：**

-  ✅ Step 1：新增排水节点类型枚举，提供 `code`、`info`、`isValid(String code)`。
-  ✅ Step 2：新增 `gis_pipeline_node` SQL，包含节点编号、名称、节点类型、管网 ID、区域、地址、经纬度、井深、井径、连接管数量、状态、备注和审计字段。
-  ✅ Step 3：创建排水节点 Entity、BO、VO、Mapper、Service 接口。
-  ✅ Step 4：在 Mapper 中提供按节点编号查重、按管网 ID 统计的方法。
-  ✅ Step 5：在 ServiceImpl 中实现分页、列表、详情、新增、修改、状态修改和逻辑删除。
-  ✅ Step 6：在 ServiceImpl 中实现编号唯一、状态、节点类型、坐标和非负数校验。
-  ✅ Step 7：创建排水节点 Controller，路径为 `/gis/pipelineNode`，权限标识使用 `gis:pipelineNode:*`。
-  ✅ Step 8：运行排水节点服务测试。

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineNodeServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：`GisPipelineNodeServiceImplTest` 通过；若受后续阶段历史测试源码影响，记录失败原因。

### Task 6：强化主数据删除保护

**状态：** ✅ 已完成

**文件：**

- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRiverServiceImpl.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java`
- 删除或停止使用：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseOutfallMapper.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisRiverServiceImplTest.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineServiceImplTest.java`

**步骤：**

-  ✅ Step 1：企业删除保护改为注入 `GisOutfallMapper`、`GisEmergencyPoolMapper`、`GisEnterpriseArchiveMapper`。
-  ✅ Step 2：企业存在排口、应急池或归档资料时抛出“企业存在关联数据，不允许删除”。
-  ✅ Step 3：河道删除保护注入 `GisOutfallMapper`、`GisHydraulicFacilityMapper`。
-  ✅ Step 4：河道存在排口或水利设施时抛出“河道存在关联数据，不允许删除”。
-  ✅ Step 5：管网删除保护注入 `GisPipelineNodeMapper`。
-  ✅ Step 6：管网存在排水节点时抛出“管网存在关联数据，不允许删除”。
-  ✅ Step 7：删除第 1 步遗留的 `GisEnterpriseOutfallMapper` 预留接口，避免“企业排口 Mapper”和“统一排口 Mapper”两套概念并存。
-  ✅ Step 8：运行主数据服务删除保护测试。

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisEnterpriseServiceImplTest,GisRiverServiceImplTest,GisPipelineServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：主数据服务删除保护测试通过；若受后续阶段历史测试源码影响，记录失败原因。

### Task 7：最终验证、复盘和提交

**状态：** ✅ 已完成

**文件：**

- 修改：`docs/superpowers/specs/2026-06-16-gis-phase1-associated-data-design.md`
- 修改：`docs/superpowers/plans/2026-06-16-gis-phase1-associated-data.md`
- 修改：`.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- 修改：`.codex/skills/gis/SKILL.md`

**步骤：**

-  ✅ Step 1：运行空白字符检查。

```bash
git diff --check
```

预期：无输出。

-  ✅ Step 2：运行 SQL 与 Java 类型策略检查。

```bash
rg -n "decimal|BigDecimal" script/sql/gis.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis
```

预期：不出现 GIS 非金额业务字段使用 `decimal` 或 `BigDecimal`。

-  ✅ Step 3：运行目标服务测试。

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisEnumTypePolicyTest,GisOutfallServiceImplTest,GisEmergencyPoolServiceImplTest,GisHydraulicFacilityServiceImplTest,GisPipelineNodeServiceImplTest,GisEnterpriseServiceImplTest,GisRiverServiceImplTest,GisPipelineServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：目标测试通过；若 Maven 先编译后续阶段历史测试源码失败，记录具体失败类和失败原因。

-  ✅ Step 4：运行 GIS 主模块编译验证。

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests clean compile
```

预期：`BUILD SUCCESS`。

-  ✅ Step 5：追加 GIS 复盘文档，格式为“现象 → 根因 → 解决方案 → 相关文件”。
-  ✅ Step 6：更新 `.codex/skills/gis/SKILL.md` 的“当前进度”和“已知问题”。
-  ✅ Step 7：提交变更，提交信息使用中文描述。

```bash
git add script/sql/gis.sql ruoyi-modules/ruoyi-gis docs/superpowers .codex/skills/gis
git commit -m "feat: 完成 GIS 一期关联数据后端闭环"
```

## 验收口径

- ✅ 四张关联数据表 SQL 完整，表名统一使用 `gis_` 前缀。
- ✅ 六个新增枚举类均以 `Enum` 结尾，包含中文 JavaDoc、`code`、`info` 和合法性判断。
- ✅ 排口、应急池、河道水利设施、排水节点后端 CRUD 和状态接口可编译通过。
- ✅ 四类关联数据唯一性、枚举、坐标、非负数和逻辑删除校验已闭环。
- ✅ 企业、河道、管网删除保护使用真实关联 Mapper。
- ✅ `GisEnterpriseOutfallMapper` 预留概念已收敛为 `GisOutfallMapper`。
- ✅ 文档和复盘符合 GIS 项目规范。

## 已知限制

- ❌ 本步不实现监测设备、设备绑定、Excel 导入导出、业务变更日志、导入导出日志和完整数据权限隔离。
- ❌ 本步不实现地图图层样式、实时监测、预警、拓扑、移动标注等后续阶段能力。
- ❌ 当前 `ruoyi-gis/src/test/java` 已存在多个后续阶段测试，Maven 指定测试前会编译全部测试源码；如目标测试受后续阶段源码影响，应以记录失败原因和主代码 `clean compile` 作为本步验收依据。
