# 通过排水户获取排口接口实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增按排水户 ID 直接查询关联排口的只读接口，不校验所属对象类型。

**Architecture:** `GisOutfallMapper` 新增仅按 `target_id` 过滤的默认查询方法；`IGisOutfallService`/`GisOutfallServiceImpl` 增加 `listByDrainageUser`，复用 `GisRelationResponseAssembler.enrichOutfalls` 补全关联响应；`GisOutfallController` 增加 `GET /gis/outfall/drainage-user/{enterpriseId}`，权限复用 `gis:outfall:list`。

**Tech Stack:** JDK 25、Spring Boot、MyBatis-Plus `BaseMapperPlus`/Lambda Wrapper、JUnit 5、Mockito、AssertJ、RuoYi `R`。

## Global Constraints

- GIS 代码必须位于 `ruoyi-modules/ruoyi-gis`。
- 所有新增 Java 方法、字段补充中文 JavaDoc，并使用 `@author Liu Hao`。
- 只按 `target_id` 直接关联查询，不追加 `target_type` 条件。
- 不新增数据表、字段、菜单或 SQL 权限；接口复用 `gis:outfall:list`。
- 测试和 Maven 验证显式使用 JDK25，并设置 `-Dmaven.test.skip=false`。

## 文件清单与职责

- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisOutfallMapper.java`：新增 `selectByTargetId` 默认方法。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisOutfallService.java`：公开 `listByDrainageUser` 方法签名。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisOutfallServiceImpl.java`：实现按 `targetId` 查询与关联响应补全。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisOutfallController.java`：增加只读查询接口。
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallByDrainageUserServiceTest.java`：服务与 Mapper 契约测试。
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisOutfallByDrainageUserControllerPolicyTest.java`：Controller 路由、参数和权限契约测试。

### Task 1: 编写服务与 Mapper 红灯测试

**Files:**
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallByDrainageUserServiceTest.java`

**Interfaces:**
- Produces `IGisOutfallService.listByDrainageUser(Long enterpriseId)`，返回 `List<GisOutfallVo>`。
- Produces `GisOutfallMapper.selectByTargetId(Long targetId)`，返回 `List<GisOutfallVo>`。

- [ ] **Step 1: 创建 `GisOutfallByDrainageUserServiceTest`**

  `@SpringJUnitConfig` + Mockito Mapper Bean，覆盖：不同 `targetType` 排口均返回、无关联排口返回空列表、`enterpriseId` 为空不触发 Mapper 查询、`selectByTargetId` wrapper 不含 `target_type` 且含 `target_id =` 与排序、空 ID 不触发 SQL。

- [ ] **Step 2: 运行失败测试确认契约先红**

  ```bash
  JAVA_HOME=$(/usr/libexec/java_home -v 25) ./mvnw -pl ruoyi-modules/ruoyi-gis -am \
    -Dmaven.test.skip=false -DskipTests=false \
    -Dtest=GisOutfallByDrainageUserServiceTest \
    -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: FAIL，原因是 `listByDrainageUser` 与 `selectByTargetId` 尚未实现。

### Task 2: 实现 Mapper、Service 与 Controller

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisOutfallMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisOutfallService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisOutfallServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisOutfallController.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisOutfallByDrainageUserControllerPolicyTest.java`

**Interfaces:**
- Consumes `GisOutfallMapper.selectByTargetId(Long targetId)`。
- Produces `GET /gis/outfall/drainage-user/{enterpriseId}`，权限 `gis:outfall:list`，返回 `R<List<GisOutfallVo>>`。

- [ ] **Step 1: 实现 Mapper 默认方法 `selectByTargetId`**

  空 ID 返回 `List.of()`；非空时 `Wrappers.lambdaQuery(GisOutfall.class).eq(GisOutfall::getTargetId, targetId).orderByAsc(GisOutfall::getOutfallCode, GisOutfall::getOutfallId)`，不追加 `target_type` 条件。

- [ ] **Step 2: 实现 Service 接口与实现**

  `listByDrainageUser(Long enterpriseId)`：空 ID 返回 `List.of()`；否则 `outfallMapper.selectByTargetId(enterpriseId)` 后调用 `relationResponseAssembler.enrichOutfalls(records)` 并返回。

- [ ] **Step 3: 实现 Controller 方法**

  ```java
  @SaCheckPermission("gis:outfall:list")
  @GetMapping("/drainage-user/{enterpriseId}")
  public R<List<GisOutfallVo>> listByDrainageUser(
      @NotNull(message = "排水户ID不能为空") @PathVariable Long enterpriseId) {
      return R.ok(outfallService.listByDrainageUser(enterpriseId));
  }
  ```

- [ ] **Step 4: 创建 `GisOutfallByDrainageUserControllerPolicyTest`**

  断言 `@GetMapping("/drainage-user/{enterpriseId}")`、`@SaCheckPermission("gis:outfall:list")`、`@PathVariable Long enterpriseId`、`R<List<GisOutfallVo>>` 返回类型、无 `@PostMapping`。

- [ ] **Step 5: 运行目标测试并确认全绿**

  ```bash
  JAVA_HOME=$(/usr/libexec/java_home -v 25) ./mvnw -pl ruoyi-modules/ruoyi-gis -am \
    -Dmaven.test.skip=false -DskipTests=false \
    -Dtest=GisOutfallByDrainageUserServiceTest,GisOutfallByDrainageUserControllerPolicyTest \
    -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: 两个新增测试类全部通过，既有排口相关测试不受影响。

### Task 3: 全量验证与文档台账

- [ ] **Step 1: 运行目标回归、主代码编译和空白检查**

  ```bash
  JAVA_HOME=$(/usr/libexec/java_home -v 25) ./mvnw -pl ruoyi-modules/ruoyi-gis -am \
    -Dmaven.test.skip=false -DskipTests=false \
    -Dtest=GisOutfallByDrainageUserServiceTest,GisOutfallByDrainageUserControllerPolicyTest,GisOutfallServiceImplTest,GisOutfallDrainageUserTopologyServiceTest,GisOutfallTopologyControllerPolicyTest \
    -Dsurefire.failIfNoSpecifiedTests=false test
  JAVA_HOME=$(/usr/libexec/java_home -v 25) ./mvnw -pl ruoyi-modules/ruoyi-gis -am -DskipTests=true compile
  git diff --check
  ```

  Expected: 新增测试与既有排口、拓扑回归全部通过；编译成功；`git diff --check` 无输出。

- [ ] **Step 2: 更新设计变更台账、一期台账与 GIS 技能**

  在 `docs/superpowers/GIS-DESIGN-CHANGES.md` 增加 `GIS-CHANGE-0177`；在 `docs/superpowers/gis-phase1/README.md` 关联查询区补充实现行；在 `.codex/skills/gis/SKILL.md` 当前进度追加接口与验证记录；在 `docs/superpowers/GIS-INTEGRATION-PITFALLS.md` 追加本次复盘（如无新坑点，记录“未发现新增集成陷阱”）。

- [ ] **Step 3: 提交**

  ```bash
  git add ruoyi-modules/ruoyi-gis/src docs/superpowers .codex/skills/gis/SKILL.md
  git commit -m "feat: 增加通过排水户获取排口接口"
  git status --short
  ```

  Expected: 工作区只保留用户已有的无关变更（如有），本功能相关文件均已提交。

## 完成标准

- [ ] `GET /gis/outfall/drainage-user/{enterpriseId}` 按 `target_id` 直接返回关联排口，不做类型过滤。
- [ ] 空 ID、无关联排口、任意 `target_type` 均有明确且稳定的处理。
- [ ] Controller 权限复用 `gis:outfall:list`，无新增 SQL 和数据表。
- [ ] 新增测试、既有排口/拓扑测试、JDK25 编译和 `git diff --check` 均完成。
- [ ] 全局设计变更、一期台账和 GIS 技能进度同步更新。
