# GIS Phase 1 Audit Logs Implementation Plan

> **For agentic workers:** Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完成 GIS 一期第 5 步业务变更日志、导入日志和导出日志后端能力，覆盖已落地的 9 类核心要素。

**Architecture:** 在 `ruoyi-modules/ruoyi-gis` 内新增三张日志表与标准查询分层；通过 `GisAuditLogService` 统一写入日志。导入日志接入 `GisExcelImportService`，导出日志接入 9 类要素导出 Controller，业务变更日志接入 9 类要素新增、修改、状态变更和删除 Controller。日志写入使用独立事务，避免导入失败回滚时丢失失败日志。

**Tech Stack:** Java 25、Spring Boot、RuoYi common-mybatis、MyBatis-Plus、MapStruct Plus、JUnit 5、Mockito、AssertJ。

---

## 总进度

状态：✅ 已完成

- ✅ 新增 `gis_import_log`、`gis_export_log`、`gis_change_log` 三张日志表 SQL。
- ✅ 新增导入结果、导出结果、业务变更操作类型 3 个枚举。
- ✅ 新增三类日志 Entity、BO、VO、Mapper、Service、Controller。
- ✅ 新增 `GisAuditLogService`，统一记录导入、导出和业务变更日志。
- ✅ `GisExcelImportService` 接入导入成功、解析失败、业务失败日志。
- ✅ 9 类核心要素导出接口接入导出日志。
- ✅ 9 类核心要素新增、修改、状态变更、删除/解除绑定接入业务变更日志。
- ✅ 新增 `GisAuditLogServiceTest`，更新 `GisExcelImportServiceTest`。
- ✅ 运行目标单测、主代码编译、diff 检查和路由核对。

## 范围说明

### 覆盖对象

- 企业：`enterprise`
- 排口：`outfall`
- 应急池：`emergencyPool`
- 河道：`river`
- 水利设施：`hydraulicFacility`
- 管网：`pipeline`
- 排水节点：`pipelineNode`
- 监测设备：`monitor-device`
- 设备绑定：`device-bind`

### 日志接口

- `GET /gis/import-log/list`：导入日志分页列表。
- `GET /gis/export-log/list`：导出日志分页列表。
- `GET /gis/change-log/list`：业务变更日志分页列表。
- `GET /gis/change-log/{changeLogId}`：业务变更日志详情。

### 暂缓范围

以下能力不属于第 5 步当前闭环：

- 导入错误清单 Excel 文件生成与下载。
- 预校验后确认导入流程。
- 导入任务异步化和进度查询。
- 导出文件持久化到 OSS 并回填 `file_url`。
- 前端日志页面。

## 任务清单

### Task 1：日志表与枚举

**状态：** ✅ 已完成

**文件：**

- 修改：`script/sql/gis.sql`
- 新增：`GisImportResultStatusEnum`
- 新增：`GisExportResultStatusEnum`
- 新增：`GisChangeOperationTypeEnum`

**步骤：**

- ✅ Step 1：新增 `gis_import_log`。
- ✅ Step 2：新增 `gis_export_log`。
- ✅ Step 3：新增 `gis_change_log`。
- ✅ Step 4：三张表和字段均补中文注释。

### Task 2：日志查询分层

**状态：** ✅ 已完成

**文件：**

- 新增：三类日志 Entity、BO、VO、Mapper、Service、ServiceImpl。
- 新增：`GisImportLogController`
- 新增：`GisExportLogController`
- 新增：`GisChangeLogController`

**步骤：**

- ✅ Step 1：列表查询支持类型、操作人、结果状态和时间范围筛选。
- ✅ Step 2：变更日志支持详情查询。
- ✅ Step 3：Controller 补齐权限注解和分页返回约定。

### Task 3：导入导出日志接入

**状态：** ✅ 已完成

**文件：**

- 修改：`GisExcelImportService`
- 修改：9 个 `Gis*Controller`
- 新增：`GisAuditLogService`

**步骤：**

- ✅ Step 1：导入成功记录总条数、成功条数、失败条数、文件名和结果状态。
- ✅ Step 2：导入解析失败、业务失败记录失败日志。
- ✅ Step 3：9 类要素导出后记录导出类型、查询条件、导出条数和结果状态。

### Task 4：业务变更日志接入

**状态：** ✅ 已完成

**文件：**

- 修改：9 个 `Gis*Controller`

**步骤：**

- ✅ Step 1：新增操作记录 after 快照。
- ✅ Step 2：修改操作记录 before/after 快照。
- ✅ Step 3：状态变更按启用/禁用记录 before/after 快照。
- ✅ Step 4：删除或解除绑定记录 before 快照。

### Task 5：测试与验证

**状态：** ✅ 已完成

**文件：**

- 新增：`GisAuditLogServiceTest`
- 修改：`GisExcelImportServiceTest`

**步骤：**

- ✅ Step 1：先写失败测试固定导入日志和审计服务契约。
- ✅ Step 2：实现日志服务后目标测试通过。
- ✅ Step 3：主代码编译通过。
- ✅ Step 4：路由、SQL 和 diff 检查通过。

## 验收命令

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisExcelImportServiceTest,GisAuditLogServiceTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：`Tests run: 5, Failures: 0, Errors: 0, Skipped: 0`。

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

预期：`BUILD SUCCESS`。
