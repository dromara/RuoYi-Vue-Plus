# 水利设施关联设备最新指标扩展实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**目标：** 扩展水利设施详情接口，使每个关联设备同时返回当前分钟级最新指标。

**架构：** 新增设施详情专用设备包装 VO，详情服务继续通过 `gis_device_bind` 获取设备，再调用既有 latest Service 组装指标。通用 `GisMonitorDeviceVo` 和单设备 latest 接口契约保持不变。

**技术栈：** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito、AssertJ。

## 全局约束

- 直接在当前分支实施，不创建 worktree，不切换分支。
- 设备关系只使用 `gis_device_bind` 的启用绑定。
- 指标固定使用 `MINUTE`，复用既有启用指标配置和空值占位逻辑。
- 新增类、字段、方法补充中文 JavaDoc 与 `@author Liu Hao`。

---

### Task 1: 设施详情设备指标包装

**文件：**
- 新建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisHydraulicFacilityDeviceVo.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisHydraulicFacilityDetailVo.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHydraulicFacilityDetailService.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisHydraulicFacilityDetailServiceTest.java`

**接口：**
- `GisHydraulicFacilityDeviceVo.device` 类型为 `GisMonitorDeviceVo`；
- `GisHydraulicFacilityDeviceVo.metrics` 类型为 `List<GisMonitorDataLatestVo>`；
- `GisHydraulicFacilityDetailVo.pumps/electricCabinets/videos` 均改为包装 VO 列表。

- ✅ **步骤 1：先写失败测试**

在现有设施详情测试中注入 `IGisMonitorDataLatestService`，为启用设备配置 latest 返回值，并断言泵站、电柜、视频分组中的每个包装项同时包含原设备和指标列表；补充无指标时设备项仍保留的断言。

- ✅ **步骤 2：运行测试确认 RED**

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) bash mvnw -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -DskipTests=false -Dtest=GisHydraulicFacilityDetailServiceTest -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：因包装 VO、Service 构造依赖和返回类型尚未实现而失败。

- ✅ **步骤 3：实现最小代码**

详情服务新增 `IGisMonitorDataLatestService` 依赖；设备完成启用过滤和类型分组前，映射为包装 VO，并调用 `queryDeviceLatest(deviceId, null, "MINUTE")`。指标服务返回 `null` 时转换为空列表，确保每个设备项稳定返回非空 `metrics`。

- ✅ **步骤 4：运行设施详情测试确认 GREEN**

重复步骤 2 命令，预期全部通过。

### Task 2: 台账与回归验证

**文件：**
- 修改：`docs/superpowers/GIS-DESIGN-CHANGES.md`
- 修改：`docs/superpowers/gis-phase1/README.md`
- 修改：`docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- 修改：`.codex/skills/gis/SKILL.md`

- ✅ **步骤 1：记录设计变更**

记录设施详情设备项现在同时携带分钟级 latest 指标，保持既有关联关系和权限，不新增数据库字段。

- ✅ **步骤 2：运行验证**

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) bash mvnw -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -DskipTests=false -Dtest=GisHydraulicFacilityDetailServiceTest,GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
JAVA_HOME=$(/usr/libexec/java_home -v 25) bash mvnw -pl ruoyi-modules/ruoyi-gis -am -DskipTests package
git diff --check
```

- ✅ **步骤 3：核对最终差异**

确认变更仅包含设施详情响应、测试和 GIS 文档台账。
