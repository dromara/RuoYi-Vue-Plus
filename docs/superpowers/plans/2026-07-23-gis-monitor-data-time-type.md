# 监测数据时间粒度接口 Implementation Plan

**Goal:** 完成 `/gis/monitor-data/device/{deviceId}/latest` 和 `/gis/monitor-data/device/{deviceId}/history` 的 `type` 参数支持，区分分钟值、小时值和日均值。

**Tech Stack:** JDK25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito。

## 执行清单

- ✅ 阅读现有监测数据 Controller、latest/history Service、Mapper 和 `GisMonitorDataQueryServiceImplTest`。
- ✅ 明确接口口径：`MINUTE` 默认兼容旧行为，`HOUR/DAY` 从历史表按小时/日期平均。
- ✅ 先补失败测试：Controller 方法签名新增 `type`，Service 小时/日均值走聚合 Mapper。
- ✅ 新增 `GisMonitorDataTimeTypeEnum`，统一解析 `MINUTE/HOUR/DAY`。
- ✅ `GisMonitorDataController` 两个设备维度接口接收可选 `type` 参数。
- ✅ `IGisMonitorDataLatestService` 和 `IGisMonitorDataHistoryService` 增加带 `type` 的重载，并保留旧签名默认转发。
- ✅ `GisMonitorDataHistoryMapper` 增加设备小时/日均分页聚合查询和最新聚合查询。
- ✅ `GisMonitorDataLatestServiceImpl` 的小时/日均 latest 分支按设备启用指标配置补齐占位。
- ✅ `GisMonitorDataHistoryServiceImpl` 的小时/日均 history 分支走数据库侧聚合分页。
- ✅ 运行目标测试：`GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest`。
- ✅ 运行主代码编译和 `git diff --check`。
- ✅ 更新全局设计变更、三期台账和 GIS 复盘文档。

## 验收命令

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
git diff --check
```
