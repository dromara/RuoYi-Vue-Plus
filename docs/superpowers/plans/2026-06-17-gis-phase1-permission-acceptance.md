# GIS 一期第 6 步权限隔离与验收修正计划

**Goal:** 完成 GIS 一期第 6 步权限隔离与验收修正，覆盖已落地的 9 类核心业务要素、导入导出和日志查询。

**Architecture:** 不新增独立的企业账号绑定模型，沿用 RuoYi-Plus 现有角色数据范围体系。GIS 业务表已具备 `dept_id` 字段，本步统一把 `dept_id` 作为园区/企业归属边界接入 `@DataPermission`，由超级管理员、园区管理员、企业用户的角色数据范围决定可见和可写范围。企业用户“本企业相关数据”在一期按企业所属部门/账号部门隔离，后续如需要一人多企业或跨企业授权，再单独设计企业授权表。

## 执行清单

- ✅ Step 1：补齐本计划文档，明确第 6 步不扩展新账号模型，只接入现有部门数据权限。
- ✅ Step 2：新增/修正权限隔离测试，覆盖 Mapper 数据权限注解、写入部门权限校验、导入写入复用校验链路。
- ✅ Step 3：为 GIS 核心业务 Mapper 的列表、分页、详情、批量查询、更新、删除入口补齐 `@DataPermission`。
- ✅ Step 4：在服务写入、状态修改、逻辑删除前校验 `dept_id` 数据范围，保证无权限数据不可导入写入和编辑。
- ✅ Step 5：核对 9 类核心要素导出均复用受数据权限限制的 `queryList`，导入均复用服务 `insertByBo`。
- ✅ Step 6：运行目标测试、主代码编译、`git diff --check`，并更新 GIS 复盘文档和当前进度。

## 实施记录

- 2026-06-21：新增 `GisDeptDataPermissionMapper`，统一为 9 类核心业务 Mapper 的 `selectVoPage`、`selectVoList`、`selectById`、`selectByIds`、`deleteByIds` 接入 `@DataPermission(@DataColumn(key = "deptName", value = "dept_id"))`。
- 2026-06-21：9 类核心业务 Mapper 各自覆写 `updateById` 并补齐同一部门数据权限，状态修改链路统一改为构造主键实体后调用 `updateById`，避免 `lambda().update()` 或 `update(null, wrapper)` 绕过权限注解。
- 2026-06-21：`GisPermissionIsolationPolicyTest` 覆盖 Mapper 权限注解，以及 9 类核心 Controller 导出复用 `queryList(bo)`、导入复用对应 Service `insertByBo`。
- 2026-06-21：修正 `GisAuditLogServiceTest`、`GisExcelImportServiceTest` 抽象类实例化测试阻塞，目标测试可正常进入并执行。

## 验证记录

- ✅ `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPermissionIsolationPolicyTest,GisEnterpriseServiceImplTest,GisDeviceBindServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`
  - 结果：`Tests run: 17, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`
- ✅ `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests=true compile`
  - 结果：`BUILD SUCCESS`
- ✅ `git diff --check`
  - 结果：无输出
- ✅ `rg -n "lambda\\(\\).*update|Wrappers\\.lambdaUpdate|update\\(null" ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl`
  - 结果：无匹配输出

## 验收口径

- ✅ 超级管理员仍可通过框架数据范围访问全部数据。
- ✅ 园区管理员按 `dept_id` 数据范围访问所属园区及下级数据。
- ✅ 企业用户按账号所属企业/部门访问本企业相关数据。
- ✅ 无权限数据不可查询、不可导出、不可导入写入、不可状态变更、不可删除。
- ✅ 导入导出和日志能力不绕过数据权限。

## 非目标

- ❌ 不实现用户与企业多对多授权表。
- ❌ 不实现企业资料归档下载权限、地图图层权限、移动巡查权限和实时控制权限。
- ❌ 不改造 RuoYi-Plus 数据权限框架的通用 SQL 模板。
