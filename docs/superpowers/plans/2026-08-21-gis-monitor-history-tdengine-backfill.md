# GIS 历史监测数据 TDengine 全量回填实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (recommended) or superpowers:subagent-driven-development to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在停写窗口内，将 MySQL `gis_monitor_data_history` 的全部有效存量追加写入现有 TDengine 历史超级表，保留 TDengine 已有数据，并支持失败断点续跑和迁移后校验。

**Architecture:** 使用 MySQL 迁移状态表保存单例任务状态、源快照和最后成功 `history_id`。自定义 MyBatis Mapper 按 `history_id` 游标批量读取历史表并关联设备编码；迁移服务将每行转换为现有 `GisMonitorDataHistoryTaos.from(history, deviceCode)`，交给现有 `GisMonitorDataHistoryTaosService.insertBatch` 按设备指标子表批量写入。一次性 Spring Runner 默认关闭，使用最低执行顺序等待 TDengine Store 完成超级表初始化；失败只推进已成功批次的游标，不清理或去重 TDengine 已有数据。

**Tech Stack:** JDK 25、Spring Boot、Spring `ApplicationRunner`、MyBatis、MyBatis-Plus、dynamic-datasource、TDengine REST JDBC、JUnit 5、Mockito。

## Global Constraints

- 迁移期间必须停止设备上报、手工写入、模拟写入和其他监测数据写入。
- MySQL 有效历史记录按 `del_flag = '0'` 全量迁移；当前数据画像约 1,983,407 条，设备编码缺失为 0。
- 保留 TDengine 当前数据；不执行清库、清超级表、清子表或跨库去重。
- 目标写入必须复用 `GisMonitorDataHistoryTaos.from(...)`、`GisMonitorDataHistoryTaosTable.childTable(...)` 和 `GisMonitorDataHistoryTaosService.insertBatch(...)`，不得复制 SQL 拼接逻辑。
- 游标只有在对应 TDengine 批次成功后才能推进；异常立即停止，允许从最后成功游标继续。
- Runner 配置默认关闭，生产启用时只能有一个应用实例打开迁移开关。
- GIS 表名使用 `gis_` 前缀，SQL 表和字段补充中文注释；Java 类型和公共方法遵循 GIS JavaDoc 与 `@author Liu Hao` 规范。
- 全部测试和 Maven 编译使用 JDK 25；完成后同步 `GIS-DESIGN-CHANGES.md`、`gis-phase3/README.md` 和 `GIS-INTEGRATION-PITFALLS.md`。

---

## Task 1: Add migration state model, schema, and configuration

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/config/GisMonitorHistoryMigrationProperties.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMonitorHistoryMigration.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorHistoryMigrationMapper.java`
- Modify: `script/sql/gis.sql` near the GIS history tables
- Create: `script/sql/update/2026-08-21-gis-monitor-history-tdengine-backfill.sql`
- Modify: `ruoyi-admin/src/main/resources/application-dev.yml`
- Modify: `ruoyi-admin/src/main/resources/application-prod.yml`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMonitorHistoryMigrationPolicyTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/config/GisMonitorHistoryMigrationPropertiesTest.java`

**Interfaces:**
- `GisMonitorHistoryMigrationProperties` binds `gis.monitor-history-migration` with `enabled=false`, `batchSize=5000`, `startHistoryId=0`.
- `GisMonitorHistoryMigrationMapper` exposes `GisMonitorHistoryMigration selectByMigrationKey(String migrationKey)`, `int insertState(GisMonitorHistoryMigration state)`, `int updateProgress(Long migrationId, Long migratedCount, Long lastHistoryId)`, `int markSuccess(Long migrationId, Long targetAfterCount, LocalDateTime finishedAt)`, and `int markFailed(Long migrationId, String errorMessage, LocalDateTime finishedAt)` against the MySQL singleton state row.
- State fields are `migrationId`, `migrationKey`, `status`, `sourceTotal`, `sourceMaxHistoryId`, `migratedCount`, `lastHistoryId`, `targetBeforeCount`, `targetAfterCount`, `errorMessage`, `startedAt`, and `finishedAt`.

- [ ] **Step 1: Write the failing policy and binding tests**

  Assert the SQL creates `gis_monitor_history_migration` with a unique `migration_key`, Chinese comments, a status field, source snapshot fields, progress cursor, timestamps, and no TDengine DDL. Assert default binding is disabled with batch size 5000 and start cursor 0.

- [ ] **Step 2: Run the focused tests and verify the expected failure**

  Run:

  ```bash
  JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
  PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisMonitorHistoryMigrationPolicyTest,GisMonitorHistoryMigrationPropertiesTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: tests fail because the migration state SQL, properties class, and mapper contract do not exist.

- [ ] **Step 3: Add the state table, properties, and mapper contract**

  Add the singleton table to `script/sql/gis.sql` and the idempotent upgrade script. Use MyBatis `@Update`/`@Insert` or a mapper XML consistent with the module; state updates must use `migration_key` and never rely on an application-local file. Add `@Component` and `@ConfigurationProperties(prefix = "gis.monitor-history-migration")` to the properties class. Keep dev/prod configuration explicitly disabled and do not add credentials to the new block.

- [ ] **Step 4: Run the focused tests and verify they pass**

  Re-run the command from Step 2. Expected: PASS, with all SQL comments, table names, default values, and configuration keys asserted.

- [ ] **Step 5: Commit the task**

  ```bash
  git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/config/GisMonitorHistoryMigrationProperties.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMonitorHistoryMigration.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorHistoryMigrationMapper.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMonitorHistoryMigrationPolicyTest.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/config/GisMonitorHistoryMigrationPropertiesTest.java \
    script/sql/gis.sql script/sql/update/2026-08-21-gis-monitor-history-tdengine-backfill.sql \
    ruoyi-admin/src/main/resources/application-dev.yml ruoyi-admin/src/main/resources/application-prod.yml
  git commit -m "feat(gis): 增加历史数据迁移状态配置"
  ```

## Task 2: Implement MySQL cursor source query

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/param/GisMonitorDataHistoryMigrationRow.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorHistoryMigrationSnapshot.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDataHistoryMigrationSourceMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/resources/mapper/gis/GisMonitorDataHistoryMigrationSourceMapper.xml`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mapper/GisMonitorDataHistoryMigrationSourceMapperTest.java`

**Interfaces:**
- `GisMonitorDataHistoryMigrationSourceMapper.selectSourceSnapshot()` returns `GisMonitorHistoryMigrationSnapshot(sourceTotal, sourceMaxHistoryId, minCollectTime, maxCollectTime, invalidDeviceCodeCount)` for `del_flag='0'`.
- `GisMonitorDataHistoryMigrationSourceMapper.selectAfterHistoryId(long lastHistoryId, long sourceMaxHistoryId, int limit)` returns `List<GisMonitorDataHistoryMigrationRow>` ordered by `history_id ASC`.
- `GisMonitorDataHistoryMigrationRow.toHistory()` converts the row to `GisMonitorDataHistory`; `getDeviceCode()` supplies the TDengine tag. The snapshot reports missing devices or blank codes through `invalidDeviceCodeCount` for fail-fast diagnostics.

- [ ] **Step 1: Write failing mapper/XML tests**

  Parse the mapper XML and assert the source query contains the `gis_monitor_data_history` to `gis_monitor_device` join, `del_flag = '0'`, `history_id >`, `history_id <=`, ascending order, and `limit`. Assert no `${}` interpolation and that the invalid-device query is available.

- [ ] **Step 2: Run the mapper tests and verify the expected failure**

  ```bash
  JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
  PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisMonitorDataHistoryMigrationSourceMapperTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: FAIL because the source mapper and XML are absent.

- [ ] **Step 3: Add the migration row and cursor SQL**

  Map every history column needed by `GisMonitorDataHistoryTaos.from(...)` plus `device_code`. Keep source reads on the default MySQL `master` data source; do not annotate the mapper with `@DS("tdengine")`. Use parameter binding for all values and preserve `history_id` ordering.

- [ ] **Step 4: Run mapper tests and verify they pass**

  Re-run the focused command. Expected: PASS, including XML parsing and `BoundSql` assertions for the snapshot, cursor, and invalid-code queries.

- [ ] **Step 5: Commit the task**

  ```bash
  git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/param/GisMonitorDataHistoryMigrationRow.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorHistoryMigrationSnapshot.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDataHistoryMigrationSourceMapper.java \
    ruoyi-modules/ruoyi-gis/src/main/resources/mapper/gis/GisMonitorDataHistoryMigrationSourceMapper.xml \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mapper/GisMonitorDataHistoryMigrationSourceMapperTest.java
  git commit -m "feat(gis): 增加历史数据游标读取"
  ```

## Task 3: Implement migration service and ordered Runner

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMonitorHistoryMigrationService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorHistoryMigrationServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorHistoryMigrationResult.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/migration/GisMonitorHistoryMigrationRunner.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStore.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorHistoryMigrationServiceImplTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/migration/GisMonitorHistoryMigrationRunnerTest.java`

**Interfaces:**
- `GisMonitorHistoryMigrationService.execute()` performs one migration run and returns `GisMonitorHistoryMigrationResult` containing status, source total, migrated count, last cursor, and error message.
- `GisMonitorHistoryMigrationService` depends on the MySQL state mapper, source mapper, `GisMonitorHistoryMigrationProperties`, and existing `GisTdengineMonitorDataHistoryStore`; it calls `insertBatch(...)` for writes and `countHistory(null, null)` for target-before/after counts. It must not use `GisMonitorDataWriteServiceImpl`, direct TDengine JDBC, or any MySQL history insert method.
- Runner implements `ApplicationRunner`, is annotated `@ConditionalOnProperty(prefix = "gis.monitor-history-migration", name = "enabled", havingValue = "true")` and `@Order(Ordered.LOWEST_PRECEDENCE)`, and invokes `execute()` once.
- `GisTdengineMonitorDataHistoryStore` receives `@Order(0)` on its existing `ApplicationRunner` implementation so database/super-table initialization completes before the migration Runner.

- [ ] **Step 1: Write failing service tests**

  Cover four behaviors:

  1. Disabled configuration does not create the Runner.
  2. A fresh run snapshots the source, converts every row with `GisMonitorDataHistoryTaos.from`, calls the Taos service, and updates progress only after a successful batch.
  3. A Taos exception marks the state `FAILED`, preserves the previous `lastHistoryId`, and does not read the next cursor page.
  4. A prior `SUCCESS` state is a no-op; a prior `FAILED` state resumes from its stored `lastHistoryId` and does not reset it to the configured start cursor.

- [ ] **Step 2: Run the service tests and verify the expected failure**

  ```bash
  JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
  PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisMonitorHistoryMigrationServiceImplTest,GisMonitorHistoryMigrationRunnerTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: FAIL because the service, result type, and Runner do not exist.

- [ ] **Step 3: Implement the migration service**

  On a fresh run, first require `tdengineStore.countHistory(null, null)` to succeed, then persist `RUNNING`, source total/max cursor, the exact target-before count, and `lastHistoryId = startHistoryId`. Loop while the source page is nonempty and `lastHistoryId < sourceMaxHistoryId`; convert rows in input order, call `tdengineStore.insertBatch(rows)`, then update `migratedCount` and `lastHistoryId` in MySQL. Use a single-threaded loop with no asynchronous executor. Do not annotate the migration service with a long-running transaction; each source read, TDengine write, and progress update must complete independently. Before the loop, inspect `invalidDeviceCodeCount` and fail instead of writing partial data. Mark `SUCCESS` only after the final empty page, require the target-after count to equal `targetBeforeCount + sourceTotal`, and record `finishedAt`; catch `RuntimeException`, mark `FAILED`, retain the last successful cursor, and rethrow so the Runner logs a failed startup task.

- [ ] **Step 4: Implement the ordered conditional Runner**

  Add `@Order(0)` to the TDengine Store runner. Keep the migration Runner bean absent when `enabled=false`; when enabled, invoke the service exactly once at `Ordered.LOWEST_PRECEDENCE`. Do not make the migration Runner itself `@DS("tdengine")`; source/state operations must remain MySQL while the Store switches to TDengine through its existing annotation.

- [ ] **Step 5: Run service and Runner tests and verify they pass**

  Re-run the focused command from Step 2. Expected: PASS, including success, failure, resume, disabled bean, and runner ordering assertions.

- [ ] **Step 6: Commit the task**

  ```bash
  git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMonitorHistoryMigrationService.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorHistoryMigrationServiceImpl.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorHistoryMigrationResult.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/migration/GisMonitorHistoryMigrationRunner.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStore.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorHistoryMigrationServiceImplTest.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/migration/GisMonitorHistoryMigrationRunnerTest.java
  git commit -m "feat(gis): 实现历史数据全量回填任务"
  ```

## Task 4: Add migration validation and operational runbook

**Files:**
- Create: `docs/superpowers/gis-phase3/gis-monitor-history-tdengine-backfill-runbook.md`
- Modify: `script/sql/update/2026-08-21-gis-monitor-history-tdengine-backfill.sql`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMonitorHistoryMigrationVerificationPolicyTest.java`

**Interfaces:**
- The runbook documents the exact stop-write checklist, configuration override, startup command, state queries, MySQL source snapshot SQL, TDengine count/group/time SQL, sample comparison SQL, restart-from-cursor procedure, and post-success rollback to `enabled=false`.
- The SQL script contains comments and read-only verification SQL templates only; it must not execute TDengine statements through a MySQL client.

- [ ] **Step 1: Write failing policy tests for the runbook and SQL**

  Assert the runbook explicitly states append-only behavior, no TDengine cleanup, no cross-database deduplication, source `del_flag='0'`, cursor resume, and the configured batch size. Assert the SQL file contains source total/max/time, source-type, device-metric grouping, TDengine total/time, and delta verification templates.

- [ ] **Step 2: Run the policy test and verify the expected failure**

  ```bash
  JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
  PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisMonitorHistoryMigrationVerificationPolicyTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: FAIL because the runbook and verification templates are incomplete.

- [ ] **Step 3: Add the operational runbook and verification SQL**

  Include the known baseline values (`1,983,407` MySQL rows, 15 devices, 118 device-metric pairs, 0 missing device codes) as an observed preflight example, but require operators to rerun the snapshot queries immediately before execution. State that existing TDengine data is retained and the expected post-migration count is `target_before_count + source_total`.

- [ ] **Step 4: Run the policy test and verify it passes**

  Re-run the focused command from Step 2. Expected: PASS.

- [ ] **Step 5: Commit the task**

  ```bash
  git add docs/superpowers/gis-phase3/gis-monitor-history-tdengine-backfill-runbook.md \
    script/sql/update/2026-08-21-gis-monitor-history-tdengine-backfill.sql \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMonitorHistoryMigrationVerificationPolicyTest.java
  git commit -m "docs(gis): 增加历史数据迁移验收手册"
  ```

## Task 5: Update design ledgers and run verification

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`

- [ ] **Step 1: Add the implementation result to the ledgers**

  Update `GIS-CHANGE-0145` from design-confirmed to implemented only after the real migration and verification commands finish. Add the implementation plan link, commit IDs, source/target counts, and any observed TDengine or JDBC issue. Add a phase3 row linking the runbook and verification evidence. Append a four-part pitfall entry describing why large cross-database backfills require a persisted post-success cursor rather than an in-memory or pre-write cursor, and update the GIS skill current progress and known issues.

- [ ] **Step 2: Run focused tests and compile**

  ```bash
  JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
  PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisMonitorHistoryMigrationPolicyTest,GisMonitorHistoryMigrationPropertiesTest,\
  GisMonitorDataHistoryMigrationSourceMapperTest,GisMonitorHistoryMigrationServiceImplTest,\
  GisMonitorHistoryMigrationRunnerTest,GisMonitorHistoryMigrationVerificationPolicyTest \
  -Dsurefire.failIfNoSpecifiedTests=false test

  mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
  git diff --check
  ```

- [ ] **Step 3: Run the real migration only after preflight**

  1. Stop all device and manual monitoring writes.
  2. Rerun MySQL and TDengine preflight queries from the runbook.
  3. Set `gis.monitor-history-migration.enabled=true` for exactly one application instance.
  4. Start the application and monitor the migration state row and logs.
  5. On failure, leave writes stopped, inspect `last_history_id`, correct the root cause, and restart from the persisted cursor.
  6. On success, set the flag back to `false`, restart the application, and rerun all count/group/time/sample validation queries.

- [ ] **Step 4: Record real migration evidence**

  Update the phase ledger, global design change, and runbook result with actual source total, TDengine before/after totals, elapsed time, cursor, and validation output. Do not claim completion from unit tests alone; real TDengine execution is required.

- [ ] **Step 5: Commit the final implementation and evidence**

  ```bash
  git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase3/README.md \
    .codex/skills/gis/SKILL.md docs/superpowers/GIS-INTEGRATION-PITFALLS.md
  git commit -m "docs(gis): 记录历史数据迁移验收结果"
  ```

## Final Verification

After all tasks, run the focused tests, `ruoyi-gis` full test suite, reactor compile, `git diff --check`, and the real MySQL/TDengine verification queries. The final report must distinguish automated test evidence from real migration evidence and state that TDengine existing data was retained.
