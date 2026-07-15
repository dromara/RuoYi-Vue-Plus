# GIS 三期实时监测与预警底座 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 建成 GIS 三期实时监测、预警闭环、视频通道、远程控制记录和看板汇总的后端业务底座，使真实设备到场后可以通过协议适配器直接写入统一业务服务。

**Architecture:** 先落库表、枚举、字典和接口契约，再按配置管理、监测写入、设备状态、预警闭环、视频控制记录、看板汇总逐步实现。真实 HTTP/MQTT/Modbus/视频平台/控制网关不在本轮连接，`manual`、`simulate` 和采集任务运行接口调用统一监测写入服务，后续协议适配器也必须走同一入口。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、MapStruct Plus、Sa-Token、RuoYi-Plus、JUnit 5、Mockito、AssertJ、MySQL 8、Maven。

## Global Constraints

- GIS 后端代码必须位于 `ruoyi-modules/ruoyi-gis`。
- 所有 GIS 业务表使用 `gis_` 前缀。
- 所有新增类、字段和方法必须使用中文 JavaDoc，并标注 `@author Liu Hao`。
- 所有数据库表和字段必须添加中文注释。
- GIS 小数字段除金额或高精度字段外使用 `double`，日期时间字段使用 Java `LocalDateTime`。
- 本轮不实现真实 HTTP、MQTT、WebSocket、Modbus、GB28181 或第三方视频平台连接。
- 本轮不下发真实远程控制指令。
- 本轮不修改真实 GIS 一张图前端、Mars3D/Cesium 代码或 `views/gisControl/home`。
- 三期真实设备协议接入后必须调用统一监测写入服务，不直接绕过历史数据、最新数据、设备状态和预警计算链路。
- JDK 使用 `/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home`。
- 每个执行步骤使用 `- [ ] ❌` 标识未完成，完成后改为 `- [x] ✅`。

---

## Scope Check

三期底座覆盖多个业务子系统，但它们依赖同一批枚举、数据表和统一监测写入服务。为了避免跨计划之间接口漂移，本计划保留为一个总计划，并按任务拆成独立可验收提交：

1. 表结构、枚举、SQL 和接口契约。
2. 配置管理 CRUD。
3. 监测数据统一写入。
4. 设备状态。
5. 预警闭环。
6. 视频通道与控制指令记录。
7. 看板汇总。
8. 文档复盘与最终验证。

---

## File Structure

### SQL and Documentation

- Modify: `script/sql/gis.sql`
  - 增加三期 13 张业务表、系统菜单、按钮权限和字典初始化。
- Create: `script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql`
  - 存量环境升级 SQL，包含建表、字典和菜单权限增量。
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
  - 收口 `GIS-CHANGE-0066` 的实现状态和验证结果。
- Modify: `docs/superpowers/gis-phase3/README.md`
  - 更新三期任务台账、计划链接、提交号和验收记录。
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
  - 记录无设备阶段先做业务底座的边界和后续接入注意事项。
- Modify: `.codex/skills/gis/SKILL.md`
  - 更新当前进度和已知问题。

### Enums

- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisDeviceAccessModeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisDeviceAccessProtocolEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisDeviceAuthTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisDeviceCollectModeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisDeviceCollectResultStatusEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMetricDataTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMonitorDataStatusEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMonitorDataSourceTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisRawDataParseStatusEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisWarningConditionTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisWarningLevelEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisWarningTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisWarningStatusEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisWarningProcessActionEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisNotificationChannelEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisNotificationSendStatusEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisVideoPlatformTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisControlCommandTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisControlAuthStatusEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisControlExecuteStatusEnum.java`

### Domain Groups

For each entity below, create the standard RuoYi-Plus set:

- Entity: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/<Name>.java`
- BO: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/<Name>Bo.java`
- VO: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/<Name>Vo.java`
- Mapper: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/<Name>Mapper.java`
- Service: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/I<Name>Service.java`
- ServiceImpl: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/<Name>ServiceImpl.java`
- Controller: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/<Name>Controller.java`

Names:

- `GisDeviceAccessConfig`
- `GisDeviceMetricConfig`
- `GisDeviceCollectTask`
- `GisDeviceRawData`
- `GisMonitorDataHistory`
- `GisMonitorDataLatest`
- `GisDeviceStatusLog`
- `GisWarningRule`
- `GisWarningRecord`
- `GisWarningProcessRecord`
- `GisNotificationLog`
- `GisVideoChannel`
- `GisControlCommand`

### Shared Services and Dashboard Types

- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMonitorDataWriteBo.java`
  - 手工、模拟和后续协议适配器共用的监测数据写入请求。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDashboardQueryBo.java`
  - 看板查询筛选条件。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDashboardSummaryVo.java`
  - 顶部核心指标。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDashboardChartItemVo.java`
  - 图表通用键值项。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDashboardTrendPointVo.java`
  - 趋势点。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDashboardRealtimeEventVo.java`
  - 实时动态项。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMonitorDataWriteService.java`
  - 统一监测写入入口。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisWarningEvaluateService.java`
  - 预警规则计算入口。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisDashboardService.java`
  - 看板汇总查询入口。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningEvaluateServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDashboardServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDataController.java`
  - 最新、历史、趋势、原始、手工写入和模拟写入接口。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceStatusController.java`
  - 状态日志、刷新和人工标记接口。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDashboardController.java`
  - 看板汇总接口。

### Tests

- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3EnumPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceConfigServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceStatusServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisVideoControlServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDashboardServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTestConverterFactory.java`
  - 注册新增 BO/Entity、Entity/VO 转换器。

---

### Task 1: SQL、枚举和接口契约

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3EnumPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`
- Create: all enum files listed in "Enums".
- Modify: `script/sql/gis.sql`
- Create: `script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql`

**Interfaces:**
- Consumes:
  - Existing GIS enum style: `code`、`info`、`isValid(String code): boolean`。
  - Existing controller permission style: `@SaCheckPermission("gis:<business>:<action>")`。
- Produces:
  - 13 new GIS tables.
  - 20 new enum classes with `isValid`.
  - Controller route contract for later tasks.

- [x] ✅ **Step 1: Write failing SQL policy test**

Create `GisPhase3SqlPolicyTest`:

```java
package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS三期SQL契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPhase3SqlPolicyTest {

    private static final Path GIS_SQL = Path.of("script/sql/gis.sql");
    private static final List<String> TABLES = List.of(
        "gis_device_access_config",
        "gis_device_metric_config",
        "gis_device_collect_task",
        "gis_device_raw_data",
        "gis_monitor_data_history",
        "gis_monitor_data_latest",
        "gis_device_status_log",
        "gis_warning_rule",
        "gis_warning_record",
        "gis_warning_process_record",
        "gis_notification_log",
        "gis_video_channel",
        "gis_control_command"
    );

    @Test
    void gisSqlDefinesAllPhase3TablesWithChineseCommentsAndNoDecimal() throws Exception {
        String sql = Files.readString(GIS_SQL);

        for (String table : TABLES) {
            assertThat(sql).contains("drop table if exists " + table);
            assertThat(sql).contains("create table " + table);
            assertThat(sql).containsPattern("(?s)create table " + table + ".*comment = 'GIS");
        }
        assertThat(sql).doesNotContain("decimal(");
        assertThat(sql).contains("unique key uk_gis_monitor_data_latest_device_metric (device_id, metric_code)");
        assertThat(sql).contains("unique key uk_gis_device_metric_config_type_metric (device_type, metric_code)");
        assertThat(sql).contains("unique key uk_gis_warning_rule_code (rule_code)");
    }

    @Test
    void gisSqlDefinesPhase3MenusAndDictionaries() throws Exception {
        String sql = Files.readString(GIS_SQL);

        assertThat(sql).contains("gis:device-access-config:list");
        assertThat(sql).contains("gis:device-metric-config:list");
        assertThat(sql).contains("gis:device-collect-task:list");
        assertThat(sql).contains("gis:monitor-data:latest");
        assertThat(sql).contains("gis:warning-rule:list");
        assertThat(sql).contains("gis:warning-record:list");
        assertThat(sql).contains("gis:video-channel:list");
        assertThat(sql).contains("gis:control-command:list");
        assertThat(sql).contains("gis:dashboard:query");
        assertThat(sql).contains("gis_warning_level");
        assertThat(sql).contains("gis_monitor_data_status");
        assertThat(sql).contains("gis_control_execute_status");
    }
}
```

- [x] ✅ **Step 2: Run SQL policy test to verify it fails**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisPhase3SqlPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because phase3 tables and dictionaries are not yet in `script/sql/gis.sql`.

- [x] ✅ **Step 3: Write failing enum policy test**

Create `GisPhase3EnumPolicyTest`:

```java
package org.dromara.gis;

import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisDeviceAccessProtocolEnum;
import org.dromara.gis.enums.GisDeviceCollectModeEnum;
import org.dromara.gis.enums.GisMonitorDataSourceTypeEnum;
import org.dromara.gis.enums.GisMonitorDataStatusEnum;
import org.dromara.gis.enums.GisWarningLevelEnum;
import org.dromara.gis.enums.GisWarningStatusEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS三期枚举契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPhase3EnumPolicyTest {

    @Test
    void phase3EnumsAcceptExpectedValuesAndRejectUnknownValues() {
        assertThat(GisDeviceAccessProtocolEnum.isValid("MQTT")).isTrue();
        assertThat(GisDeviceAccessProtocolEnum.isValid("ModbusTCP")).isTrue();
        assertThat(GisDeviceAccessProtocolEnum.isValid("UNKNOWN")).isFalse();

        assertThat(GisDeviceCollectModeEnum.isValid("MANUAL")).isTrue();
        assertThat(GisDeviceCollectModeEnum.isValid("SIMULATE")).isTrue();

        assertThat(GisMonitorDataSourceTypeEnum.isValid("MANUAL")).isTrue();
        assertThat(GisMonitorDataSourceTypeEnum.isValid("SIMULATE")).isTrue();
        assertThat(GisMonitorDataStatusEnum.isValid("NORMAL")).isTrue();
        assertThat(GisMonitorDataStatusEnum.isValid("EXCEEDED")).isTrue();

        assertThat(GisWarningLevelEnum.isValid("LEVEL_1")).isTrue();
        assertThat(GisWarningStatusEnum.isValid("PENDING")).isTrue();
        assertThat(GisControlExecuteStatusEnum.isValid("PENDING")).isTrue();
        assertThat(GisControlExecuteStatusEnum.isValid("SUCCESS")).isTrue();
    }
}
```

- [x] ✅ **Step 4: Create enum classes**

For every new enum, use this exact pattern with the enum-specific values:

```java
package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * GIS设备接入协议枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisDeviceAccessProtocolEnum {

    /**
     * HTTP协议。
     */
    HTTP("HTTP", "HTTP"),

    /**
     * HTTPS协议。
     */
    HTTPS("HTTPS", "HTTPS"),

    /**
     * MQTT协议。
     */
    MQTT("MQTT", "MQTT"),

    /**
     * WebSocket协议。
     */
    WebSocket("WebSocket", "WebSocket"),

    /**
     * Modbus TCP协议。
     */
    ModbusTCP("ModbusTCP", "Modbus TCP"),

    /**
     * Modbus RTU协议。
     */
    ModbusRTU("ModbusRTU", "Modbus RTU"),

    /**
     * GB28181视频协议。
     */
    GB28181("GB28181", "GB28181"),

    /**
     * 其他协议。
     */
    OTHER("OTHER", "其他");

    /**
     * 编码。
     */
    private final String code;

    /**
     * 描述。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 编码
     * @return true=合法，false=不合法
     */
    public static boolean isValid(String code) {
        return Arrays.stream(values()).anyMatch(item -> item.code.equals(code));
    }
}
```

Use these value sets:

```text
GisDeviceAccessModeEnum: PLATFORM=平台对接, DIRECT=设备直连
GisDeviceAuthTypeEnum: NONE=无认证, TOKEN=Token, BASIC=Basic, SIGN=签名, CERT=证书
GisDeviceCollectModeEnum: PULL=主动拉取, SUBSCRIBE=被动订阅, MANUAL=手工录入, IMPORT=Excel导入, SIMULATE=模拟数据
GisDeviceCollectResultStatusEnum: SUCCESS=成功, FAILED=失败, PARTIAL_SUCCESS=部分成功, NOT_EXECUTED=未执行
GisMetricDataTypeEnum: NUMBER=数值, TEXT=文本, BOOLEAN=布尔, JSON=JSON
GisMonitorDataStatusEnum: NORMAL=正常, EXCEEDED=超标, ABNORMAL=异常, INVALID=无效
GisMonitorDataSourceTypeEnum: HTTP=接口采集, MQTT=MQTT, WEBSOCKET=WebSocket, MODBUS=Modbus, MANUAL=手工录入, IMPORT=Excel导入, SIMULATE=模拟数据
GisRawDataParseStatusEnum: SUCCESS=成功, FAILED=失败, PARTIAL_SUCCESS=部分成功
GisWarningConditionTypeEnum: GT=大于, LT=小于, OUT_OF_RANGE=区间外, CONTINUOUS_EXCEEDED=连续超标, DURATION_EXCEEDED=持续超标, OFFLINE=离线, FAULT=故障, DATA_ABNORMAL=数据异常
GisWarningLevelEnum: LEVEL_1=一级预警, LEVEL_2=二级预警, LEVEL_3=三级预警
GisWarningTypeEnum: WATER_QUALITY=水质超标, WATER_LEVEL=液位超限, FLOW=流量异常, RAINFALL=雨量异常, DEVICE_OFFLINE=设备离线, DEVICE_FAULT=设备故障, DATA_ABNORMAL=数据异常, EMERGENCY_POOL_CAPACITY=应急池容量不足
GisWarningStatusEnum: PENDING=待处置, PROCESSING=处理中, PROCESSED=已处置, CLOSED=已关闭, FALSE_POSITIVE=误报
GisWarningProcessActionEnum: ACCEPT=接收, DISPATCH=派发, PROCESS=处置, CLOSE=关闭, FALSE_POSITIVE=标记误报
GisNotificationChannelEnum: SYSTEM=系统消息, SMS=短信, EMAIL=邮件, WECHAT_WORK=企业微信, DINGTALK=钉钉
GisNotificationSendStatusEnum: PENDING=待发送, SUCCESS=发送成功, FAILED=发送失败, SKIPPED=跳过
GisVideoPlatformTypeEnum: GB28181=GB28181, HIKVISION=海康平台, DAHUA=大华平台, STREAM_URL=直播流, OTHER=其他
GisControlCommandTypeEnum: OPEN=开启, CLOSE=关闭, START=启动, STOP=停止, ADJUST_OPENING=开度调节, RESET=复位
GisControlAuthStatusEnum: PENDING=待认证, PASSED=认证通过, FAILED=认证失败, NOT_REQUIRED=无需认证
GisControlExecuteStatusEnum: PENDING=待执行, EXECUTING=执行中, SUCCESS=成功, FAILED=失败, TIMEOUT=超时, CANCELED=撤销
```

- [x] ✅ **Step 5: Add SQL tables and dictionaries**

Append the phase3 SQL after existing GIS business tables and before dictionary inserts when possible. Each table must include `create_dept/create_by/create_time/update_by/update_time` and `del_flag` when it is a mutable business table.

Use these primary keys and unique keys:

```sql
primary key (config_id),
unique key uk_gis_device_access_config_code (config_code)

primary key (metric_config_id),
unique key uk_gis_device_metric_config_type_metric (device_type, metric_code)

primary key (task_id),
unique key uk_gis_device_collect_task_code (task_code)

primary key (raw_data_id),
key idx_gis_device_raw_data_device_time (device_id, receive_time)

primary key (history_id),
unique key uk_gis_monitor_data_history_unique (device_id, metric_code, collect_time, source_type)

primary key (latest_id),
unique key uk_gis_monitor_data_latest_device_metric (device_id, metric_code)

primary key (status_log_id),
key idx_gis_device_status_log_device_time (device_id, change_time)

primary key (rule_id),
unique key uk_gis_warning_rule_code (rule_code)

primary key (warning_id),
unique key uk_gis_warning_record_code (warning_code)

primary key (process_id),
key idx_gis_warning_process_record_warning (warning_id, process_time)

primary key (notification_id),
key idx_gis_notification_log_biz (biz_type, biz_id)

primary key (channel_id),
unique key uk_gis_video_channel_code (channel_code)

primary key (command_id),
unique key uk_gis_control_command_code (command_code)
```

- [x] ✅ **Step 6: Run Task 1 tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisPhase3SqlPolicyTest,GisPhase3EnumPolicyTest,GisPhase3ControllerPolicyTest \
-Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: `GisPhase3SqlPolicyTest` and `GisPhase3EnumPolicyTest` PASS; `GisPhase3ControllerPolicyTest` can be added in Task 2 before controller classes exist.

- [x] ✅ **Step 7: Commit Task 1**

```bash
git add script/sql/gis.sql script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3EnumPolicyTest.java
git commit -m "feat: 新增GIS三期底座表和枚举"
```

---

### Task 2: 配置管理 CRUD

**Files:**
- Create standard domain, mapper, service, service impl and controller files for:
  - `GisDeviceAccessConfig`
  - `GisDeviceMetricConfig`
  - `GisDeviceCollectTask`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceConfigServiceImplTest.java`
- Create/Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`

**Interfaces:**
- Consumes:
  - Enums from Task 1.
  - `GisMonitorDeviceMapper.selectVoById(Long deviceId)`.
- Produces:
  - `IGisDeviceAccessConfigService.testConnection(Long configId): Boolean`
  - `IGisDeviceCollectTaskService.runOnce(Long taskId): Boolean`
  - Standard CRUD services for three configuration modules.

- [x] ✅ **Step 1: Write failing service tests**

Create `GisDeviceConfigServiceImplTest` with these core assertions:

```java
@Test
void accessConfigRejectsDuplicateCodeAndInvalidProtocol() {
    GisDeviceAccessConfigBo bo = new GisDeviceAccessConfigBo();
    bo.setConfigCode("AC-001");
    bo.setConfigName("测试HTTP平台");
    bo.setAccessMode("PLATFORM");
    bo.setProtocolType("BAD");
    bo.setAuthType("NONE");
    bo.setEnabled("0");
    bo.setStatus("0");

    assertThatThrownBy(() -> accessConfigService.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("协议类型不合法");

    bo.setProtocolType("HTTP");
    when(accessConfigMapper.existsByConfigCode("AC-001", null)).thenReturn(true);

    assertThatThrownBy(() -> accessConfigService.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("接入配置编号已存在");
}

@Test
void metricConfigRejectsInvalidRangeAndDuplicateMetric() {
    GisDeviceMetricConfigBo bo = new GisDeviceMetricConfigBo();
    bo.setDeviceType("FLOW");
    bo.setMetricCode("FLOW");
    bo.setMetricName("瞬时流量");
    bo.setDataType("NUMBER");
    bo.setMinValue(100D);
    bo.setMaxValue(10D);
    bo.setWarningEnabled("1");
    bo.setStatus("0");

    assertThatThrownBy(() -> metricConfigService.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("最大合法值不能小于最小合法值");

    bo.setMinValue(0D);
    when(metricConfigMapper.existsByDeviceTypeAndMetricCode("FLOW", "FLOW", null)).thenReturn(true);

    assertThatThrownBy(() -> metricConfigService.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("同一设备类型下指标编码已存在");
}

@Test
void collectTaskRunOnceRecordsNotExecutedWhenRealDeviceIsUnavailable() {
    GisDeviceCollectTask task = new GisDeviceCollectTask();
    task.setTaskId(10L);
    task.setTaskCode("TASK-001");
    task.setDeviceId(20L);
    task.setAccessConfigId(30L);
    task.setEnabled("0");
    task.setStatus("0");

    when(collectTaskMapper.selectById(10L)).thenReturn(task);
    when(collectTaskMapper.updateById(any(GisDeviceCollectTask.class))).thenReturn(1);

    Boolean result = collectTaskService.runOnce(10L);

    assertThat(result).isTrue();
    verify(collectTaskMapper).updateById(argThat(update ->
        "NOT_EXECUTED".equals(update.getLastResultStatus())
            && update.getLastCollectTime() != null
            && update.getNextCollectTime() != null
    ));
}
```

- [x] ✅ **Step 2: Implement CRUD classes**

Follow existing `GisMonitorDevice` style. For each of the three modules:

```java
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/device-access-config")
public class GisDeviceAccessConfigController extends BaseController {

    private final IGisDeviceAccessConfigService deviceAccessConfigService;

    /**
     * 查询设备接入配置列表。
     */
    @SaCheckPermission("gis:device-access-config:list")
    @GetMapping("/list")
    public PageResult<GisDeviceAccessConfigVo> list(GisDeviceAccessConfigBo bo, PageQuery pageQuery) {
        return deviceAccessConfigService.queryPageList(bo, pageQuery);
    }

    /**
     * 测试设备接入配置。
     */
    @SaCheckPermission("gis:device-access-config:test")
    @Log(title = "设备接入配置", businessType = BusinessType.OTHER)
    @PostMapping("/{configId}/test")
    public R<Boolean> test(@PathVariable Long configId) {
        return R.ok(deviceAccessConfigService.testConnection(configId));
    }
}
```

`testConnection` must not connect to real equipment. It validates existence, writes `last_test_time` and `last_test_result = NOT_EXECUTED`, then returns `true`.

- [x] ✅ **Step 3: Add controller route policy test**

In `GisPhase3ControllerPolicyTest`:

```java
@Test
void configurationControllersExposeExpectedRoutesAndPermissions() throws Exception {
    assertController(GisDeviceAccessConfigController.class, "/gis/device-access-config", "gis:device-access-config:list");
    assertController(GisDeviceMetricConfigController.class, "/gis/device-metric-config", "gis:device-metric-config:list");
    assertController(GisDeviceCollectTaskController.class, "/gis/device-collect-task", "gis:device-collect-task:list");

    Method test = GisDeviceAccessConfigController.class.getDeclaredMethod("test", Long.class);
    assertThat(test.getAnnotation(PostMapping.class).value()).containsExactly("/{configId}/test");
    assertThat(test.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:device-access-config:test");

    Method run = GisDeviceCollectTaskController.class.getDeclaredMethod("run", Long.class);
    assertThat(run.getAnnotation(PostMapping.class).value()).containsExactly("/{taskId}/run");
    assertThat(run.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:device-collect-task:run");
}
```

- [x] ✅ **Step 4: Run Task 2 tests**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisDeviceConfigServiceImplTest,GisPhase3ControllerPolicyTest \
-Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [x] ✅ **Step 5: Commit Task 2**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceConfigServiceImplTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java
git commit -m "feat: 新增GIS设备接入配置管理"
```

---

### Task 3: 监测数据统一写入

**Files:**
- Create standard domain files for:
  - `GisDeviceRawData`
  - `GisMonitorDataHistory`
  - `GisMonitorDataLatest`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMonitorDataWriteBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMonitorDataWriteService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDataController.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java`

**Interfaces:**
- Consumes:
  - `GisMonitorDeviceMapper.selectVoById(Long deviceId)`
  - `GisDeviceMetricConfigMapper.selectEnabledByDeviceTypeAndMetricCode(String deviceType, String metricCode)`
  - `IGisWarningEvaluateService.evaluateMonitorData(GisMonitorDataHistoryVo history): void`
- Produces:
  - `IGisMonitorDataWriteService.write(GisMonitorDataWriteBo bo): GisMonitorDataHistoryVo`
  - `GisMonitorDataController.manual(GisMonitorDataWriteBo bo): R<GisMonitorDataHistoryVo>`
  - `GisMonitorDataController.simulate(GisMonitorDataWriteBo bo): R<GisMonitorDataHistoryVo>`

- [x] ✅ **Step 1: Write failing write service tests**

Create tests for these behaviors:

```java
@Test
void writeRejectsDisabledDevice() {
    GisMonitorDeviceVo device = device("FLOW", "1");
    when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);

    GisMonitorDataWriteBo bo = writeBo();

    assertThatThrownBy(() -> service.write(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("禁用设备不允许写入监测数据");
}

@Test
void writeStoresRawHistoryLatestAndEvaluatesWarnings() {
    GisMonitorDeviceVo device = device("FLOW", "0");
    GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 100D);
    when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
    when(metricConfigMapper.selectEnabledByDeviceTypeAndMetricCode("FLOW", "FLOW")).thenReturn(metric);
    when(rawDataMapper.insert(any(GisDeviceRawData.class))).thenAnswer(invocation -> {
        GisDeviceRawData raw = invocation.getArgument(0);
        raw.setRawDataId(100L);
        return 1;
    });
    when(historyMapper.existsDuplicate(10L, "FLOW", COLLECT_TIME, "MANUAL")).thenReturn(false);
    when(historyMapper.insert(any(GisMonitorDataHistory.class))).thenAnswer(invocation -> {
        GisMonitorDataHistory history = invocation.getArgument(0);
        history.setHistoryId(200L);
        return 1;
    });
    when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(null);
    when(latestMapper.insert(any(GisMonitorDataLatest.class))).thenReturn(1);
    when(monitorDeviceMapper.updateById(any())).thenReturn(1);

    GisMonitorDataHistoryVo result = service.write(writeBo());

    assertThat(result.getHistoryId()).isEqualTo(200L);
    verify(rawDataMapper).insert(argThat(raw -> "SUCCESS".equals(raw.getParseStatus())));
    verify(historyMapper).insert(argThat(history -> "NORMAL".equals(history.getDataStatus())));
    verify(latestMapper).insert(argThat(latest -> latest.getRawDataId().equals(100L)));
    verify(warningEvaluateService).evaluateMonitorData(any(GisMonitorDataHistoryVo.class));
}

@Test
void writeOutOfRangeDataDoesNotUpdateLatestButKeepsHistory() {
    GisMonitorDeviceVo device = device("FLOW", "0");
    GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 10D);
    when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
    when(metricConfigMapper.selectEnabledByDeviceTypeAndMetricCode("FLOW", "FLOW")).thenReturn(metric);
    when(rawDataMapper.insert(any())).thenReturn(1);
    when(historyMapper.existsDuplicate(10L, "FLOW", COLLECT_TIME, "MANUAL")).thenReturn(false);
    when(historyMapper.insert(any())).thenReturn(1);

    GisMonitorDataWriteBo bo = writeBo();
    bo.setMetricValue("20");
    GisMonitorDataHistoryVo result = service.write(bo);

    assertThat(result.getDataStatus()).isEqualTo("EXCEEDED");
    verify(latestMapper, never()).insert(any());
    verify(latestMapper, never()).updateById(any());
}
```

- [x] ✅ **Step 2: Implement write request BO**

`GisMonitorDataWriteBo` fields:

```java
private Long deviceId;
private String metricCode;
private String metricName;
private String metricValue;
private String metricUnit;
private LocalDateTime collectTime;
private String sourceType;
private String rawContent;
private String remark;
```

Validation rules in service:

```java
if (bo.getDeviceId() == null) throw new ServiceException("设备ID不能为空");
if (StringUtils.isBlank(bo.getMetricCode())) throw new ServiceException("指标编码不能为空");
if (StringUtils.isBlank(bo.getMetricValue())) throw new ServiceException("指标值不能为空");
if (!GisMonitorDataSourceTypeEnum.isValid(bo.getSourceType())) throw new ServiceException("数据来源不合法");
```

- [x] ✅ **Step 3: Implement `GisMonitorDataWriteServiceImpl.write`**

Use this sequence:

```java
@Transactional(rollbackFor = Exception.class)
public GisMonitorDataHistoryVo write(GisMonitorDataWriteBo bo) {
    LocalDateTime collectTime = bo.getCollectTime() == null ? LocalDateTime.now() : bo.getCollectTime();
    GisMonitorDeviceVo device = requireDevice(bo.getDeviceId());
    GisDeviceMetricConfigVo metric = requireMetric(device.getDeviceType(), bo.getMetricCode());
    GisDeviceRawData raw = saveRawData(bo, device, collectTime, "SUCCESS", null);
    GisMonitorDataHistory history = buildHistory(bo, device, metric, raw.getRawDataId(), collectTime);
    if (historyMapper.existsDuplicate(history.getDeviceId(), history.getMetricCode(), history.getCollectTime(), history.getSourceType())) {
        throw new ServiceException("监测数据重复");
    }
    historyMapper.insert(history);
    if ("NORMAL".equals(history.getDataStatus())) {
        upsertLatest(history);
    }
    updateDeviceLastCollectTime(device.getDeviceId(), collectTime);
    GisMonitorDataHistoryVo vo = MapstructUtils.convert(history, GisMonitorDataHistoryVo.class);
    warningEvaluateService.evaluateMonitorData(vo);
    return vo;
}
```

- [x] ✅ **Step 4: Implement monitor data controller**

Routes:

```java
@SaCheckPermission("gis:monitor-data:latest")
@GetMapping("/latest/list")
public PageResult<GisMonitorDataLatestVo> latest(GisMonitorDataLatestBo bo, PageQuery pageQuery)

@SaCheckPermission("gis:monitor-data:history")
@GetMapping("/history/list")
public PageResult<GisMonitorDataHistoryVo> history(GisMonitorDataHistoryBo bo, PageQuery pageQuery)

@SaCheckPermission("gis:monitor-data:write")
@PostMapping("/manual")
public R<GisMonitorDataHistoryVo> manual(@Validated @RequestBody GisMonitorDataWriteBo bo)

@SaCheckPermission("gis:monitor-data:simulate")
@PostMapping("/simulate")
public R<GisMonitorDataHistoryVo> simulate(@Validated @RequestBody GisMonitorDataWriteBo bo)
```

`simulate` sets `sourceType = SIMULATE` if request does not provide a source.

- [x] ✅ **Step 5: Run Task 3 tests**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisMonitorDataWriteServiceImplTest,GisPhase3ControllerPolicyTest \
-Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [x] ✅ **Step 6: Commit Task 3**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java
git commit -m "feat: 实现GIS监测数据统一写入"
```

---

### Task 4: 设备状态日志和人工标记

**Files:**
- Create standard domain files for `GisDeviceStatusLog`.
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceStatusController.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceStatusServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMonitorDeviceService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java`

**Interfaces:**
- Consumes:
  - `GisMonitorDeviceMapper.selectById(Long deviceId)`
  - `GisMonitorDeviceMapper.updateById(GisMonitorDevice device)`
- Produces:
  - `IGisMonitorDeviceService.markHealthStatus(Long deviceId, String healthStatus, String reason): Boolean`
  - `IGisMonitorDeviceService.refreshHealthStatus(Long deviceId): Boolean`

- [x] ✅ **Step 1: Write failing status tests**

```java
@Test
void markHealthStatusUpdatesDeviceAndWritesStatusLog() {
    GisMonitorDevice device = new GisMonitorDevice();
    device.setDeviceId(10L);
    device.setHealthStatus("ONLINE");
    when(monitorDeviceMapper.selectById(10L)).thenReturn(device);
    when(monitorDeviceMapper.updateById(any())).thenReturn(1);
    when(statusLogMapper.insert(any())).thenReturn(1);

    Boolean result = service.markHealthStatus(10L, "FAULT", "现场人工标记故障");

    assertThat(result).isTrue();
    verify(monitorDeviceMapper).updateById(argThat(update -> "FAULT".equals(update.getHealthStatus())));
    verify(statusLogMapper).insert(argThat(log ->
        "ONLINE".equals(log.getBeforeStatus())
            && "FAULT".equals(log.getAfterStatus())
            && "现场人工标记故障".equals(log.getChangeReason())
    ));
}

@Test
void refreshHealthStatusMarksOfflineWhenLastCollectTimeExpired() {
    GisMonitorDevice device = new GisMonitorDevice();
    device.setDeviceId(10L);
    device.setHealthStatus("ONLINE");
    device.setLastCollectTime(LocalDateTime.now().minusMinutes(20));
    when(monitorDeviceMapper.selectById(10L)).thenReturn(device);
    when(collectTaskMapper.selectMinEnabledIntervalByDeviceId(10L)).thenReturn(300);
    when(monitorDeviceMapper.updateById(any())).thenReturn(1);
    when(statusLogMapper.insert(any())).thenReturn(1);

    Boolean result = service.refreshHealthStatus(10L);

    assertThat(result).isTrue();
    verify(monitorDeviceMapper).updateById(argThat(update -> "OFFLINE".equals(update.getHealthStatus())));
}
```

- [x] ✅ **Step 2: Implement device status methods**

Rules:

```java
if (!GisDeviceHealthStatusEnum.isValid(healthStatus)) {
    throw new ServiceException("设备健康状态不合法");
}
if (StringUtils.isBlank(reason)) {
    throw new ServiceException("状态变更原因不能为空");
}
```

Refresh offline rule:

```java
Integer intervalSeconds = collectTaskMapper.selectMinEnabledIntervalByDeviceId(deviceId);
int thresholdSeconds = intervalSeconds == null ? 600 : intervalSeconds * 3;
boolean offline = device.getLastCollectTime() == null
    || device.getLastCollectTime().isBefore(LocalDateTime.now().minusSeconds(thresholdSeconds));
String nextStatus = offline ? "OFFLINE" : "ONLINE";
```

- [x] ✅ **Step 3: Add status controller routes**

```java
@SaCheckPermission("gis:device-status:query")
@GetMapping("/log/list")
public PageResult<GisDeviceStatusLogVo> list(GisDeviceStatusLogBo bo, PageQuery pageQuery)

@SaCheckPermission("gis:device-status:refresh")
@PostMapping("/{deviceId}/refresh")
public R<Boolean> refresh(@PathVariable Long deviceId)

@SaCheckPermission("gis:device-status:manual")
@PutMapping("/{deviceId}/manual")
public R<Boolean> manual(@PathVariable Long deviceId, @RequestBody GisDeviceStatusLogBo bo)
```

- [x] ✅ **Step 4: Run Task 4 tests**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisDeviceStatusServiceImplTest,GisMonitorDeviceServiceImplTest,GisPhase3ControllerPolicyTest \
-Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [x] ✅ **Step 5: Commit Task 4**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceStatusServiceImplTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImplTest.java
git commit -m "feat: 新增GIS设备状态日志"
```

---

### Task 5: 预警规则、记录和处置闭环

**Files:**
- Create standard domain files for:
  - `GisWarningRule`
  - `GisWarningRecord`
  - `GisWarningProcessRecord`
  - `GisNotificationLog`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisWarningEvaluateService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningEvaluateServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java`

**Interfaces:**
- Consumes:
  - `GisMonitorDataHistoryVo`
  - `GisWarningRuleMapper.selectEnabledRules(...)`
  - `GisWarningRecordMapper.selectOpenByRuleAndDeviceMetric(...)`
- Produces:
  - `IGisWarningEvaluateService.evaluateMonitorData(GisMonitorDataHistoryVo history): void`
  - `IGisWarningRecordService.accept(Long warningId): Boolean`
  - `IGisWarningRecordService.process(Long warningId, String processContent, String attachmentIds): Boolean`
  - `IGisWarningRecordService.close(Long warningId, String processContent): Boolean`
  - `IGisWarningRecordService.markFalsePositive(Long warningId, String processContent): Boolean`

- [x] ✅ **Step 1: Write failing warning tests**

```java
@Test
void evaluateCreatesWarningAndNotificationWhenThresholdMatched() {
    GisWarningRuleVo rule = warningRule("GT", 10D, null, null, "LEVEL_2", "FLOW");
    GisMonitorDataHistoryVo history = history("FLOW", "15", "NORMAL");
    when(ruleMapper.selectEnabledRules("FLOW", 10L, "FLOW")).thenReturn(List.of(rule));
    when(recordMapper.selectOpenByRuleAndDeviceMetric(1L, 10L, "FLOW", null, null)).thenReturn(null);
    when(recordMapper.insert(any())).thenAnswer(invocation -> {
        GisWarningRecord record = invocation.getArgument(0);
        record.setWarningId(100L);
        return 1;
    });
    when(notificationLogMapper.insert(any())).thenReturn(1);

    service.evaluateMonitorData(history);

    verify(recordMapper).insert(argThat(record ->
        "LEVEL_2".equals(record.getWarningLevel())
            && "FLOW".equals(record.getMetricCode())
            && "PENDING".equals(record.getWarningStatus())
    ));
    verify(notificationLogMapper).insert(argThat(log ->
        "WARNING".equals(log.getBizType())
            && "PENDING".equals(log.getSendStatus())
    ));
}

@Test
void evaluateUpdatesOpenWarningInsteadOfCreatingDuplicate() {
    GisWarningRuleVo rule = warningRule("GT", 10D, null, null, "LEVEL_2", "FLOW");
    GisWarningRecord open = new GisWarningRecord();
    open.setWarningId(100L);
    open.setTriggerCount(1);
    when(ruleMapper.selectEnabledRules("FLOW", 10L, "FLOW")).thenReturn(List.of(rule));
    when(recordMapper.selectOpenByRuleAndDeviceMetric(1L, 10L, "FLOW", null, null)).thenReturn(open);
    when(recordMapper.updateById(any())).thenReturn(1);

    service.evaluateMonitorData(history("FLOW", "15", "NORMAL"));

    verify(recordMapper, never()).insert(any());
    verify(recordMapper).updateById(argThat(update -> update.getTriggerCount() == 2));
}

@Test
void processWarningWritesProcessRecordAndUpdatesStatus() {
    GisWarningRecord record = new GisWarningRecord();
    record.setWarningId(100L);
    record.setWarningStatus("PENDING");
    when(recordMapper.selectById(100L)).thenReturn(record);
    when(recordMapper.updateById(any())).thenReturn(1);
    when(processRecordMapper.insert(any())).thenReturn(1);

    Boolean result = warningRecordService.process(100L, "已现场处置", "");

    assertThat(result).isTrue();
    verify(processRecordMapper).insert(argThat(process ->
        "PROCESS".equals(process.getProcessAction())
            && "PENDING".equals(process.getBeforeStatus())
            && "PROCESSED".equals(process.getAfterStatus())
    ));
}
```

- [x] ✅ **Step 2: Implement warning evaluate service**

Implement supported conditions:

```java
private boolean matches(GisWarningRuleVo rule, GisMonitorDataHistoryVo history) {
    if ("EXCEEDED".equals(history.getDataStatus()) && "DATA_ABNORMAL".equals(rule.getConditionType())) {
        return true;
    }
    double value = Double.parseDouble(history.getMetricValue());
    return switch (rule.getConditionType()) {
        case "GT" -> rule.getThresholdValue() != null && value > rule.getThresholdValue();
        case "LT" -> rule.getThresholdValue() != null && value < rule.getThresholdValue();
        case "OUT_OF_RANGE" -> (rule.getThresholdMin() != null && value < rule.getThresholdMin())
            || (rule.getThresholdMax() != null && value > rule.getThresholdMax());
        default -> false;
    };
}
```

Open warning statuses: `PENDING`、`PROCESSING`、`PROCESSED`.

- [x] ✅ **Step 3: Implement process transitions**

Allowed transitions:

```text
accept: PENDING -> PROCESSING
process: PENDING/PROCESSING -> PROCESSED
close: PENDING/PROCESSING/PROCESSED -> CLOSED
false-positive: PENDING/PROCESSING/PROCESSED -> FALSE_POSITIVE
```

Reject invalid transitions with `ServiceException("预警状态不允许执行该操作")`.

- [x] ✅ **Step 4: Add warning controller routes**

Use:

```text
/gis/warning-rule/list
/gis/warning-rule/{ruleId}
/gis/warning-record/list
/gis/warning-record/{warningId}
/gis/warning-record/{warningId}/accept
/gis/warning-record/{warningId}/process
/gis/warning-record/{warningId}/close
/gis/warning-record/{warningId}/false-positive
```

Permissions:

```text
gis:warning-rule:list
gis:warning-rule:query
gis:warning-rule:add
gis:warning-rule:edit
gis:warning-rule:status
gis:warning-rule:remove
gis:warning-record:list
gis:warning-record:query
gis:warning-record:process
```

- [x] ✅ **Step 5: Run Task 5 tests**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisWarningServiceImplTest,GisMonitorDataWriteServiceImplTest,GisPhase3ControllerPolicyTest \
-Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [x] ✅ **Step 6: Commit Task 5**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java
git commit -m "feat: 新增GIS预警规则和处置闭环"
```

---

### Task 6: 视频通道和远程控制指令记录

**Files:**
- Create standard domain files for:
  - `GisVideoChannel`
  - `GisControlCommand`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisVideoControlServiceImplTest.java`

**Interfaces:**
- Consumes:
  - `GisMonitorDeviceMapper.selectVoById(Long deviceId)`
- Produces:
  - `IGisVideoChannelService.getPlayUrl(Long channelId): String`
  - `IGisVideoChannelService.getRecordUrl(Long channelId): String`
  - `IGisVideoChannelService.recordPtzRequest(Long channelId, String commandPayload): Boolean`
  - `IGisControlCommandService.precheck(GisControlCommandBo bo): Boolean`
  - `IGisControlCommandService.send(GisControlCommandBo bo): GisControlCommandVo`
  - `IGisControlCommandService.cancel(Long commandId): Boolean`

- [x] ✅ **Step 1: Write failing video/control tests**

```java
@Test
void getPlayUrlReturnsConfiguredStreamUrl() {
    GisVideoChannel channel = new GisVideoChannel();
    channel.setChannelId(10L);
    channel.setStreamUrl("rtsp://127.0.0.1/live/001");
    channel.setStatus("0");
    when(videoChannelMapper.selectById(10L)).thenReturn(channel);

    String url = videoChannelService.getPlayUrl(10L);

    assertThat(url).isEqualTo("rtsp://127.0.0.1/live/001");
}

@Test
void sendControlCommandRecordsPendingWithoutRealDeviceDispatch() {
    GisControlCommandBo bo = new GisControlCommandBo();
    bo.setDeviceId(20L);
    bo.setTargetType("MONITOR_DEVICE");
    bo.setTargetId(20L);
    bo.setCommandType("RESET");
    bo.setCommandPayload("{\"reason\":\"test\"}");
    when(monitorDeviceMapper.selectVoById(20L)).thenReturn(enabledDevice());
    when(controlCommandMapper.insert(any())).thenAnswer(invocation -> {
        GisControlCommand command = invocation.getArgument(0);
        command.setCommandId(100L);
        return 1;
    });

    GisControlCommandVo result = controlCommandService.send(bo);

    assertThat(result.getExecuteStatus()).isEqualTo("PENDING");
    assertThat(result.getAuthStatus()).isEqualTo("PENDING");
    verify(controlCommandMapper).insert(argThat(command ->
        command.getCommandCode() != null
            && "RESET".equals(command.getCommandType())
            && "PENDING".equals(command.getExecuteStatus())
    ));
}
```

- [x] ✅ **Step 2: Implement video service**

Rules:

```java
if (!"0".equals(channel.getStatus())) {
    throw new ServiceException("视频通道已禁用");
}
if (StringUtils.isBlank(channel.getStreamUrl())) {
    throw new ServiceException("视频播放地址未配置");
}
```

`ptz` route writes an operation log only through `@Log`, and returns `R.ok(false)` with a service message if `ptzSupported != "1"`.

- [x] ✅ **Step 3: Implement control command service**

Rules:

```java
if (device == null) throw new ServiceException("设备不存在");
if (!"0".equals(device.getStatus())) throw new ServiceException("禁用设备不允许远程控制");
if ("OFFLINE".equals(device.getHealthStatus()) || "FAULT".equals(device.getHealthStatus())) {
    throw new ServiceException("离线或故障设备不允许远程控制");
}
```

`send` creates command with:

```java
authStatus = "PENDING";
executeStatus = "PENDING";
requestTime = LocalDateTime.now();
requestUserId = LoginHelper.getUserId();
```

- [x] ✅ **Step 4: Add routes and controller policy assertions**

Routes:

```text
GET /gis/video-channel/list
GET /gis/video-channel/{channelId}
GET /gis/video-channel/{channelId}/play-url
GET /gis/video-channel/{channelId}/record-url
POST /gis/video-channel/{channelId}/ptz
POST /gis/control-command/precheck
POST /gis/control-command/auth
POST /gis/control-command/send
GET /gis/control-command/{commandId}
GET /gis/control-command/list
POST /gis/control-command/{commandId}/cancel
```

- [x] ✅ **Step 5: Run Task 6 tests**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisVideoControlServiceImplTest,GisPhase3ControllerPolicyTest \
-Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [x] ✅ **Step 6: Commit Task 6**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisVideoControlServiceImplTest.java
git commit -m "feat: 新增GIS视频通道和控制指令记录"
```

---

### Task 7: 看板汇总接口

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDashboardQueryBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDashboardSummaryVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDashboardChartItemVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDashboardTrendPointVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDashboardRealtimeEventVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisDashboardService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDashboardServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDashboardController.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDashboardServiceImplTest.java`

**Interfaces:**
- Consumes:
  - `GisMonitorDeviceMapper.countByHealthStatus(String status)`
  - `GisWarningRecordMapper.countByStatus(String status, GisDashboardQueryBo bo)`
  - `GisMonitorDataHistoryMapper.sumMetricValue(String metricCode, GisDashboardQueryBo bo)`
- Produces:
  - `IGisDashboardService.summary(GisDashboardQueryBo bo): GisDashboardSummaryVo`
  - `IGisDashboardService.warningLevel(GisDashboardQueryBo bo): List<GisDashboardChartItemVo>`
  - `IGisDashboardService.warningTrend(GisDashboardQueryBo bo): List<GisDashboardTrendPointVo>`
  - `IGisDashboardService.deviceStatus(GisDashboardQueryBo bo): List<GisDashboardChartItemVo>`
  - `IGisDashboardService.drainageRank(GisDashboardQueryBo bo): List<GisDashboardChartItemVo>`
  - `IGisDashboardService.realtimeEvents(GisDashboardQueryBo bo): List<GisDashboardRealtimeEventVo>`

- [x] ✅ **Step 1: Write failing dashboard tests**

```java
@Test
void summaryCalculatesDeviceAndWarningMetrics() {
    when(monitorDeviceMapper.countTotal(any())).thenReturn(10L);
    when(monitorDeviceMapper.countByHealthStatus("ONLINE", any())).thenReturn(7L);
    when(monitorDeviceMapper.countAbnormal(any())).thenReturn(2L);
    when(warningRecordMapper.countTotal(any())).thenReturn(5L);
    when(warningRecordMapper.countToday(any())).thenReturn(1L);
    when(warningRecordMapper.countUnhandled(any())).thenReturn(3L);
    when(historyMapper.sumMetricValue("FLOW", any())).thenReturn(128.5D);
    when(historyMapper.countExceededToday(any())).thenReturn(4L);
    when(emergencyPoolMapper.sumAvailableCapacity(any())).thenReturn(300.0D);

    GisDashboardSummaryVo result = service.summary(new GisDashboardQueryBo());

    assertThat(result.getDeviceTotal()).isEqualTo(10L);
    assertThat(result.getDeviceOnline()).isEqualTo(7L);
    assertThat(result.getDeviceOnlineRate()).isEqualTo(70.0D);
    assertThat(result.getWarningUnhandled()).isEqualTo(3L);
    assertThat(result.getTodayDrainageTotal()).isEqualTo(128.5D);
}

@Test
void realtimeEventsMergesWarningsDeviceStatusAndControlCommands() {
    when(warningRecordMapper.selectRecentEvents(any())).thenReturn(List.of(warningEvent()));
    when(statusLogMapper.selectRecentEvents(any())).thenReturn(List.of(statusEvent()));
    when(controlCommandMapper.selectRecentEvents(any())).thenReturn(List.of(controlEvent()));

    List<GisDashboardRealtimeEventVo> result = service.realtimeEvents(new GisDashboardQueryBo());

    assertThat(result).hasSize(3);
    assertThat(result).extracting(GisDashboardRealtimeEventVo::getEventType)
        .contains("WARNING", "DEVICE_STATUS", "CONTROL_COMMAND");
}
```

- [x] ✅ **Step 2: Implement dashboard query and VO fields**

`GisDashboardQueryBo`:

```java
private LocalDateTime beginTime;
private LocalDateTime endTime;
private Long deptId;
private Long enterpriseId;
private String warningLevel;
private String deviceType;
```

`GisDashboardSummaryVo`:

```java
private Long deviceTotal;
private Long deviceOnline;
private Double deviceOnlineRate;
private Long deviceAbnormal;
private Long warningTotal;
private Long warningToday;
private Long warningUnhandled;
private Double todayDrainageTotal;
private Long todayExceededCount;
private Double emergencyPoolAvailableCapacity;
```

- [x] ✅ **Step 3: Implement dashboard service**

Rate calculation:

```java
private double rate(long numerator, long denominator) {
    if (denominator == 0) {
        return 0D;
    }
    return BigDecimal.valueOf(numerator * 100D / denominator)
        .setScale(2, RoundingMode.HALF_UP)
        .doubleValue();
}
```

Empty query results return empty lists, not `null`.

- [x] ✅ **Step 4: Add dashboard controller routes**

```java
@SaCheckPermission("gis:dashboard:query")
@GetMapping("/summary")
public R<GisDashboardSummaryVo> summary(GisDashboardQueryBo bo)

@SaCheckPermission("gis:dashboard:query")
@GetMapping("/warning-level")
public R<List<GisDashboardChartItemVo>> warningLevel(GisDashboardQueryBo bo)

@SaCheckPermission("gis:dashboard:query")
@GetMapping("/realtime-events")
public R<List<GisDashboardRealtimeEventVo>> realtimeEvents(GisDashboardQueryBo bo)
```

Add the other dashboard routes with the same permission: `map-status`、`warning-trend`、`device-status`、`drainage-rank`.

- [x] ✅ **Step 5: Run Task 7 tests**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisDashboardServiceImplTest,GisPhase3ControllerPolicyTest \
-Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [x] ✅ **Step 6: Commit Task 7**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDashboardServiceImplTest.java
git commit -m "feat: 新增GIS监测汇总接口"
```

---

### Task 8: 最终验证和文档复盘

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: completed code and test output from Tasks 1-7.
- Produces: final verification record and implementation notes.

- [x] ✅ **Step 1: Run phase3 target tests**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisPhase3SqlPolicyTest,GisPhase3EnumPolicyTest,GisPhase3ControllerPolicyTest,GisDeviceConfigServiceImplTest,GisMonitorDataWriteServiceImplTest,GisDeviceStatusServiceImplTest,GisWarningServiceImplTest,GisVideoControlServiceImplTest,GisDashboardServiceImplTest \
-Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [x] ✅ **Step 2: Run main compile**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: BUILD SUCCESS.

- [x] ✅ **Step 3: Run static checks**

```bash
rg -n "decimal\\(" script/sql/gis.sql script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql
rg -n "临时实现|以后再做|未明确" ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis docs/superpowers/plans/2026-07-15-gis-phase3-monitoring-foundation.md
git diff --check
```

Expected:

```text
decimal search: only existing gis_layer_config.opacity, not a Phase 3 table
temporary-marker search: no production-code matches; the plan command itself may match
git diff --check: no output
```

- [x] ✅ **Step 4: Update documentation**

In `docs/superpowers/GIS-DESIGN-CHANGES.md`, update `GIS-CHANGE-0066` from `🔄 处理中` to `✅ 已处理` and include final commit hashes and test summary.

In `docs/superpowers/gis-phase3/README.md`, update:

```text
总体状态：后端 ✅ 已完成，验收 ✅ 通过
任务台账：Tasks 1-7 对应状态 ✅ 已完成
验收记录：写入最终 Maven 命令和通过测试数量
```

In `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`, append:

```md
## 2026-07-15 GIS三期无设备阶段业务底座

**现象**：真实设备未到场时，监测汇总、预警和控制业务仍需要先开发和演示。

**根因**：协议接入和业务逻辑是两个边界；如果等设备到场后再建业务表，会推迟预警、看板和处置闭环开发。

**解决方案**：先实现业务表、统一监测写入服务、手工/模拟数据入口、预警规则和汇总接口；真实协议适配器后续只调用统一写入服务。

**相关文件**：`GisMonitorDataWriteServiceImpl`、`GisWarningEvaluateServiceImpl`、`GisDashboardServiceImpl`、`script/sql/gis.sql`。
```

- [x] ✅ **Step 5: Commit Task 8**

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase3/README.md \
  docs/superpowers/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md
git commit -m "docs: 收口GIS三期监测底座实现"
```

---

## Final Verification

Run after all tasks:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisPhase3SqlPolicyTest,GisPhase3EnumPolicyTest,GisPhase3ControllerPolicyTest,GisDeviceConfigServiceImplTest,GisMonitorDataWriteServiceImplTest,GisDeviceStatusServiceImplTest,GisWarningServiceImplTest,GisVideoControlServiceImplTest,GisDashboardServiceImplTest \
-Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test

JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile

git diff --check
```

Expected:

```text
Phase3 target tests: PASS
Compile: BUILD SUCCESS
git diff --check: no output
```

## Self-Review

- Spec coverage: covered SQL/data model, enums, CRUD configuration, unified monitor write, device status logs, warning lifecycle, notification logs, video channel, control command records, dashboard summary, tests, and documentation.
- Scope boundary: real protocol connections, real video platform calls, real remote command dispatch, big-screen frontend, and true GIS map frontend are excluded as specified.
- Red-flag scan: plan avoids undefined future steps; planned-but-not-started work is represented by concrete tasks and commands.
- Type consistency: shared service names are `IGisMonitorDataWriteService`、`IGisWarningEvaluateService`、`IGisDashboardService`; route names match the design document and controller policy tests.
