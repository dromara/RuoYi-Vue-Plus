# GIS Phase 1 Excel Import Export Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完成 GIS 一期第 4 步 Excel 模板、导入、导出后端能力，覆盖已落地的 9 类核心要素。

**Architecture:** 在 `ruoyi-modules/ruoyi-gis` 内复用 RuoYi-Plus 现有 Excel 工具链，Controller 负责模板下载、导出和上传入口，导入写入统一委托 `GisExcelImportService` 聚合错误并复用各业务 Service 的 `insertByBo` 校验链路。第 4 步只做同步导入导出闭环，导入导出日志、错误清单下载、确认导入流程保留到第 5 步审计闭环。

**Tech Stack:** Java 25、Spring Boot、RuoYi common-excel、Apache Fesod、MyBatis-Plus、MapStruct Plus、JUnit 5、AssertJ。

---

## 总进度

状态：✅ 已完成

- ✅ 9 类核心要素 Controller 增加 `POST /export` 导出接口。
- ✅ 9 类核心要素 Controller 增加 `GET /template` 模板下载接口。
- ✅ 9 类核心要素 Controller 增加 `POST /import` Multipart 上传导入接口。
- ✅ BO 补齐 `@ExcelProperty` 中文表头，作为模板和导入字段来源。
- ✅ VO 补齐 `@ExcelProperty` 中文表头，作为导出字段来源。
- ✅ 新增 `GisExcelImportService`，统一处理 Excel 解析错误、空数据、逐行写入失败和事务回滚。
- ✅ 新增 `GisExcelImportServiceTest`，覆盖成功导入、解析错误短路、业务错误聚合。
- ✅ 更新 GIS 开发复盘和当前进度文档。
- ✅ 运行目标单测、主代码编译、diff 检查和路由核对。

## 需求规格

### 覆盖对象

第 4 步覆盖已完成后端闭环的 9 类核心要素：

- 企业：`GisEnterprise`
- 排口：`GisOutfall`
- 应急池：`GisEmergencyPool`
- 河道：`GisRiver`
- 水利设施：`GisHydraulicFacility`
- 管网：`GisPipeline`
- 排水节点：`GisPipelineNode`
- 监测设备：`GisMonitorDevice`
- 设备绑定：`GisDeviceBind`

### 接口规格

每类要素在原有 Controller 路径下统一增加 3 个接口：

- `POST /export`：按查询 BO 导出当前业务数据，使用 VO 上的 Excel 注解生成文件。
- `GET /template`：下载空模板，使用 BO 上的 Excel 注解生成表头。
- `POST /import`：上传 Excel 文件，解析为 BO 列表后逐行调用对应业务 Service 的 `insertByBo`。

接口保留当前模块 Controller 的权限、日志、防重复提交和返回约定：

- 导出使用 `BusinessType.EXPORT`。
- 导入使用 `BusinessType.IMPORT`。
- 上传参数名为 `file`，请求类型为 `MediaType.MULTIPART_FORM_DATA_VALUE`。
- 导入成功返回 RuoYi Excel 回执字符串；导入失败抛出 `ServiceException`，由全局异常处理返回错误响应。

### 导入事务与错误处理

导入通过 `GisExcelImportService#importData` 统一处理：

- Excel 解析阶段已有错误时，直接抛出 `ServiceException`，不调用业务写入函数。
- Excel 行数据为空时，抛出 `ServiceException("导入数据不能为空")`。
- 单行写入调用对应业务 Service 的 `insertByBo`，继续复用已有唯一性、枚举、状态、关联数据等校验。
- 任意行写入返回 `false` 或抛异常时，记录数据行号、行标识和失败原因。
- 所有行处理后如存在失败，聚合错误并抛出 `ServiceException`。
- 服务方法使用 `@Transactional(rollbackFor = Exception.class)`，任何业务失败都会回滚本次导入已写入的数据。

行号按 Excel 用户视角计算：第 1 行为表头，第一条数据为第 2 行。

### 暂缓范围

以下能力不属于第 4 步，进入第 5 步导入导出日志与审计闭环：

- `gis_import_log`
- `gis_export_log`
- 导入错误清单下载
- 预校验后确认导入流程
- 导入任务异步化和进度查询

## 文件结构

### 共享导入服务

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisExcelImportService.java`：统一 Excel 导入结果处理、业务写入错误聚合和事务回滚。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/GisExcelImportServiceTest.java`：导入服务单元测试，覆盖成功、读取失败、业务失败三类路径。

### Controller 入口

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`：企业导出、模板、导入接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisOutfallController.java`：排口导出、模板、导入接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEmergencyPoolController.java`：应急池导出、模板、导入接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisRiverController.java`：河道导出、模板、导入接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisHydraulicFacilityController.java`：水利设施导出、模板、导入接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineController.java`：管网导出、模板、导入接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineNodeController.java`：排水节点导出、模板、导入接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDeviceController.java`：监测设备导出、模板、导入接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceBindController.java`：设备绑定导出、模板、导入接口。

### Excel 字段注解

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java`：企业导入模板字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisOutfallBo.java`：排口导入模板字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEmergencyPoolBo.java`：应急池导入模板字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisRiverBo.java`：河道导入模板字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisHydraulicFacilityBo.java`：水利设施导入模板字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPipelineBo.java`：管网导入模板字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPipelineNodeBo.java`：排水节点导入模板字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMonitorDeviceBo.java`：监测设备导入模板字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceBindBo.java`：设备绑定导入模板字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java`：企业导出字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisOutfallVo.java`：排口导出字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyPoolVo.java`：应急池导出字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisRiverVo.java`：河道导出字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisHydraulicFacilityVo.java`：水利设施导出字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineVo.java`：管网导出字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineNodeVo.java`：排水节点导出字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorDeviceVo.java`：监测设备导出字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceBindVo.java`：设备绑定导出字段。

### 复盘文档

- `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`：记录第 4 步实现中 Excel 注解批量替换、导入范围拆分等问题。
- `.codex/skills/gis/SKILL.md`：更新第 4 步当前进度和已知问题。

## 任务清单

### Task 1：补齐 9 类要素导出接口

**状态：** ✅ 已完成

**文件：**

- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisOutfallController.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEmergencyPoolController.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisRiverController.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisHydraulicFacilityController.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineController.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineNodeController.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDeviceController.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceBindController.java`

**步骤：**

- ✅ Step 1：为每个 Controller 新增 `@PostMapping("/export")` 方法。
- ✅ Step 2：导出方法接收对应 BO 查询参数，调用对应业务 Service 的 `queryList(bo)`。
- ✅ Step 3：导出方法使用 `ExcelUtil.exportExcel(records, "业务名称", Vo.class, response)` 输出文件。
- ✅ Step 4：为导出方法补齐 `@SaCheckPermission("gis:xxx:export")` 和 `@Log(title = "...", businessType = BusinessType.EXPORT)`。

验收命令：

```bash
rg -n 'PostMapping\("/export"\)' ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller
```

预期：返回 9 条 `POST /export` 路由。

### Task 2：补齐 9 类要素模板下载接口

**状态：** ✅ 已完成

**文件：**

- 修改：9 个 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/Gis*Controller.java`
- 修改：9 个 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/Gis*Bo.java`

**步骤：**

- ✅ Step 1：为每个 Controller 新增 `@GetMapping("/template")` 方法。
- ✅ Step 2：模板方法调用 `ExcelUtil.exportExcel(List.of(), "业务名称导入模板", Bo.class, response)`。
- ✅ Step 3：为对应 BO 可导入字段补齐 `@ExcelProperty(value = "中文表头")`。
- ✅ Step 4：保留 BO 原有校验注解、`@AutoMapper` 和 JavaDoc，不改变业务校验语义。

验收命令：

```bash
rg -n 'GetMapping\("/template"\)' ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller
```

预期：返回 9 条 `GET /template` 路由。

### Task 3：补齐 9 类要素导入接口

**状态：** ✅ 已完成

**文件：**

- 修改：9 个 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/Gis*Controller.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisExcelImportService.java`

**步骤：**

- ✅ Step 1：新增 `GisExcelImportService#importData(ExcelResult<T>, Function<T, Boolean>, Function<T, String>)`。
- ✅ Step 2：服务方法先检查 `ExcelResult#getErrorList()`，存在解析错误时抛出 `ServiceException` 并短路业务写入。
- ✅ Step 3：服务方法逐行调用 `insertByBo`，写入失败时聚合第几行、行标识和失败原因。
- ✅ Step 4：服务方法加 `@Transactional(rollbackFor = Exception.class)`，任意行失败时回滚整批导入。
- ✅ Step 5：为每个 Controller 新增 `@PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)` 方法。
- ✅ Step 6：导入方法使用 `ExcelUtil.importExcel(file.getInputStream(), Bo.class, true)` 解析文件。
- ✅ Step 7：导入方法将 `excelResult`、对应 `service::insertByBo` 和业务编号/名称行标识函数传给 `GisExcelImportService#importData`。
- ✅ Step 8：为导入方法补齐 `@SaCheckPermission("gis:xxx:import")`、`@Log(... IMPORT)` 和 `@RepeatSubmit`。

验收命令：

```bash
rg -n 'PostMapping\(value = "/import"' ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller
```

预期：返回 9 条 `POST /import` 路由。

### Task 4：补齐 VO 导出字段注解

**状态：** ✅ 已完成

**文件：**

- 修改：9 个 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/Gis*Vo.java`

**步骤：**

- ✅ Step 1：为每个 VO 可导出字段补齐 `@ExcelProperty(value = "中文表头")`。
- ✅ Step 2：保留 VO 原有 `@ExcelIgnoreUnannotated`、`@AutoMapper`、翻译注解和 JavaDoc。
- ✅ Step 3：不修改 `GisSpatialFeatureBo`、`GisSpatialFeatureVo`，统一空间要素不纳入第 4 步 Excel 批量导入导出范围。

验收命令：

```bash
git diff --name-only | rg 'GisSpatialFeature'
```

预期：无输出。

### Task 5：补齐导入服务测试

**状态：** ✅ 已完成

**文件：**

- 新增：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/GisExcelImportServiceTest.java`

**步骤：**

- ✅ Step 1：新增成功导入测试，构造 2 行数据，断言返回“共 2 条”且写入函数调用 2 次。
- ✅ Step 2：新增解析错误测试，构造带错误列表的 `DefaultExcelResult`，断言抛出 `ServiceException` 且写入函数不被调用。
- ✅ Step 3：新增业务错误聚合测试，第二行数据抛 `ServiceException("企业编号已存在")`，断言错误消息包含 Excel 第 3 行和行标识。
- ✅ Step 4：测试类添加 `@Tag("dev")`，避免影响默认测试分组策略。

验收命令：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:/Users/ahao/maven/apache-maven-3.6.3/bin:/usr/bin:/bin:/usr/sbin:/sbin /Users/ahao/maven/apache-maven-3.6.3/bin/mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisExcelImportServiceTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：`Tests run: 3, Failures: 0, Errors: 0, Skipped: 0`。

### Task 6：复盘与交付验证

**状态：** ✅ 已完成

**文件：**

- 修改：`.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- 修改：`.codex/skills/gis/SKILL.md`
- 新增：`docs/superpowers/plans/2026-06-16-gis-phase1-excel-import-export.md`

**步骤：**

- ✅ Step 1：在 `GIS-INTEGRATION-PITFALLS.md` 记录第 4 步批量替换 `@ExcelProperty` 的问题、根因、解决方案和相关文件。
- ✅ Step 2：在 `SKILL.md` 更新第 4 步当前进度和暂缓到第 5 步的已知范围。
- ✅ Step 3：运行主代码编译验证。
- ✅ Step 4：运行 `git diff --check`。
- ✅ Step 5：核对 `git status --short`，确认改动集中在 GIS 第 4 步导入导出和文档范围内。

验收命令：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:/Users/ahao/maven/apache-maven-3.6.3/bin:/usr/bin:/bin:/usr/sbin:/sbin /Users/ahao/maven/apache-maven-3.6.3/bin/mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
git diff --check
git status --short
```

预期：Maven 输出 `BUILD SUCCESS`；`git diff --check` 无输出；`git status --short` 仅包含第 4 步业务和文档文件。

## 自检结论

- ✅ 覆盖第 4 步 9 类核心要素的模板、导入、导出入口。
- ✅ 导入写入复用现有业务 Service 校验链路，没有在 Controller 中重复业务规则。
- ✅ 解析错误和业务错误均有明确失败信息，业务失败时事务回滚。
- ✅ 第 5 步日志、审计、错误清单下载和确认导入流程已明确排除，避免扩大本步范围。
- ✅ 验证命令、预期输出和范围核对均已记录。
