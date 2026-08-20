# 水利设施关联设备与批量最新指标接口实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**目标：** 新增水利设施聚合详情接口和按多个设备 ID/编号分组查询最新指标接口，复用现有设备绑定与分钟/小时/日均查询逻辑。

**架构：** 新建 `GisHydraulicFacilityDetailService` 负责设施、启用绑定和设备类型分组，避免污染水利设施 CRUD Service。批量指标能力扩展 `IGisMonitorDataLatestService`，通过设备 Mapper 批量解析 ID/编号，并在同一 Service 内复用已加载设备执行既有 latest 逻辑。

**技术栈：** Java 25、Spring Boot、MyBatis-Plus、Sa-Token、JUnit 5、AssertJ、Mockito。

## 全局约束

- 直接在当前分支实施，不创建 worktree，不切换分支。
- 不修改数据库表结构、设备绑定写入逻辑和监测数据写入链路。
- 水利设施设备关系只使用 `gis_device_bind` 的启用绑定。
- 时间粒度继续支持 `MINUTE/HOUR/DAY`，未知值按 `MINUTE`。
- 所有新增类、字段和方法补充中文 JavaDoc 与 `@author Liu Hao`。
- 先写失败测试并确认 RED，再写生产代码。

---

### Task 1: 水利设施聚合详情

**文件：**
- 新建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisHydraulicFacilityDetailVo.java`
- 新建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHydraulicFacilityDetailService.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisHydraulicFacilityController.java`
- 新建测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisHydraulicFacilityDetailServiceTest.java`
- 修改测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`

**接口：**
- 输入：`GisHydraulicFacilityDetailService.queryDetail(Long facilityId)`。
- 输出：`GisHydraulicFacilityDetailVo`，字段为 `facility/pumps/electricCabinets/videos`。
- Controller：`GET /gis/hydraulicFacility/{facilityId}/detail`，权限 `gis:hydraulicFacility:query`。

- ✅ **步骤 1：编写设施详情失败测试**

覆盖设施不存在抛出 `ServiceException("水利设施不存在")`、只读取 `HYDRAULIC_FACILITY + bind_status=0` 的绑定结果、重复设备去重、禁用设备过滤、逗号分隔设备类型进入对应数组，以及无绑定返回三个空数组。

- ✅ **步骤 2：运行设施详情测试确认 RED**

运行：

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) bash mvnw -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -DskipTests=false -Dtest=GisHydraulicFacilityDetailServiceTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：因 `GisHydraulicFacilityDetailService`、详情 VO 或新 Controller 方法不存在而失败。

- ✅ **步骤 3：实现最小设施详情查询**

实现以下数据流：

```java
GisHydraulicFacilityVo facility = hydraulicFacilityService.queryById(facilityId);
List<GisDeviceBindVo> binds = deviceBindMapper.selectEnabledByTarget("HYDRAULIC_FACILITY", facilityId);
List<GisMonitorDeviceVo> devices = monitorDeviceMapper.selectVoByIds(deviceIds);
```

按设备 ID 去重并过滤 `status=0`，使用英文逗号拆分 `deviceType` 后分别匹配 `PUMP_STATION/ELECTRIC_CABINET/VIDEO`，每个数组按设备 ID 升序。

- ✅ **步骤 4：运行设施详情测试确认 GREEN**

重复步骤 2 命令，预期全部通过。

### Task 2: 多设备分组最新指标

**文件：**
- 新建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMonitorDeviceLatestQueryBo.java`
- 新建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorDeviceLatestGroupVo.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDeviceMapper.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMonitorDataLatestService.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataLatestServiceImpl.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDataController.java`
- 修改测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java`
- 修改测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`

**接口：**
- 请求 BO：`deviceIds/deviceCodes/metricCode/type`。
- Service：`List<GisMonitorDeviceLatestGroupVo> queryDevicesLatest(GisMonitorDeviceLatestQueryBo bo)`。
- Controller：`GET /gis/monitor-data/devices/latest`，权限 `gis:monitorData:latest`。

- ✅ **步骤 1：编写批量指标失败测试**

覆盖：ID 和编号至少一项必填；ID 按请求顺序返回；仅编号命中的设备按 ID 升序追加；ID/编号命中同一设备时去重；未知设备部分忽略、全部未知抛出 `ServiceException("设备不存在")`；`metricCode/type` 对每台设备生效；无指标数据仍保留设备分组。

- ✅ **步骤 2：运行批量指标测试确认 RED**

运行：

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) bash mvnw -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -DskipTests=false -Dtest=GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：因批量查询 BO、VO、Service 方法和 Controller 路由不存在而失败。

- ✅ **步骤 3：实现设备批量解析与分组查询**

在 `GisMonitorDeviceMapper` 增加按编号集合查询默认方法；Service 对空列表和空字符串做归一化，批量加载设备，按设计顺序去重。将现有单设备方法内部逻辑抽成接收已加载 `GisMonitorDeviceVo` 的私有重载，单设备与批量接口共同调用，避免重复实现时间聚合。

- ✅ **步骤 4：运行批量指标测试确认 GREEN**

重复步骤 2 命令，预期全部通过。

### Task 3: 文档台账与完整验证

**文件：**
- 修改：`docs/superpowers/GIS-DESIGN-CHANGES.md`
- 修改：`docs/superpowers/gis-phase3/README.md`
- 修改：`.codex/skills/gis/SKILL.md`
- 修改：`docs/superpowers/GIS-INTEGRATION-PITFALLS.md`

**接口：** 无新增代码接口；记录本次设计变更、进度、验证结果和实现注意事项。

- ✅ **步骤 1：更新设计变更和阶段台账**

新增 2026-08-20 记录，说明设施详情走启用绑定、批量 latest 支持 ID/编号并复用时间粒度逻辑，不新增权限码或数据库字段。

- ✅ **步骤 2：更新技能进度与复盘**

在 `.codex/skills/gis/SKILL.md` 当前进度追加本功能结果；在 `docs/superpowers/GIS-INTEGRATION-PITFALLS.md` 按“现象 → 根因 → 解决方案 → 相关文件”记录聚合接口避免重复查询逻辑和错误关联字段的经验。

- ✅ **步骤 3：运行聚焦回归和编译**

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) bash mvnw -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -DskipTests=false -Dtest=GisHydraulicFacilityDetailServiceTest,GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
JAVA_HOME=$(/usr/libexec/java_home -v 25) bash mvnw -pl ruoyi-modules/ruoyi-gis -am -DskipTests package
git diff --check
```

预期：聚焦测试通过、reactor 打包成功、`git diff --check` 无输出。

- ✅ **步骤 4：核对最终差异**

确认只包含本功能代码、测试、计划和 GIS 台账更新，不包含无关格式化或用户其他修改。
