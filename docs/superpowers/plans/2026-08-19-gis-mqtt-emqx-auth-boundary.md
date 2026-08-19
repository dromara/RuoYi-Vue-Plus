# GIS MQTT 与 EMQX 认证边界调整实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 删除 GIS 自实现的 EMQX HTTP 认证与 ACL，保留独立状态回调，并统一平台 MQTT 连接配置来源。

**Architecture:** EMQX 独立负责可选认证、授权和 TLS，GIS 只处理连接成功后的 Topic 路由与设备业务。mica MQTT Starter 继续从 `mqtt.client.*` 创建平台连接，`gis.mqtt.*` 只承载 GIS 业务参数。

**Tech Stack:** Java 25、Spring Boot、mica MQTT、JUnit 5、AssertJ、Maven、YAML、EMQX 5.x。

## Global Constraints

- 不修改前端。
- 不修改数据库表结构，不删除通用 `auth_type/auth_config` 字段。
- 删除 `/gis/mqtt/auth`、`/gis/mqtt/acl` 和 `passwordHash` MQTT 认证约定。
- 保留 `POST /gis/mqtt/status-event`，并与认证包和认证命名解耦。
- 平台 MQTT 连接只使用 `mqtt.client.*`，凭据允许为空。
- `gis.mqtt.*` 只保留 GIS 业务参数。
- 保留 Topic 路由、设备存在/启用和接入配置等业务校验。
- 使用 JDK 25 执行测试与编译。

---

### Task 1: 建立认证边界失败契约

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/GisMqttAuthBoundaryPolicyTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/config/GisMqttPropertiesTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttCommentPolicyTest.java`

**Interfaces:**
- Consumes: 当前 `mqtt/auth` 实现、`GisMqttProperties` 和 YAML 配置。
- Produces: 旧认证实现必须删除、状态入口必须独立、GIS 属性不得重复声明连接配置的策略契约。

- [x] **Step 1: 新增认证边界策略测试**

创建源码策略测试，断言 `GisMqttAclService.java`、`GisMqttAuthController.java` 和 `GisMqttAclServiceTest.java` 不存在；断言 `GisMqttStatusController.java` 包含 `/gis/mqtt`、`/status-event`、`@SaIgnore` 和 `statusConsumer.onEvent(event)`，且不包含 `/auth`、`/acl`。

- [x] **Step 2: 增加配置职责测试**

在 `GisMqttPropertiesTest` 中通过 Java Bean 属性描述器断言不存在 `brokerUrl`、`clientIdPrefix`、`username` 和 `password` 属性，并检查应用 YAML 的平台连接配置仍位于 `mqtt.client`。

- [x] **Step 3: 移除注释策略中的旧认证类型清单**

从 `GisMqttCommentPolicyTest.PARAMETER_REQUIREMENTS` 删除 `GisMqttAclService` 四个 record 的参数检查，使注释契约与目标文件范围一致。

- [x] **Step 4: 运行测试并确认失败**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisMqttAuthBoundaryPolicyTest,GisMqttPropertiesTest,GisMqttCommentPolicyTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL，明确命中旧认证文件存在、状态 Controller 缺失或重复连接属性仍存在。

### Task 2: 删除 GIS 认证并拆分状态入口

**Files:**
- Delete: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/auth/GisMqttAclService.java`
- Delete: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/auth/GisMqttAuthController.java`
- Delete: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/auth/GisMqttAclServiceTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/status/GisMqttStatusController.java`

**Interfaces:**
- Consumes: `GisMqttDeviceStatusConsumer.StatusEvent` 和 `onEvent(StatusEvent)`。
- Produces: `POST /gis/mqtt/status-event` 匿名回调入口，不再产生 GIS 认证或 ACL 响应。

- [x] **Step 1: 删除旧认证实现和测试**

删除认证服务、认证 Controller 和对应单元测试，确保生产代码不再依赖 SHA-256 密码摘要、固定 MQTT 客户端 ID 或设备级 ACL 判断。

- [x] **Step 2: 新增独立状态 Controller**

创建带 `@author Liu Hao` 和完整参数 JavaDoc 的 `GisMqttStatusController`，类上使用 `@Validated`、`@RestController`、`@RequiredArgsConstructor`、`@RequestMapping("/gis/mqtt")`，方法使用 `@SaIgnore`、`@PostMapping("/status-event")` 并调用 `statusConsumer.onEvent(event)`。

- [x] **Step 3: 运行聚焦测试确认通过**

Run: 使用 Task 1 Step 4 的同一命令。

Expected: PASS，认证边界、配置职责和 JavaDoc 策略测试全部通过。

### Task 3: 清理重复连接配置并更新部署文档

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/config/GisMqttProperties.java`
- Modify: `ruoyi-admin/src/main/resources/application.yml`
- Modify: `ruoyi-admin/src/main/resources/application-dev.yml`
- Modify: `docs/superpowers/gis-phase3/mqtt-emqx-deployment.md`
- Modify: `docs/superpowers/specs/2026-08-18-gis-mqtt-device-access-and-control-design.md`

**Interfaces:**
- Consumes: mica Starter 的 `mqtt.client.ip/port/client-id/username/password`。
- Produces: 单一平台连接配置来源，以及匿名和认证两种 EMQX 部署口径。

- [x] **Step 1: 删除 GIS 重复连接属性**

从 `GisMqttProperties` 和两份 YAML 中删除 `broker-url`、`client-id-prefix`、GIS 自定义 `tls`；不向 `gis.mqtt` 增加用户名或密码。TLS 和连接凭据均由 mica 的 `mqtt.client.*` 与 EMQX 部署负责。

- [x] **Step 2: 修订部署约定和原设计**

删除 GIS HTTP 认证、ACL、`passwordHash`、固定 `mqtt-{deviceCode}` 和密码轮换说明；明确平台凭据来自 `mqtt.client.*`，设备凭据由 EMQX 管理，状态事件回调可选且不属于认证链路；补充无认证/授权时客户端可访问任意 Topic 的风险。

- [x] **Step 3: 运行 MQTT 聚焦回归**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest='GisMqtt*Test,GenericJsonMqttProtocolAdapterTest' \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS，MQTT 配置、Topic、协议、上报、控制、状态、指标和策略测试无失败。

### Task 4: 完整验证与规范复盘

**Files:**
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`

**Interfaces:**
- Consumes: 已通过聚焦测试的认证边界调整。
- Produces: 完整测试、JDK 25 编译、静态检查和可追踪文档记录。

- [x] **Step 1: 运行 `ruoyi-gis` 完整测试**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false test
```

- [x] **Step 2: 运行 JDK 25 reactor 编译**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

- [x] **Step 3: 更新复盘、Skill 和阶段台账**

按“现象 → 根因 → 解决方案 → 相关文件”记录连接认证职责混淆问题；在 Skill 当前进度、`GIS-CHANGE-0126` 和三期 README 中回填实现与验证结果。

- [x] **Step 4: 执行最终静态检查**

```bash
git diff --check
rg -n '/gis/mqtt/(auth|acl)|passwordHash|mqtt-\{deviceCode\}|broker-url|client-id-prefix' \
  ruoyi-modules/ruoyi-gis/src/main ruoyi-admin/src/main/resources
rg -n '不提供 `/gis/mqtt/auth`|不提供 `/gis/mqtt/acl`|不读取 `passwordHash`' \
  docs/superpowers/gis-phase3/mqtt-emqx-deployment.md \
  docs/superpowers/specs/2026-08-18-gis-mqtt-device-access-and-control-design.md
git status --short
```

Expected: `git diff --check` 无输出；生产范围的旧 GIS 认证约定和重复连接配置扫描无匹配；部署与设计文档明确声明 GIS 不再提供认证/ACL 或读取 `passwordHash`；差异仅包含本次后端、配置、测试和文档范围。
