# 接入配置关联响应精简 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将监测设备和设备上报记录关联响应中的完整 `accessConfig` 对象收窄为 `accessConfigId` 与 `accessConfigName`。

**Architecture:** 配置管理接口继续使用完整 `GisDeviceAccessConfigVo`。监测设备和 raw 查询服务仍批量查询接入配置，但只提取 `configId -> configName` 写入两个响应 VO；前端模型和展示同步读取名称字段，协议适配与写入内部链路不变。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Vue 3、TypeScript、Vitest、Vben Admin V5。

## Global Constraints

- 保留 `accessConfigId`，新增 `accessConfigName`。
- `GisMonitorDeviceVo`、`GisDeviceRawDataVo` 不再声明或返回 `accessConfig` 嵌套对象。
- 接入配置管理自身的列表、详情和编辑接口继续返回完整 `GisDeviceAccessConfigVo`。
- 不修改数据库结构、协议适配器、缓存服务和写入链路中的完整配置 VO 使用。
- 所有新增或修改的 Java 公共字段/方法保持中文 JavaDoc 与 `@author Liu Hao` 约定。

---

### Task 1: 后端响应契约回归测试

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceRawDataServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImplTest.java`

- [x] **Step 1: 将 raw 详情测试改为名称字段断言**

在现有 `rawDataDetailFillsAccessConfigObjectWhenAccessConfigIdExists` 测试位置，将断言改为：配置 Mapper 返回 `configName` 后，结果的 `accessConfigName` 为该名称，`getAccessConfig()` 不再存在于响应模型。

- [x] **Step 2: 增加监测设备详情/列表名称字段断言**

在现有设备关联回填测试中设置 `GisDeviceAccessConfigVo.configName`，断言结果的 `accessConfigName` 正确，且关联配置对象不再作为响应字段返回。

- [x] **Step 3: 运行后端聚焦测试确认失败**

运行：

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) PATH="$JAVA_HOME/bin:$PATH" \
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisDeviceRawDataServiceImplTest,GisMonitorDeviceServiceImplTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：因生产 VO 仍没有 `accessConfigName` 或仍保留完整对象，测试失败。

---

### Task 2: 后端收窄关联响应

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorDeviceVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceRawDataVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceRawDataServiceImpl.java`

- [x] **Step 1: 替换两个 VO 的嵌套字段**

删除 `GisDeviceAccessConfigVo accessConfig` 字段及其 `@ExcelIgnore`，增加带中文 JavaDoc 的 `String accessConfigName` 字段；保留 `accessConfigId`。

- [x] **Step 2: 修改监测设备关联回填**

保留现有批量 `selectVoByIds(accessConfigIds)` 查询和空 ID 过滤，构造 `Map<Long, String>`，通过 `item.setAccessConfigName(accessConfigNameMap.get(item.getAccessConfigId()))` 写入名称，不再设置嵌套对象。

- [x] **Step 3: 修改 raw 关联回填**

按监测设备服务相同规则，将完整配置 VO 只用于提取名称，结果仅写入 `accessConfigName`。

- [x] **Step 4: 运行聚焦测试确认通过**

重复 Task 1 的 Maven 命令，预期两个测试类全部通过；再运行：

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) PATH="$JAVA_HOME/bin:$PATH" \
  mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

---

### Task 3: 前端模型与页面契约

**Files:**
- Modify: `../nanda-gis-web/src/api/gis/monitor-device/model.d.ts`
- Modify: `../nanda-gis-web/src/api/gis/device-raw-data/model.d.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-device/monitor-device-detail-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/device-raw-data/index.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-data/index.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/device-raw-data/__tests__/device-raw-data-schema.test.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-data/__tests__/monitor-data-schema.test.ts`

- [x] **Step 1: 先更新前端 schema 测试为名称字段契约**

三个测试文件分别断言模型/页面包含 `accessConfigName`，读取 `record.accessConfigName` 或详情字段 `accessConfigName`，并断言不再导入 `GisDeviceAccessConfigVO`、不再读取 `accessConfig?.configName`。

- [x] **Step 2: 修改前端模型**

从监测设备和 raw data 模型删除 `GisDeviceAccessConfigVO` 导入及 `accessConfig` 字段，增加可选 `accessConfigName?: string`。

- [x] **Step 3: 修改页面展示**

监测设备详情字段改为 `field: 'accessConfigName'`，设备上报记录与监测数据的格式化函数改为优先读取 `record.accessConfigName`，仍以 `accessConfigId` 作为空名称回退。

- [x] **Step 4: 运行前端聚焦测试**

在前端仓库运行：

```bash
pnpm exec vitest run --dom \
  src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts \
  src/views/gisControl/device-raw-data/__tests__/device-raw-data-schema.test.ts \
  src/views/gisControl/monitor-data/__tests__/monitor-data-schema.test.ts
```

然后运行目标路径 ESLint 和类型检查，确认修改路径无新增诊断。

---

### Task 4: 文档台账与最终验收

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`

- [x] **Step 1: 追加开发复盘**

按“现象 → 根因 → 解决方案 → 相关文件”格式记录完整接入配置对象导致响应冗余及内部字段暴露的问题，并在 `.codex/skills/gis/SKILL.md` 当前进度追加本次收口结果。

- [x] **Step 2: 更新设计变更和阶段状态**

将 `GIS-CHANGE-0156` 和三期台账条目标记为已处理，补充后端/前端测试、编译和差异检查结果。

- [x] **Step 3: 执行最终验证**

运行后端聚焦测试、`ruoyi-gis` 主代码编译、前端三项 Vitest、目标路径 ESLint/typecheck，并执行：

```bash
git diff --check
(cd ../nanda-gis-web && git diff --check)
```

- [x] **Step 4: 检查残留引用**

确认监测设备、设备上报记录和监测数据展示路径不再出现 `accessConfig?.configName` 或 `accessConfig?: GisDeviceAccessConfigVO`；接入配置管理模块自身的完整 VO 引用保持不变。
