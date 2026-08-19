# GIS MQTT 设备接入注释补全实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 补齐 2026-08-18 MQTT 设备接入与控制增量 SQL 的中文列注释，以及相关 Java 类型作者和带参公共 API 的参数 JavaDoc。

**Architecture:** 在既有 `GisMqttSqlPolicyTest` 中增加 SQL 列注释契约，并新增固定范围的 Java 注释策略测试。测试只扫描 MQTT 六类领域模型、Mapper、`org.dromara.gis.mqtt` 包及对应测试辅助代码，修复仅追加注释，不改变 SQL 结构和 Java 行为。

**Tech Stack:** Java 25、JUnit 5、AssertJ、Maven、MySQL DDL、JavaDoc。

## Global Constraints

- 只处理 2026-08-18 MQTT 设备接入与控制相关 SQL 和 Java 文件。
- 所有数据库字段必须带中文 `comment`。
- 所有范围内 Java 类型必须带 `@author Liu Hao`。
- 带参公共 API 的 JavaDoc 必须使用与形参同名的 `@param`。
- 不修改业务逻辑、方法签名、数据库字段、索引、约束、前端代码或无关格式。
- 使用 JDK 25 执行 Maven 测试和编译。

---

### Task 1: 建立 SQL 与 Java 注释失败契约

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttSqlPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttCommentPolicyTest.java`

**Interfaces:**
- Consumes: `script/sql/update/2026-08-18-gis-mqtt-device-access.sql` 和固定 MQTT Java 文件清单。
- Produces: SQL 字段中文注释、类型作者、公共方法参数 JavaDoc 三类聚焦契约。

- [x] **Step 1: 扩展 SQL 策略测试**

在 `GisMqttSqlPolicyTest` 增加 `migrationDefinesChineseCommentsForEveryColumn()`，逐表读取字段定义，排除主键、索引和约束行，断言每个字段行包含 `comment '中文说明'`。

- [x] **Step 2: 新增 Java 注释策略测试**

创建 `GisMqttCommentPolicyTest`，使用固定路径清单检查类型源文件包含 `@author Liu Hao`；使用固定的“文件、方法签名、参数名”清单检查对应方法前的 JavaDoc 含全部 `@param`。

- [x] **Step 3: 运行聚焦测试并确认失败**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis \
  -Dmaven.test.skip=false \
  -Dtest=GisMqttSqlPolicyTest,GisMqttCommentPolicyTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL，失败信息明确列出缺少列注释、作者或参数说明的 MQTT 文件和成员。

### Task 2: 补齐 MQTT SQL 与 JavaDoc

**Files:**
- Modify: `script/sql/update/2026-08-18-gis-mqtt-device-access.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMqtt*.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisControlCommandOutbox.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisControlCommandReply.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMqtt*.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisControlCommandOutboxBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisControlCommandReplyBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMqtt*.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisControlCommandOutboxVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisControlCommandReplyVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMqtt*.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisControlCommandOutboxMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisControlCommandReplyMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/**/*.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/**/*.java`

**Interfaces:**
- Consumes: Task 1 输出的精确失败清单。
- Produces: 满足 GIS SQL 和 JavaDoc 规范的 MQTT 源码，不改变任何运行接口。

- [x] **Step 1: 补齐 SQL 中文列注释**

为 6 张表全部业务字段和公共审计字段追加中文 `comment`。保留字段顺序、类型、默认值、主键、唯一键和普通索引不变。

- [x] **Step 2: 补齐类型作者**

对策略测试列出的缺失类型追加类型级 JavaDoc 和 `@author Liu Hao`。已有正确作者的文件不重复修改。

- [x] **Step 3: 补齐方法参数 JavaDoc**

对接口方法、Controller 方法、Service 公共方法、Mapper 默认方法、构造器和业务公共方法补齐所有形参的 `@param`；有返回值时保留或补充 `@return`，有明确异常契约时补充 `@throws`。

- [x] **Step 4: 重新运行聚焦策略测试**

Run: 使用 Task 1 Step 3 的同一 Maven 命令。

Expected: PASS，两个策略测试类全部通过。

### Task 3: 编译验收与 GIS 规范复盘

**Files:**
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/gis-phase3/README.md`

**Interfaces:**
- Consumes: 已通过策略测试的 SQL 和 JavaDoc 修复。
- Produces: JDK 25 编译证据、差异检查结果和可追踪的阶段记录。

- [x] **Step 1: 使用 JDK 25 编译 GIS 主代码**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: reactor 编译成功，退出码为 0。

- [x] **Step 2: 更新 GIS 复盘和三期台账**

按“现象 → 根因 → 解决方案 → 相关文件”追加 MQTT 注释遗漏复盘；在 skill 当前进度和三期台账记录策略测试与编译结果。不新增设计变更编号，因为本次不改变系统设计或验收口径。

- [x] **Step 3: 运行最终检查**

```bash
git diff --check
git status --short
git diff --stat
```

Expected: `git diff --check` 无输出；差异只包含计划、测试、注释和规定的复盘文档。

- [x] **Step 4: 审核最终差异**

确认 SQL 字段类型与约束未变化，Java 方法体与签名未变化，未触及 MQTT 范围外业务代码。
