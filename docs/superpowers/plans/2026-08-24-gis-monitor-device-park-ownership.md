# 监测设备所属园区与数据权限兼容实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task with verification checkpoints.

**目标：** 为历史部署的 `gis_monitor_device` 补齐可空 `dept_id` 及索引，消除设备列表数据权限查询报错，并在设备列表展示所属园区。

**架构：** 保持现有 GIS 设备领域模型、设备主表部门数据权限和前端园区选择器不变，新增幂等数据库迁移脚本、后端 SQL 契约测试和前端列表列；同时纠正设备列表补全绑定关系的权限边界，`gis_device_bind` 不具备 `dept_id`，其 Mapper 不应用部门数据权限。历史设备不使用 `create_dept` 猜测回填，`dept_id` 为空继续交由现有权限语义处理。

**技术栈：** Java 25、JUnit 5、AssertJ、MySQL 8 增量 SQL、Vue 3、TypeScript、Vitest、VXE Grid。

## 全局约束

- GIS 业务表和迁移脚本使用 `gis_` 前缀，数据库字段和表注释使用中文。
- 所有 Java 类、属性和方法保持现有 `@author Liu Hao` 与 JavaDoc 约定。
- 不修改 `ruoyi-gis` 对 `ruoyi-system` 的模块边界，不新增部门接口或权限。
- 不覆盖工作区已有未提交的 `GisMonitorDeviceServiceImpl.java` JavaDoc 修改。
- 后端测试使用 JDK 25；前端验证使用仓库现有 pnpm/Vitest 方式。
- 遵循 TDD：先写测试并确认失败，再写最小实现，最后回归验证。

---

### 任务 1：建立后端 SQL 缺口的失败契约测试

**文件：**

- 新增：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMonitorDeviceParkSqlPolicyTest.java`
- 参考：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`

**接口与断言：**

- 测试读取 `script/sql/gis.sql` 与 `script/sql/update/2026-08-24-gis-monitor-device-dept-id.sql`。
- 断言全量表定义包含 `dept_id bigint ... comment '所属园区ID（部门ID）'` 和 `idx_gis_monitor_device_dept_id (dept_id)`。
- 断言增量脚本包含 `information_schema.columns` 的字段存在性检查、`information_schema.statistics` 的索引存在性检查、`add column dept_id`、`add key idx_gis_monitor_device_dept_id`，且不得包含回填 `create_dept` 的更新语句。

- [x] **步骤 1：编写失败测试**

```java
@Test
void migrationShouldAddMonitorDeviceDeptIdAndIndexIdempotently() throws Exception {
    String sql = Files.readString(repositoryRoot().resolve(
        "script/sql/update/2026-08-24-gis-monitor-device-dept-id.sql"));

    assertThat(sql).contains("information_schema.columns")
        .contains("add column dept_id bigint null comment '所属园区ID（部门ID）'")
        .contains("information_schema.statistics")
        .contains("add key idx_gis_monitor_device_dept_id (dept_id)")
        .doesNotContain("set dept_id = create_dept")
        .doesNotContain("update gis_monitor_device");
}
```

- [x] **步骤 2：运行失败测试**

运行：

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) PATH="$JAVA_HOME/bin:$PATH" \
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisMonitorDeviceParkSqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：失败，原因是增量脚本尚不存在。

### 任务 2：实现幂等数据库迁移并通过后端契约测试

**文件：**

- 新增：`script/sql/update/2026-08-24-gis-monitor-device-dept-id.sql`
- 测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMonitorDeviceParkSqlPolicyTest.java`

**实现要求：**

- 使用 MySQL 8 `information_schema.columns` 判断 `gis_monitor_device.dept_id` 是否存在。
- 不存在时执行 `alter table ... add column dept_id bigint null comment '所属园区ID（部门ID）' after device_id`，存在时执行 `select 1`。
- 使用 `information_schema.statistics` 判断 `idx_gis_monitor_device_dept_id` 是否存在。
- 不存在时执行 `alter table ... add key idx_gis_monitor_device_dept_id (dept_id)`，存在时执行 `select 1`。
- 使用独立变量、`prepare/execute/deallocate`，与现有增量脚本风格一致；不更新任何历史设备值。

- [x] **步骤 1：新增最小迁移脚本**
- [x] **步骤 2：运行后端失败测试转为通过**

运行同任务 1 的 Maven 命令，预期 `GisMonitorDeviceParkSqlPolicyTest` 全部通过。

- [x] **步骤 3：补充全量 SQL 契约断言**

在同一测试中读取 `script/sql/gis.sql` 的 `gis_monitor_device` 表块，断言 `dept_id` 与园区索引仍存在，防止全量脚本回退。

- [x] **步骤 4：运行聚焦后端回归**

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) PATH="$JAVA_HOME/bin:$PATH" \
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisMonitorDeviceParkSqlPolicyTest,GisPhase3SqlPolicyTest,GisPermissionIsolationPolicyTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：目标测试通过；若出现与本次无关的既有基线失败，只记录实际失败范围，不修改无关代码。

### 任务 3：先更新前端 schema 失败测试，再增加所属园区列表列

**文件：**

- 修改测试：`../nanda-gis-web/src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts`
- 修改实现：`../nanda-gis-web/src/views/gisControl/monitor-device/data.tsx`
- 参考：`../nanda-gis-web/src/views/gisControl/enterprise/data.tsx`

**接口与行为：**

- 复用 `renderDeptName`，列字段为 `deptName`，标题为 `所属园区`。
- 查询栏和弹窗已经通过 `parkDeptTreeSelectSchema()` 提供 `deptId`，不新增重复字段。
- API model 已有 `deptId/deptName`，不修改类型文件。

- [x] **步骤 1：在 schema 测试增加失败断言**

```ts
it('shows park ownership in list columns and keeps park selectors in forms', () => {
  const source = read('data.tsx');
  const columnsBlock = source.slice(
    source.indexOf('export const columns'),
    source.indexOf('export const modalSchema'),
  );

  expect(source).toContain("parkDeptTreeSelectSchema()");
  expect(columnsBlock).toContain("field: 'deptName'");
  expect(columnsBlock).toContain("title: '所属园区'");
  expect(source).toContain('renderDeptName');
});
```

- [x] **步骤 2：运行前端失败测试**

```bash
cd ../nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts
```

预期：新增断言失败，因为当前列配置没有 `deptName` 和 `renderDeptName`。

- [x] **步骤 3：实现最小列表列变更**

在 `data.tsx` 引入 `renderDeptName`，并在设备编号/设备名称附近增加：

```ts
{
  field: 'deptName',
  formatter: ({ row }) => renderDeptName(row),
  minWidth: 150,
  title: '所属园区',
},
```

- [x] **步骤 4：运行前端聚焦测试**

```bash
cd ../nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts
pnpm exec eslint src/views/gisControl/monitor-device/data.tsx \
  src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts
```

预期：schema 测试和修改路径 ESLint 通过。

### 任务 4：完成文档、复盘与验收记录

**文件：**

- 修改：`docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- 修改：`/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
- 修改：`docs/superpowers/GIS-DESIGN-CHANGES.md`
- 修改：`docs/superpowers/gis-phase3/README.md`
- 修改：`docs/superpowers/specs/2026-08-24-gis-monitor-device-park-ownership-design.md`
- 修改：`docs/superpowers/plans/2026-08-24-gis-monitor-device-park-ownership.md`

**复盘内容：** 按“现象 → 根因 → 解决方案 → 相关文件”追加：设备列表数据权限追加 `dept_id` 时历史表缺列；根因是全量 SQL 与已部署库结构不同步且缺少增量迁移；方案是幂等补列/索引并展示 `deptName`，不使用 `create_dept` 回填；列出后端迁移、测试、前端列配置文件。

- [x] **步骤 1：更新设计变更与三期台账状态**

将 `GIS-CHANGE-0158` 和三期任务从“设计待审阅”更新为“已完成”，写入实际提交和验证命令。

- [x] **步骤 2：更新 GIS 复盘与技能进度**

追加本次四段式复盘；在 SKILL.md 当前进度增加日期、根因、迁移与测试结果，并保留既有条目。

- [x] **步骤 3：执行最终验证**

```bash
git diff --check
git -C ../nanda-gis-web diff --check
```

同时检查：

- `git status --short` 中只包含本次文档、迁移、测试和前端列表变更，以及任务开始前已存在的 `GisMonitorDeviceServiceImpl.java`。
- 不存在 `create_dept` 回填 SQL。
- 前端设备模型与后端 `deptId/deptName` 契约未被删除。

- [ ] **步骤 4：提交本次变更**

使用中文 conventional commit，例如：

```bash
git add script/sql/update/2026-08-24-gis-monitor-device-dept-id.sql \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMonitorDeviceParkSqlPolicyTest.java \
  docs/superpowers/GIS-INTEGRATION-PITFALLS.md \
  docs/superpowers/GIS-DESIGN-CHANGES.md \
  docs/superpowers/gis-phase3/README.md \
  docs/superpowers/specs/2026-08-24-gis-monitor-device-park-ownership-design.md \
  docs/superpowers/plans/2026-08-24-gis-monitor-device-park-ownership.md
git -C ../nanda-gis-web add src/views/gisControl/monitor-device/data.tsx \
  src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts
git commit -m "fix: 修复监测设备园区数据权限查询"
```

提交前确认不暂存既有 `GisMonitorDeviceServiceImpl.java` 修改，除非该文件在实施中确实产生本次必要变更。

### 任务 5：修复设备列表补全绑定关系误套数据权限

**文件：**

- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceBindMapper.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPermissionIsolationPolicyTest.java`

**实现要求：**

- `GisDeviceBindMapper` 直接继承 `BaseMapperPlus<GisDeviceBind, GisDeviceBindVo>`。
- 删除绑定 Mapper 的 `@DataPermission` 和 `dept_id` 列声明。
- 设备主表 `GisMonitorDeviceMapper` 继续使用 `GisDeptDataPermissionMapper`，园区权限边界不放宽。
- 新增策略断言，防止绑定 Mapper 再次继承部门数据权限基础接口。

- [x] **步骤 1：新增失败策略测试并确认 RED**
- [x] **步骤 2：最小修改绑定 Mapper 并确认 GREEN**
- [x] **步骤 3：运行设备、绑定、权限、SQL 聚焦回归，共 51 个测试通过**

## 验收标准

- 已部署数据库执行增量脚本后，`gis_monitor_device` 存在可空 `dept_id` 和 `idx_gis_monitor_device_dept_id`。
- 设备列表在启用部门数据权限时不再因 `dept_id` 缺失报错。
- 设备列表补全 `gis_device_bind` 当前绑定关系时不再向绑定表追加 `dept_id` 条件。
- 后端 VO 返回 `deptName`，前端设备列表显示“所属园区”。
- 历史设备不被错误回填到 `create_dept`。
- 后端 SQL 契约、前端 schema 聚焦测试和差异检查通过。

@author Liu Hao
