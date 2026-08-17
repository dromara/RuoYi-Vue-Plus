# HJ212 未配置污染物编码按成功处理实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让合法 HJ212 上报在平台缺少污染物映射时仍记录为成功，同时保留配置提示并跳过未映射指标写入。

**Architecture:** 在 `GisHj212UploadServiceImpl.writeMetrics(...)` 内将“平台配置提示”和“已配置指标写入失败”拆成两个集合。最终 raw 状态只由实际写入失败和成功数量决定；提示统一写入 `error_message`，不改变协议应答或数据库结构。通过现有 Mockito 单元测试验证服务可观察行为。

**Tech Stack:** JDK 25、Maven、JUnit 5、Mockito、AssertJ、MyBatis-Plus GIS 服务实现。

## Global Constraints

- 项目使用 JDK25 版本，Maven 测试也需要使用这个版本。
- GIS 相关需求和开发需要在模块 `ruoyi-gis` 中进行。
- 所有类注释需要添加 `@author` 注解-Liu Hao，属性和方法使用 JavaDoc 注释；本次不新增 Java 类。
- 提交信息使用 Conventional Commits，描述使用中文。
- 不修改数据库表、枚举、协议应答结构或 HTTP 上报逻辑。

---

### Task 1: 调整 HJ212 指标映射结果分类

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/hj212/service/impl/GisHj212UploadServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/hj212/service/impl/GisHj212UploadServiceImpl.java:147-190`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`（实施完成后回填验收结果）
- Modify: `docs/superpowers/gis-phase3/README.md`（实施完成后回填任务状态）

**Interfaces:**
- Consumes: `GisHj212Message.metrics()`、设备指标缓存、`IGisMonitorDataWriteService.write(...)`。
- Produces: 保持 `handle(...)` 返回的 `CN=9014/QnRtn` 协议结果不变；raw 的 `parse_status/error_message` 按新状态矩阵更新。

- [x] **Step 1: 写全部未配置映射的失败测试**

将现有 `marksRawFailedWhenNoPollutantMappingExists` 改名为 `keepsRawSuccessfulWithNoticeWhenNoPollutantMappingExists`，保留无匹配 `source_field` 和零次监测写入断言，将 raw 断言改为：

```java
verify(rawDataMapper).updateById(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
    "SUCCESS".equals(raw.getParseStatus())
        && raw.getErrorMessage().contains("未配置污染物编码")
        && raw.getErrorMessage().contains("w01018")));
```

同时断言 `result.response()` 包含 `QnRtn=1`。该测试在当前实现下应因 raw 为 `FAILED` 而失败。

- [x] **Step 2: 写部分未配置映射的失败测试**

新增 `keepsRawSuccessfulWithNoticeWhenSomePollutantsAreUnconfigured`：缓存只配置 `w01018`，报文同时上报 `w01018-Rtd=7.23` 和 `w21003-Rtd=1.25`；断言只调用一次 `monitorDataWriteService.write(...)`，raw 更新为 `SUCCESS`，提示包含 `w21003` 且不包含写入失败字样，响应包含 `QnRtn=1`。

- [x] **Step 3: 写未解析指标的保留行为测试**

新增 `keepsRawFailedWhenNoRealtimeMetricCanBeParsed`：使用 `CN=2011` 且 CP 只有 `DataTime`，断言不调用监测写入服务，raw 为 `FAILED`，错误提示包含 `未解析到可写入污染物指标`。该测试固定“不存在 Rtd/Avg”和“存在 Rtd 但无平台映射”的边界。

- [x] **Step 4: 运行测试确认红灯**

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
-Dtest=GisHj212UploadServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：新增的“全部未配置”和“部分未配置”测试失败，原因是当前代码把未配置编码放入 `failures`；测试编译成功且不是测试数据错误。

- [x] **Step 5: 实现最小状态分类改动**

在 `writeMetrics(...)` 中新增 `notices` 和 `failures` 两个集合。无映射分支只写入 `notices`；真实写入异常继续写入 `failures`。循环结束后按以下规则处理：

```java
if (message.metrics().isEmpty()) {
    failures.add("未解析到可写入污染物指标");
}
if (failures.isEmpty() && notices.isEmpty()) {
    return;
}
List<String> messages = new ArrayList<>(failures);
messages.addAll(notices);
if (failures.isEmpty()) {
    raw.setParseStatus(GisRawDataParseStatusEnum.SUCCESS.getCode());
} else {
    raw.setParseStatus(successCount > 0
        ? GisRawDataParseStatusEnum.PARTIAL_SUCCESS.getCode()
        : GisRawDataParseStatusEnum.FAILED.getCode());
}
raw.setErrorMessage(truncate(String.join("；", messages)));
rawDataMapper.updateById(raw);
```

必须保证失败信息和配置提示都保留，且只有 `failures` 影响状态。

- [x] **Step 6: 运行 HJ212 业务测试确认绿灯**

使用 Step 4 的 Maven 命令。预期 `GisHj212UploadServiceImplTest` 全部通过，特别确认既有“单指标写入失败为部分成功”测试仍通过。

- [x] **Step 7: 运行 HJ212 聚焦回归**

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
-Dtest=GisHj212ProtocolCodecTest,GisHj212FrameDecoderTest,GisHj212AccessConfigResolverTest,GisHj212UploadServiceImplTest,GisHj212ServerHandlerTest,GisHj212TcpServerPolicyTest,GisHj212TcpLoopbackTest,GisHj212DeviceSimulatorTest \
-Dsurefire.failIfNoSpecifiedTests=false test
```

预期：HJ212 聚焦测试全部通过；若全量 `ruoyi-gis` 测试仍出现既有失败，只记录实际失败，不将其归因于本次逻辑。

实际结果：包含模拟器的 8 个测试类共运行 67 个测试，其中 1 个既有失败来自 `GisHj212DeviceSimulatorTest.usesLocalDevelopmentDefaults`，原因是已有提交将默认密码改为 `123456789` 但测试仍断言空密码；排除该无关模拟器契约后，7 个 HJ212 服务端测试类共 61 个测试全部通过。

- [x] **Step 8: 更新验收台账并检查差异**

将 `GIS-CHANGE-0119` 和三期台账从“待实施”改为“已完成”，写入实际测试数量；执行：

```bash
git diff --check
git status --short
git diff --stat
```

确认生产代码、测试和文档均属于本次范围，未包含用户本地配置文件。

- [x] **Step 9: 提交实现**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/hj212/service/impl/GisHj212UploadServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/hj212/service/impl/GisHj212UploadServiceImplTest.java \
  docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase3/README.md
git commit -m "fix(gis): 将未配置污染物上报标记为成功"
```

## Plan Self-Review

- 规格覆盖：全部未配置、部分未配置、真实写入失败和无可解析指标均有独立测试和状态规则。
- 协议边界：未改变 `QnRtn` 编码、`CN=9014` 应答、CRC 或 Flag 语义。
- 数据边界：未配置指标不写 history/latest；已配置指标继续复用同一个 rawDataId。
- 占位检查：无 `TBD`、`TODO` 或未定义方法。
- 回归范围：使用 JDK 25 和 `ruoyi-gis` HJ212 聚焦测试，不声称全量测试无既有失败。
