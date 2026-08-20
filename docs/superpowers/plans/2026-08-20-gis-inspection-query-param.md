# 检测记录 queryByBiz 参数契约实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将检测记录 `queryByBiz` 接口的业务类型和业务 ID 从路径参数改为 query param。

**Architecture:** 只调整 `GisInspectionRecordController` 的 HTTP 映射和参数注解，保留 Service 内部字符串签名与业务校验；通过策略测试锁定接口契约，避免路径参数回退。

**Tech Stack:** Java 25、Spring Web MVC、JUnit 5、AssertJ、Maven。

## Global Constraints

- 所有 Java 类注释遵循项目规范，作者使用 `@author Liu Hao`。
- GIS 设计变更同步记录到 `docs/superpowers/GIS-DESIGN-CHANGES.md`。
- GIS 二期台账同步记录到 `docs/superpowers/gis-phase2/README.md`。
- 测试使用 JDK 25，并显式保留 Maven 测试执行参数。

### Task 1: 调整 Controller 参数契约

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisInspectionRecordController.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisInspectionRecordPolicyTest.java`

**Interfaces:**
- Produces `GET /gis/inspection-record/by-biz?bizType={bizType}&bizId={bizId}`。
- Keeps `queryByBiz(GisInspectionBizTypeEnum bizType, Long bizId)` and delegates with `bizType.getCode()`。

- [ ] 更新测试反射方法，断言 `@GetMapping` 值为 `/by-biz`。
- [ ] 在测试中断言两个参数均有 `@RequestParam`，名称分别为 `bizType`、`bizId`。
- [ ] 先运行 `GisInspectionRecordPolicyTest`，确认旧实现因路径模板和缺少 `RequestParam` 断言失败。
- [ ] 将 Controller 两个参数改为 `@RequestParam GisInspectionBizTypeEnum bizType` 与 `@RequestParam Long bizId`，保持 Service 调用不变。
- [ ] 重新运行同一测试类，确认通过。

### Task 2: 同步文档、台账并完成回归

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

- [ ] 追加 query 参数契约设计变更、验证结果和状态。
- [ ] 在二期台账新增或更新检测记录接口契约验收记录。
- [ ] 记录现象、根因、解决方案和相关文件四段式复盘。
- [ ] 运行 `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisInspectionRecordPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`。
- [ ] 运行 `git diff --check` 和全仓 `rg` 路径模板扫描。
