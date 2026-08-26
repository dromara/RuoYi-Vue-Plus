# 排口上游排水户拓扑分析实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增排口上游排水户分析接口，按排口节点沿启用管网持续追溯上游节点，并返回三类所属对象对应的完整排水户清单。

**Architecture:** 在排口业务 Service 增加专用分析方法和结果 VO；Mapper 使用 Lambda Wrapper 批量查询启用管网、启用排口和排水户，Service 使用应用层广度优先遍历与 `LinkedHashSet` 防环去重；Controller 新增只读 query-param 接口，复用 `gis:topology:query` 权限。现有 `/gis/topology/{bizType}/{bizId}` 和拓扑边响应不改造。

**Tech Stack:** JDK 25、Spring Boot、MyBatis-Plus `BaseMapperPlus`/Lambda Wrapper、JUnit 5、Mockito、AssertJ、RuoYi `R`/`ServiceException`。

## Global Constraints

- GIS 代码必须位于 `ruoyi-modules/ruoyi-gis`，GIS 表名使用 `gis_` 前缀。
- 所有新增 Java 类、字段和公共方法补充中文 JavaDoc，并使用 `@author Liu Hao`。
- 不新增表、字段、拓扑边或 SQL 菜单权限；接口复用 `gis:topology:query`。
- 管网只追溯 `GisCommonStatusEnum.ENABLED`，排口只筛选启用状态。
- 排水户类型只接受 `GisOutfallTargetTypeEnum.enterpriseCodes()` 对应的 `COMPANY`、`PUBLIC`、`RESIDENTIAL`。
- `outfallId` 与 `outfallCode` 同时存在时只使用 ID；ID 查询失败不回退编号。
- 节点遍历必须终止于无新上游节点，并用访问集合防止环路；不得设置固定最大深度作为业务终止条件。
- 排水户按 `enterpriseId` 去重，返回完整 `GisEnterpriseVo`；缺失的脏关联跳过，不阻断其他结果。
- 测试和 Maven 验证显式使用 JDK25，并设置 `-Dmaven.test.skip=false`。

## 文件清单与职责

将要创建或修改的文件如下，实施时不要扩大到前端或现有通用拓扑接口：

- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisOutfallDrainageUserAnalysisVo.java`：承载起始排口、节点编号、排水户清单和总数。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineMapper.java`：增加按终点节点集合批量查询启用管网的方法。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisOutfallMapper.java`：增加按排口编号查询 VO、按节点集合查询启用排水户排口的方法。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java`：增加按 ID 集合批量查询排水户 VO 的方法。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisOutfallService.java`：公开分析方法签名。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisOutfallServiceImpl.java`：实现输入解析、BFS 追溯、排口筛选和排水户批量回填。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisOutfallController.java`：增加 GET 分析接口和权限注解。
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallDrainageUserTopologyServiceTest.java`：服务层行为测试。
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisOutfallTopologyControllerPolicyTest.java`：Controller 路由、参数和权限契约测试。

### Task 1: 先写服务层红灯测试和结果契约

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisOutfallDrainageUserAnalysisVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisOutfallService.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallDrainageUserTopologyServiceTest.java`

**Interfaces:**
- Produces `GisOutfallDrainageUserAnalysisVo`，字段固定为 `GisOutfallVo outfall`、`List<String> nodeCodes`、`List<GisEnterpriseVo> drainageUsers`、`Long total`。
- Produces `IGisOutfallService.analyzeDrainageUsers(Long outfallId, String outfallCode)`，返回上述 VO。

- [ ] **Step 1: 创建结果 VO 和服务接口的最小契约**

  VO 使用 `@Data`、`Serializable`、`serialVersionUID` 和中文字段 JavaDoc；接口方法 JavaDoc 明确 ID 优先、编号兜底的参数语义。

- [ ] **Step 2: 编写服务层失败测试**

  使用现有 GIS 测试风格的 `@SpringJUnitConfig` + Mockito Mapper Bean，覆盖以下行为：

  ```java
  @Test
  void idTakesPrecedenceWhenBothInputsProvided() {
      when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L, "OF-ID", "N-100"));
      when(outfallMapper.selectVoByOutfallCode("OF-CODE")).thenReturn(outfall(101L, "OF-CODE", "N-101"));
      when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("N-100"))).thenReturn(List.of());
      when(outfallMapper.selectEnabledDrainageUsersByNodeCodes(List.of("N-100"))).thenReturn(List.of());

      GisOutfallDrainageUserAnalysisVo result = service.analyzeDrainageUsers(100L, "OF-CODE");

      assertThat(result.getOutfall().getOutfallId()).isEqualTo(100L);
      verify(outfallMapper, never()).selectVoByOutfallCode("OF-CODE");
  }

  @Test
  void rejectsMissingInputAndMissingNodeCode() {
      assertThatThrownBy(() -> service.analyzeDrainageUsers(null, " "))
          .isInstanceOf(ServiceException.class)
          .hasMessage("排口ID或排口编号至少传入一个");
      when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L, "OF-001", null));
      assertThatThrownBy(() -> service.analyzeDrainageUsers(100L, null))
          .isInstanceOf(ServiceException.class)
          .hasMessage("排口未配置节点编号");
  }
  ```

  同时准备按编号成功、ID 不存在不回退编号、编号不存在的断言。

- [ ] **Step 3: 运行失败测试确认契约先红**

  Run:

  ```bash
  JAVA_HOME=$(/usr/libexec/java_home -v 25) ./mvnw -pl ruoyi-modules/ruoyi-gis -am \
    -Dmaven.test.skip=false -DskipTests=false \
    -Dtest=GisOutfallDrainageUserTopologyServiceTest \
    -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: FAIL，原因是分析方法和 Mapper 批量方法尚未实现；不得以跳过测试作为通过依据。

- [ ] **Step 4: 提交测试契约**

  ```bash
  git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisOutfallDrainageUserAnalysisVo.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisOutfallService.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallDrainageUserTopologyServiceTest.java
  git commit -m "test: 补充排口排水户拓扑分析契约"
  ```

### Task 2: 实现 Mapper 批量查询并补 Mapper 行为测试

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisOutfallMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallDrainageUserTopologyServiceTest.java`

**Interfaces:**
- `GisPipelineMapper.selectEnabledByEndNodeCodes(Collection<String> nodeCodes)`：返回 `List<GisPipelineVo>`，过滤 `end_node_id IN nodeCodes` 和启用状态，按 `pipelineCode`、`pipelineId` 升序。
- `GisOutfallMapper.selectVoByOutfallCode(String outfallCode)`：按编号精确查询首条 VO，按排口 ID 升序；空编号返回 `null`。
- `GisOutfallMapper.selectEnabledDrainageUsersByNodeCodes(Collection<String> nodeCodes)`：返回启用排口 VO，过滤节点集合和 `GisOutfallTargetTypeEnum.enterpriseCodes()`，按排口编号、ID 升序；空节点集合返回空列表。
- `GisEnterpriseMapper.selectVoByIds(Collection<Long> enterpriseIds)`：返回完整 `GisEnterpriseVo`，过滤 ID 集合，按排水户编号、名称、ID 升序；空 ID 集合返回空列表。

- [ ] **Step 1: 在现有 Mapper 风格中加入空集合保护和 Lambda 条件**

  所有方法先过滤空白节点编号/空 ID，空集合立即返回 `List.of()`；非空时使用 `Wrappers.lambdaQuery(...)`、`.in(...)`、`.eq(...)`、`.orderByAsc(...)`。管网状态使用 `GisCommonStatusEnum.ENABLED.getCode()`，排口类型使用 `GisOutfallTargetTypeEnum.enterpriseCodes()`，不得写裸编码列表。

- [ ] **Step 2: 增加 Mapper 条件捕获测试**

  在服务测试或独立测试中通过 `ArgumentCaptor<LambdaQueryWrapper<...>>` 约束三类查询包含 `IN`、状态和所属对象类型条件；另外验证空集合不触发 Mapper 查询 SQL。测试只验证 wrapper 契约，不把 Mockito 返回值误当作真实数据库过滤结果。

- [ ] **Step 3: 运行 Mapper/服务编译测试**

  ```bash
  JAVA_HOME=$(/usr/libexec/java_home -v 25) ./mvnw -pl ruoyi-modules/ruoyi-gis -am \
    -Dmaven.test.skip=false -DskipTests=false \
    -Dtest=GisOutfallDrainageUserTopologyServiceTest \
    -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: Mapper 方法可编译，新增 wrapper 契约测试通过；服务行为测试仍可能因 BFS 尚未实现而失败。

- [ ] **Step 4: 提交 Mapper 能力**

  ```bash
  git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineMapper.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisOutfallMapper.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallDrainageUserTopologyServiceTest.java
  git commit -m "feat: 增加排口拓扑批量查询能力"
  ```

### Task 3: 实现 Service 的广度优先上游追溯和排水户组装

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisOutfallServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallDrainageUserTopologyServiceTest.java`

**Interfaces:**
- Consumes the four Mapper methods from Task 2 and `GisRelationResponseAssembler.enrichOutfalls(...)` for the returned source outfall.
- Produces `GisOutfallDrainageUserAnalysisVo` with non-null `nodeCodes`, `drainageUsers`, and `total`.

- [ ] **Step 1: 补齐 BFS、分叉、环路和状态过滤红灯测试**

  测试数据至少包含：`N-ROOT` 的两条上游管网到 `N-A/N-B`，`N-A` 再到 `N-C`，以及 `N-C -> N-ROOT` 的环路；Mock 每一轮 `selectEnabledByEndNodeCodes` 返回已排序管网。断言节点顺序为 `N-ROOT,N-A,N-B,N-C`，无重复且查询在环路后停止。

  另测禁用管网不返回到下一轮、无上游时只保留起始节点、管网起点为空被忽略。

- [ ] **Step 2: 补齐三类排水户、排除其他类型和去重测试**

  让同一排水户 ID 由两个节点下的不同排口关联，另放入一个 `RIVER` 排口、一个禁用排口和一个不存在的排水户 ID；断言 Mapper 只收到三类类型条件，最终 `drainageUsers` 只含有效排水户且每个 ID 一次，`total` 等于列表大小。

- [ ] **Step 3: 实现排口解析和 BFS 算法**

  在 `GisOutfallServiceImpl` 增加 `analyzeDrainageUsers`：

  ```java
  public GisOutfallDrainageUserAnalysisVo analyzeDrainageUsers(Long outfallId, String outfallCode) {
      GisOutfallVo source = resolveSourceOutfall(outfallId, outfallCode);
      String rootNode = requireNodeCode(source);
      LinkedHashSet<String> nodeCodes = new LinkedHashSet<>();
      nodeCodes.add(rootNode);
      List<String> frontier = List.of(rootNode);
      while (!frontier.isEmpty()) {
          List<GisPipelineVo> pipelines = pipelineMapper.selectEnabledByEndNodeCodes(frontier);
          List<String> next = new ArrayList<>();
          for (GisPipelineVo pipeline : pipelines) {
              String startNode = StringUtils.trim(pipeline.getStartNodeId());
              if (StringUtils.isNotBlank(startNode) && nodeCodes.add(startNode)) {
                  next.add(startNode);
              }
          }
          frontier = next;
      }
      List<GisOutfallVo> linkedOutfalls = outfallMapper.selectEnabledDrainageUsersByNodeCodes(nodeCodes);
      LinkedHashSet<Long> enterpriseIds = linkedOutfalls.stream()
          .map(GisOutfallVo::getTargetId)
          .filter(Objects::nonNull)
          .collect(Collectors.toCollection(LinkedHashSet::new));
      List<GisEnterpriseVo> drainageUsers = enterpriseMapper.selectVoByIds(enterpriseIds);
      return buildAnalysisResult(source, nodeCodes, drainageUsers);
  }
  ```

  实际实现应沿用项目 import、`StringUtils` 和 Java 集合风格；不要复制固定深度递归。`resolveSourceOutfall` 按 ID 优先，ID 为空才按编号，两个查询都找不到时抛 `ServiceException("排口不存在")`；节点为空抛 `ServiceException("排口未配置节点编号")`。对返回 source 调用已有关联对象组装器，保证 `GisOutfallVo` 与普通详情响应一致。

- [ ] **Step 4: 运行服务行为测试并确认全绿**

  ```bash
  JAVA_HOME=$(/usr/libexec/java_home -v 25) ./mvnw -pl ruoyi-modules/ruoyi-gis -am \
    -Dmaven.test.skip=false -DskipTests=false \
    -Dtest=GisOutfallDrainageUserTopologyServiceTest \
    -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: 排口解析、节点 BFS、环路保护、启用状态、三类排水户过滤、去重和空结果测试全部 PASS。

- [ ] **Step 5: 提交 Service 实现**

  ```bash
  git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisOutfallServiceImpl.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallDrainageUserTopologyServiceTest.java
  git commit -m "feat: 实现排口上游排水户拓扑分析"
  ```

### Task 4: 增加 Controller 查询入口和契约测试

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisOutfallController.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisOutfallTopologyControllerPolicyTest.java`

**Interfaces:**
- `GET /gis/outfall/topology/drainage-users?outfallId={id}&outfallCode={code}`。
- Controller 调用 `outfallService.analyzeDrainageUsers(outfallId, outfallCode)`，返回 `R<GisOutfallDrainageUserAnalysisVo>`。

- [ ] **Step 1: 编写 Controller 静态契约红灯测试**

  读取 Controller 源码断言存在 `@GetMapping("/topology/drainage-users")`、`@SaCheckPermission("gis:topology:query")`、`outfallId`/`outfallCode` 两个 query 参数、`R<GisOutfallDrainageUserAnalysisVo>` 返回类型，并断言没有新增 `gis:outfall:*` 权限码或 `@PostMapping`。

- [ ] **Step 2: 实现 Controller 方法**

  在现有排口 Controller 的特殊查询方法区域增加：

  ```java
  @SaCheckPermission("gis:topology:query")
  @GetMapping("/topology/drainage-users")
  public R<GisOutfallDrainageUserAnalysisVo> drainageUsers(
      @RequestParam(required = false) Long outfallId,
      @RequestParam(required = false) String outfallCode) {
      return R.ok(outfallService.analyzeDrainageUsers(outfallId, outfallCode));
  }
  ```

  保持 Controller 只做接参、权限和返回包装；参数是否至少有一个由 Service 统一处理，避免 query 参数绑定和 Service 规则分叉。

- [ ] **Step 3: 运行 Controller 契约和服务回归**

  ```bash
  JAVA_HOME=$(/usr/libexec/java_home -v 25) ./mvnw -pl ruoyi-modules/ruoyi-gis -am \
    -Dmaven.test.skip=false -DskipTests=false \
    -Dtest=GisOutfallTopologyControllerPolicyTest,GisOutfallDrainageUserTopologyServiceTest \
    -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: 两个新增测试类全部通过，现有 `GisTopologyServiceImplTest`、`GisOutfallServiceImplTest` 不受影响。

- [ ] **Step 4: 提交 Controller 入口**

  ```bash
  git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisOutfallController.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisOutfallTopologyControllerPolicyTest.java
  git commit -m "feat: 增加排口拓扑分析接口"
  ```

### Task 5: 完成全量验证、文档台账和开发复盘

**Files:**
- Modify: `docs/superpowers/gis-phase1/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes the implementation and test results from Tasks 1-4.
- Produces updated GIS phase status, verification record, and four段式开发复盘。

- [ ] **Step 1: 运行目标回归、主代码编译和空白检查**

  ```bash
  JAVA_HOME=$(/usr/libexec/java_home -v 25) ./mvnw -pl ruoyi-modules/ruoyi-gis -am \
    -Dmaven.test.skip=false -DskipTests=false \
    -Dtest=GisOutfallDrainageUserTopologyServiceTest,GisOutfallTopologyControllerPolicyTest,GisOutfallServiceImplTest,GisTopologyServiceImplTest \
    -Dsurefire.failIfNoSpecifiedTests=false test
  JAVA_HOME=$(/usr/libexec/java_home -v 25) ./mvnw -pl ruoyi-modules/ruoyi-gis -am -DskipTests=true compile
  git diff --check
  ```

  Expected: 新增服务/Controller 测试与既有排口、拓扑回归全部通过；编译成功；`git diff --check` 无输出。若全量测试出现既有基线失败，必须在交付说明中列出具体测试名和失败原因，不得隐瞒。

- [ ] **Step 2: 更新一期台账**

  将 `docs/superpowers/gis-phase1/README.md` 中“排口上游排水户拓扑分析设计”行补充实现提交、目标测试和编译验证，状态改为 `✅ 已完成`；全局 `GIS-CHANGE-0168` 的状态改为 `✅ 已处理`，并保留设计文档链接。

- [ ] **Step 3: 按四段式追加 GIS 复盘**

  在 `docs/superpowers/GIS-INTEGRATION-PITFALLS.md` 追加本次真实遇到的问题，固定使用：

  ```md
  ## 2026-08-26 排口上游排水户拓扑分析

  **现象**：<测试或联调中观察到的具体问题>

  **根因**：<节点遍历、状态过滤、重复关联或权限边界的根因>

  **解决方案**：<最终采用的批量查询、BFS、访问集合和排水户去重规则>

  **相关文件**：<实现、测试和设计文档路径>
  ```

  不写与本次无关的泛化经验；如果没有新增坑点，也记录“未发现新增集成陷阱”，并说明已验证的边界。

- [ ] **Step 4: 更新 GIS 技能当前进度/已知问题**

  在 `.codex/skills/gis/SKILL.md` 当前进度中追加接口、测试命令和提交信息；如有未解决的真实数据或权限问题，写入已知问题，否则明确记录“本功能未新增已知问题”。

- [ ] **Step 5: 提交最终文档和验证结果**

  ```bash
  git add docs/superpowers/gis-phase1/README.md docs/superpowers/GIS-DESIGN-CHANGES.md \
    docs/superpowers/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md
  git commit -m "docs: 完成排口拓扑分析验收记录"
  git status --short
  ```

  Expected: 工作区只保留用户已有的无关变更（如有），本功能相关文件均已提交。

## 完成标准

- [ ] `/gis/outfall/topology/drainage-users` 支持 ID、编号和 ID 优先规则。
- [ ] 启用管网 BFS 追溯所有上游节点，支持分叉并能防止环路。
- [ ] 启用排口按三类所属对象筛选排水户，按 ID 去重并返回完整 `GisEnterpriseVo`。
- [ ] 空输入、对象不存在、节点为空、无上游、脏关联均有明确且稳定的处理。
- [ ] Controller 权限复用 `gis:topology:query`，无新增 SQL 和数据表。
- [ ] 新增测试、既有排口/拓扑测试、JDK25 编译和 `git diff --check` 均完成。
- [ ] 阶段台账、全局变更记录和 GIS 复盘文档同步更新。
