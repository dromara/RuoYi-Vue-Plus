# GIS 控制指令发送可靠性修复实施计划

## 目标

修复认证状态未同步、已有指令发送时编号重复，以及动作请求模板缺少动态变量的问题，并通过聚焦测试固定行为。

## 执行清单

- ✅ Task 1：在 `GisControlCommandServiceFboxTest` 增加认证同步和已有记录发送回归测试，先确认当前实现失败。
- ✅ Task 2：在 `GisMqttDeviceControlAdapterTest` 增加 `{uuid}`、`{timestamp}` 和 `{deviceCode}` 同次替换测试，先确认当前实现失败。
- ✅ Task 3：调整 `GisControlCommandServiceImpl`，复用已有控制记录、同步认证状态、阻止重复 Outbox，并增强自动编号唯一性。
- ✅ Task 4：调整 `GisMqttDeviceControlAdapter`，集中替换端点、元数据和请求载荷变量。
- ✅ Task 5：运行 JDK 25 聚焦测试、GIS 模块相关回归和 `git diff --check`。
- ✅ Task 6：追加集成陷阱、全局设计变更和三期台账记录。

## 验证命令

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) bash mvnw -pl ruoyi-modules/ruoyi-gis -am \
  -Dmaven.test.skip=false \
  -Dtest=GisControlCommandServiceFboxTest,GisControlCommandAuthenticationTest,GisMqttDeviceControlAdapterTest,GisMqttCommandOutboxSchedulerTest \
  -Dsurefire.failIfNoSpecifiedTests=false test

git diff --check
```
