# GIS SCJ-RTU01 HTTP Adapter Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 SCJ-RTU01 固定 `/data/upload` HTTP JSON 设备接入入口，并将设备上报数据写入 GIS 三期统一监测数据链路。

**Architecture:** 新增一个免登录控制器负责固定设备回调路径，控制器只接收原始 JSON 并返回设备协议 ACK。新增协议适配服务解析 `ST/TT/SERIAL` 与传感器字段，通过 `gis_monitor_device.device_code` 找设备，通过 `gis_device_metric_config.source_field` 映射指标，逐项调用 `IGisMonitorDataWriteService.write(...)`。未知设备、无指标配置和部分指标写入失败不阻断 ACK，解析失败信息写入 `gis_device_raw_data` 便于联调排查。

**Tech Stack:** Java 25、Spring Boot、Sa-Token `@SaIgnore`、MyBatis-Plus、RuoYi-Plus、Jackson/JsonUtils、JUnit 5、Mockito、AssertJ、Maven。

## Global Constraints

- GIS 后端代码必须位于 `ruoyi-modules/ruoyi-gis`。
- 真实设备协议适配器必须调用 `IGisMonitorDataWriteService`，不得直接写历史数据、最新数据和预警记录。
- 固定设备 URL 为 `POST /data/upload`，不能改成后台管理接口路径。
- 设备响应必须是普通 JSON 对象，不使用系统 `R<T>` 包装。
- 响应字段必须包含 `ST`、`TM`、`MARK`、`SERIAL`，`MARK` 固定为 `1`，`TM` 格式为 `yyyy-MM-dd HH:mm:ss`。
- `ST` 映射 `gis_monitor_device.device_code`。
- 指标字段映射优先复用 `gis_device_metric_config.source_field`。
- 未知设备、无指标配置和部分指标失败仍尽量 ACK，避免设备反复重发。
- 不新增独立 SCJ 业务表。
- 不新增前端页面。
- 不修改真实 GIS 一张图、Mars3D/Cesium 或地图弹窗前端代码。
- 所有新增类、字段和方法必须使用中文 JavaDoc，并标注 `@author Liu Hao`。
- JDK 使用 `/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home`。

---

## Scope Check

本计划只覆盖 SCJ-RTU01 HTTP JSON 设备上报适配层。它依赖已完成的三期监测设备、指标配置、原始数据和统一写入服务，不包含前端、设备自动注册、TCP 监听、MQTT、Modbus、视频或远程控制。

## File Structure

- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDeviceMapper.java`
  - 新增 `selectByDeviceCode(String deviceCode)` 默认方法。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceMetricConfigMapper.java`
  - 新增 `selectEnabledByDeviceType(String deviceType)` 默认方法。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisScjRtu01UploadService.java`
  - 定义 SCJ-RTU01 上传处理入口。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisScjRtu01UploadServiceImpl.java`
  - 解析原始 JSON、查设备、查指标、调用统一写入服务、保存失败原始数据、构建 ACK。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisScjRtu01DataUploadController.java`
  - 暴露固定 `POST /data/upload`，使用 `@SaIgnore`，返回普通 JSON。
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisScjRtu01UploadServiceImplTest.java`
  - 覆盖协议解析、指标映射、ACK 和异常容忍。
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`
  - 增加 `/data/upload` 控制器契约：`@SaIgnore`、`@PostMapping`、返回非 `R<T>`。
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
  - 实现完成后把 `GIS-CHANGE-0082` 标记为已处理。
- Modify: `docs/superpowers/gis-phase3/README.md`
  - 实现完成后更新任务台账和验收记录。
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
  - 记录 SCJ 设备 ACK 与业务写入解耦注意事项。
- Modify: `.codex/skills/gis/SKILL.md`
  - 更新当前进度和已知问题。

### Task 1: Mapper 查询能力和控制器契约

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDeviceMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceMetricConfigMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`

**Interfaces:**
- Consumes:
  - `GisMonitorDeviceMapper.selectVoOne(LambdaQueryWrapper<GisMonitorDevice>)`
  - `GisDeviceMetricConfigMapper.selectVoList(LambdaQueryWrapper<GisDeviceMetricConfig>)`
- Produces:
  - `GisMonitorDeviceVo selectByDeviceCode(String deviceCode)`
  - `List<GisDeviceMetricConfigVo> selectEnabledByDeviceType(String deviceType)`
  - Controller policy assertion for `GisScjRtu01DataUploadController.upload(String rawContent)`

- [x] **Step 1: Write the failing controller policy test**

Add imports to `GisPhase3ControllerPolicyTest`:

```java
import cn.dev33.satoken.annotation.SaIgnore;
import org.dromara.gis.controller.GisScjRtu01DataUploadController;
import java.util.Map;
```

Add this test method:

```java
    /**
     * SCJ-RTU01设备上传控制器暴露固定免登录路由。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void scjRtu01UploadControllerExposesFixedPublicRoute() throws Exception {
        assertThat(GisScjRtu01DataUploadController.class.getAnnotation(RequestMapping.class).value()).containsExactly("/data");

        Method upload = GisScjRtu01DataUploadController.class.getDeclaredMethod("upload", String.class);
        assertThat(upload.getAnnotation(PostMapping.class).value()).containsExactly("/upload");
        assertThat(upload.getAnnotation(SaIgnore.class)).isNotNull();
        assertThat(upload.getReturnType()).isEqualTo(Map.class);
    }
```

- [x] **Step 2: Run the policy test and verify it fails**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisPhase3ControllerPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `GisScjRtu01DataUploadController` does not exist.

- [x] **Step 3: Add mapper helper methods**

In `GisMonitorDeviceMapper`, add this default method after `existsByDeviceCode`:

```java
    /**
     * 按设备编号查询监测设备。
     *
     * @param deviceCode 设备编号
     * @return 监测设备
     */
    default GisMonitorDeviceVo selectByDeviceCode(String deviceCode) {
        return selectVoOne(Wrappers.lambdaQuery(GisMonitorDevice.class)
            .eq(GisMonitorDevice::getDeviceCode, deviceCode));
    }
```

In `GisDeviceMetricConfigMapper`, add imports if needed:

```java
import java.util.List;
```

Add this default method after `selectEnabledByDeviceTypeAndMetricCode`:

```java
    /**
     * 查询指定设备类型下启用的指标配置。
     *
     * @param deviceType 设备类型
     * @return 指标配置列表
     */
    default List<GisDeviceMetricConfigVo> selectEnabledByDeviceType(String deviceType) {
        return selectVoList(Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .eq(GisDeviceMetricConfig::getDeviceType, deviceType)
            .eq(GisDeviceMetricConfig::getStatus, "0")
            .orderByAsc(GisDeviceMetricConfig::getDisplayOrder)
            .orderByAsc(GisDeviceMetricConfig::getMetricConfigId));
    }
```

- [x] **Step 4: Run compile and verify mapper changes**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: SUCCESS for main code compilation.

### Task 2: SCJ-RTU01 upload service

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisScjRtu01UploadService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisScjRtu01UploadServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisScjRtu01UploadServiceImplTest.java`

**Interfaces:**
- Consumes:
  - `GisMonitorDeviceMapper.selectByDeviceCode(String deviceCode)`
  - `GisDeviceMetricConfigMapper.selectEnabledByDeviceType(String deviceType)`
  - `IGisMonitorDataWriteService.write(GisMonitorDataWriteBo bo)`
  - `GisDeviceRawDataMapper.insert(GisDeviceRawData rawData)`
- Produces:
  - `Map<String, Object> handleUpload(String rawContent)`

- [x] **Step 1: Write the failing service test**

Create `GisScjRtu01UploadServiceImplTest` with these test cases:

```java
package org.dromara.gis.service.impl;

import cn.hutool.core.lang.Dict;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * SCJ-RTU01设备上传服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisScjRtu01UploadServiceImplTest.TestConfig.class)
class GisScjRtu01UploadServiceImplTest {

    private static final String RAW = """
        {"ST":"1234567890","FUN":"33H","TT":"2022-03-12 18:15:00","TM":"2022-03-12 18:15:35","VER":1.0,"MARK":0,"SERIAL":1,"TYPE":"48H","Q":2.345789,"PH":7.01}
        """;

    @jakarta.annotation.Resource
    private GisMonitorDeviceMapper monitorDeviceMapper;

    @jakarta.annotation.Resource
    private GisDeviceMetricConfigMapper metricConfigMapper;

    @jakarta.annotation.Resource
    private GisDeviceRawDataMapper rawDataMapper;

    @jakarta.annotation.Resource
    private IGisMonitorDataWriteService monitorDataWriteService;

    @jakarta.annotation.Resource
    private GisScjRtu01UploadServiceImpl service;

    /** 重置Mock。 */
    @BeforeEach
    void resetMock() {
        reset(monitorDeviceMapper, metricConfigMapper, rawDataMapper, monitorDataWriteService);
    }

    /** 正常上传按sourceField映射多个指标并返回ACK。 */
    @Test
    void handleUploadWritesConfiguredMetricsAndReturnsAck() {
        when(monitorDeviceMapper.selectByDeviceCode("1234567890")).thenReturn(device());
        when(metricConfigMapper.selectEnabledByDeviceType("FLOW")).thenReturn(List.of(metric("FLOW", "总瞬时流量", "Q", "m3/s"), metric("PH", "pH", "PH", null)));
        when(monitorDataWriteService.write(ArgumentMatchers.any())).thenReturn(new GisMonitorDataHistoryVo());

        Map<String, Object> ack = service.handleUpload(RAW);

        assertThat(ack).containsEntry("ST", "1234567890").containsEntry("MARK", 1).containsEntry("SERIAL", 1);
        assertThat(String.valueOf(ack.get("TM"))).matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}");
        ArgumentCaptor<GisMonitorDataWriteBo> captor = ArgumentCaptor.forClass(GisMonitorDataWriteBo.class);
        verify(monitorDataWriteService, org.mockito.Mockito.times(2)).write(captor.capture());
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getMetricCode).containsExactly("FLOW", "PH");
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getMetricValue).containsExactly("2.345789", "7.01");
        assertThat(captor.getAllValues().getFirst().getCollectTime()).hasToString("2022-03-12T18:15");
        assertThat(captor.getAllValues().getFirst().getSourceType()).isEqualTo("HTTP");
    }

    /** 未知设备仍返回ACK并记录失败原始数据。 */
    @Test
    void handleUploadReturnsAckAndStoresFailedRawWhenDeviceUnknown() {
        when(monitorDeviceMapper.selectByDeviceCode("1234567890")).thenReturn(null);

        Map<String, Object> ack = service.handleUpload(RAW);

        assertThat(ack).containsEntry("ST", "1234567890").containsEntry("MARK", 1).containsEntry("SERIAL", 1);
        verify(monitorDataWriteService, never()).write(ArgumentMatchers.any());
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            raw.getDeviceId() == null
                && "HTTP".equals(raw.getProtocolType())
                && "FAILED".equals(raw.getParseStatus())
                && raw.getErrorMessage().contains("设备不存在")
        ));
    }

    /** 单个指标写入失败不影响其他指标和ACK。 */
    @Test
    void handleUploadKeepsAckWhenOneMetricFails() {
        when(monitorDeviceMapper.selectByDeviceCode("1234567890")).thenReturn(device());
        when(metricConfigMapper.selectEnabledByDeviceType("FLOW")).thenReturn(List.of(metric("FLOW", "总瞬时流量", "Q", "m3/s"), metric("PH", "pH", "PH", null)));
        when(monitorDataWriteService.write(ArgumentMatchers.argThat(bo -> "FLOW".equals(bo.getMetricCode()))))
            .thenThrow(new ServiceException("监测数据重复"));
        when(monitorDataWriteService.write(ArgumentMatchers.argThat(bo -> "PH".equals(bo.getMetricCode()))))
            .thenReturn(new GisMonitorDataHistoryVo());

        Map<String, Object> ack = service.handleUpload(RAW);

        assertThat(ack).containsEntry("MARK", 1);
        verify(monitorDataWriteService, org.mockito.Mockito.times(2)).write(ArgumentMatchers.any());
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "PARTIAL_SUCCESS".equals(raw.getParseStatus())
                && raw.getErrorMessage().contains("FLOW")
        ));
    }

    /** 无指标配置时返回ACK并记录失败原始数据。 */
    @Test
    void handleUploadReturnsAckWhenNoMetricConfigured() {
        when(monitorDeviceMapper.selectByDeviceCode("1234567890")).thenReturn(device());
        when(metricConfigMapper.selectEnabledByDeviceType("FLOW")).thenReturn(List.of());

        Map<String, Object> ack = service.handleUpload(RAW);

        assertThat(ack).containsEntry("MARK", 1);
        verify(monitorDataWriteService, never()).write(ArgumentMatchers.any());
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "FAILED".equals(raw.getParseStatus())
                && raw.getErrorMessage().contains("未匹配到可写入指标")
        ));
    }

    /** 非法JSON返回保底响应并记录失败原始数据。 */
    @Test
    void handleUploadReturnsFallbackAckForInvalidJson() {
        Map<String, Object> ack = service.handleUpload("{invalid");

        assertThat(ack).containsEntry("MARK", 1);
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "FAILED".equals(raw.getParseStatus())
                && raw.getErrorMessage().contains("JSON解析失败")
        ));
    }

    private GisMonitorDeviceVo device() {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(10L);
        device.setDeviceCode("1234567890");
        device.setDeviceType("FLOW");
        device.setProtocolType("HTTP");
        device.setStatus("0");
        return device;
    }

    private GisDeviceMetricConfigVo metric(String code, String name, String sourceField, String unit) {
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setMetricCode(code);
        metric.setMetricName(name);
        metric.setSourceField(sourceField);
        metric.setUnit(unit);
        return metric;
    }

    /** 测试配置。 */
    @Configuration
    static class TestConfig {

        @Bean
        GisMonitorDeviceMapper monitorDeviceMapper() {
            return mock(GisMonitorDeviceMapper.class);
        }

        @Bean
        GisDeviceMetricConfigMapper metricConfigMapper() {
            return mock(GisDeviceMetricConfigMapper.class);
        }

        @Bean
        GisDeviceRawDataMapper rawDataMapper() {
            return mock(GisDeviceRawDataMapper.class);
        }

        @Bean
        IGisMonitorDataWriteService monitorDataWriteService() {
            return mock(IGisMonitorDataWriteService.class);
        }

        @Bean
        GisScjRtu01UploadServiceImpl service(
            GisMonitorDeviceMapper monitorDeviceMapper,
            GisDeviceMetricConfigMapper metricConfigMapper,
            GisDeviceRawDataMapper rawDataMapper,
            IGisMonitorDataWriteService monitorDataWriteService
        ) {
            return new GisScjRtu01UploadServiceImpl(
                monitorDeviceMapper,
                metricConfigMapper,
                rawDataMapper,
                monitorDataWriteService
            );
        }

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }
    }
}
```

- [x] **Step 2: Run the service test and verify it fails**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisScjRtu01UploadServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `IGisScjRtu01UploadService` and `GisScjRtu01UploadServiceImpl` do not exist.

- [x] **Step 3: Create the service interface**

Create `IGisScjRtu01UploadService.java`:

```java
package org.dromara.gis.service;

import java.util.Map;

/**
 * SCJ-RTU01设备上传Service接口。
 *
 * @author Liu Hao
 */
public interface IGisScjRtu01UploadService {

    /**
     * 处理设备上传原始JSON并返回设备协议响应。
     *
     * @param rawContent 原始JSON内容
     * @return 设备协议响应
     */
    Map<String, Object> handleUpload(String rawContent);
}
```

- [x] **Step 4: Create the service implementation**

Create `GisScjRtu01UploadServiceImpl.java`:

```java
package org.dromara.gis.service.impl;

import cn.hutool.core.lang.Dict;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisMonitorDataSourceTypeEnum;
import org.dromara.gis.enums.GisRawDataParseStatusEnum;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.IGisScjRtu01UploadService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * SCJ-RTU01设备上传Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class GisScjRtu01UploadServiceImpl implements IGisScjRtu01UploadService {

    private static final DateTimeFormatter DEVICE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisDeviceMetricConfigMapper metricConfigMapper;
    private final GisDeviceRawDataMapper rawDataMapper;
    private final IGisMonitorDataWriteService monitorDataWriteService;

    @Override
    public Map<String, Object> handleUpload(String rawContent) {
        Dict payload = parsePayload(rawContent);
        Map<String, Object> ack = buildAck(payload);
        if (payload == null) {
            saveFailedRaw(null, rawContent, "JSON解析失败");
            return ack;
        }
        String stationCode = valueAsText(payload.get("ST"));
        if (StringUtils.isBlank(stationCode)) {
            saveFailedRaw(null, rawContent, "ST不能为空");
            return ack;
        }
        GisMonitorDeviceVo device = monitorDeviceMapper.selectByDeviceCode(stationCode);
        if (device == null) {
            saveFailedRaw(null, rawContent, "设备不存在：" + stationCode);
            return ack;
        }
        writeConfiguredMetrics(device, payload, rawContent);
        return ack;
    }

    /**
     * 解析设备上传JSON。
     *
     * @param rawContent 原始JSON内容
     * @return 解析后的字段
     */
    private Dict parsePayload(String rawContent) {
        try {
            Dict parsed = JsonUtils.parseMap(rawContent);
            if (parsed == null) {
                return null;
            }
            Dict upper = Dict.create();
            parsed.forEach((key, value) -> upper.set(String.valueOf(key).toUpperCase(Locale.ROOT), value));
            return upper;
        } catch (RuntimeException e) {
            log.warn("SCJ-RTU01设备上传JSON解析失败", e);
            return null;
        }
    }

    /**
     * 构建设备协议响应。
     *
     * @param payload 设备上传字段
     * @return 协议响应
     */
    private Map<String, Object> buildAck(Dict payload) {
        Map<String, Object> ack = new LinkedHashMap<>();
        ack.put("ST", payload == null ? null : valueAsText(payload.get("ST")));
        ack.put("TM", LocalDateTime.now().format(DEVICE_TIME_FORMATTER));
        ack.put("MARK", 1);
        ack.put("SERIAL", payload == null ? null : payload.get("SERIAL"));
        return ack;
    }

    /**
     * 写入已配置的监测指标。
     *
     * @param device 监测设备
     * @param payload 设备上传字段
     * @param rawContent 原始JSON内容
     */
    private void writeConfiguredMetrics(GisMonitorDeviceVo device, Dict payload, String rawContent) {
        List<GisDeviceMetricConfigVo> metrics = metricConfigMapper.selectEnabledByDeviceType(device.getDeviceType());
        Map<String, GisDeviceMetricConfigVo> metricMap = metrics.stream()
            .filter(metric -> StringUtils.isNotBlank(metric.getSourceField()))
            .collect(Collectors.toMap(
                metric -> metric.getSourceField().toUpperCase(Locale.ROOT),
                metric -> metric,
                (left, right) -> left,
                LinkedHashMap::new
            ));
        LocalDateTime collectTime = parseCollectTime(payload);
        List<String> failures = new ArrayList<>();
        int successCount = 0;
        for (Map.Entry<String, GisDeviceMetricConfigVo> entry : metricMap.entrySet()) {
            Object value = payload.get(entry.getKey());
            if (value == null || StringUtils.isBlank(valueAsText(value))) {
                continue;
            }
            try {
                monitorDataWriteService.write(buildWriteBo(device, entry.getValue(), value, collectTime, rawContent, payload));
                successCount++;
            } catch (ServiceException e) {
                failures.add(entry.getValue().getMetricCode() + ":" + e.getMessage());
            } catch (RuntimeException e) {
                failures.add(entry.getValue().getMetricCode() + ":" + e.getClass().getSimpleName());
            }
        }
        recordWriteOutcome(device, rawContent, successCount, failures);
    }

    /**
     * 构建统一监测写入对象。
     *
     * @param device 监测设备
     * @param metric 指标配置
     * @param value 原始指标值
     * @param collectTime 采集时间
     * @param rawContent 原始JSON内容
     * @param payload 设备上传字段
     * @return 监测写入对象
     */
    private GisMonitorDataWriteBo buildWriteBo(
        GisMonitorDeviceVo device,
        GisDeviceMetricConfigVo metric,
        Object value,
        LocalDateTime collectTime,
        String rawContent,
        Dict payload
    ) {
        GisMonitorDataWriteBo bo = new GisMonitorDataWriteBo();
        bo.setDeviceId(device.getDeviceId());
        bo.setMetricCode(metric.getMetricCode());
        bo.setMetricName(metric.getMetricName());
        bo.setMetricValue(valueAsText(value));
        bo.setMetricUnit(metric.getUnit());
        bo.setCollectTime(collectTime);
        bo.setSourceType(GisMonitorDataSourceTypeEnum.HTTP.getCode());
        bo.setRawContent(rawContent);
        bo.setRemark("SCJ-RTU01上传，SERIAL=" + valueAsText(payload.get("SERIAL")));
        return bo;
    }

    /**
     * 解析采集时间。
     *
     * @param payload 设备上传字段
     * @return 采集时间
     */
    private LocalDateTime parseCollectTime(Dict payload) {
        String collectTime = valueAsText(payload.get("TT"));
        if (StringUtils.isBlank(collectTime)) {
            return LocalDateTime.now();
        }
        try {
            return LocalDateTime.parse(collectTime, DEVICE_TIME_FORMATTER);
        } catch (DateTimeParseException e) {
            log.warn("SCJ-RTU01设备采集时间格式错误：{}", collectTime);
            return LocalDateTime.now();
        }
    }

    /**
     * 记录写入结果。
     *
     * @param device 监测设备
     * @param rawContent 原始JSON内容
     * @param successCount 成功数量
     * @param failures 失败原因
     */
    private void recordWriteOutcome(GisMonitorDeviceVo device, String rawContent, int successCount, List<String> failures) {
        if (successCount == 0 && failures.isEmpty()) {
            saveRaw(device, rawContent, GisRawDataParseStatusEnum.FAILED.getCode(), "未匹配到可写入指标");
            return;
        }
        if (!failures.isEmpty()) {
            saveRaw(device, rawContent, GisRawDataParseStatusEnum.PARTIAL_SUCCESS.getCode(), String.join("；", failures));
        }
    }

    /**
     * 保存失败原始数据。
     *
     * @param device 监测设备
     * @param rawContent 原始JSON内容
     * @param errorMessage 错误信息
     */
    private void saveFailedRaw(GisMonitorDeviceVo device, String rawContent, String errorMessage) {
        saveRaw(device, rawContent, GisRawDataParseStatusEnum.FAILED.getCode(), errorMessage);
    }

    /**
     * 保存原始数据解析记录。
     *
     * @param device 监测设备
     * @param rawContent 原始JSON内容
     * @param parseStatus 解析状态
     * @param errorMessage 错误信息
     */
    private void saveRaw(GisMonitorDeviceVo device, String rawContent, String parseStatus, String errorMessage) {
        GisDeviceRawData raw = new GisDeviceRawData();
        raw.setDeviceId(Optional.ofNullable(device).map(GisMonitorDeviceVo::getDeviceId).orElse(null));
        raw.setProtocolType("HTTP");
        raw.setRawContent(rawContent);
        raw.setReceiveTime(LocalDateTime.now());
        raw.setParseStatus(parseStatus);
        raw.setErrorMessage(StringUtils.substring(errorMessage, 0, 2000));
        rawDataMapper.insert(raw);
    }

    /**
     * 将字段值转为字符串。
     *
     * @param value 字段值
     * @return 字符串
     */
    private String valueAsText(Object value) {
        return Objects.toString(value, null);
    }
}
```

- [x] **Step 5: Run the service test and verify it passes**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisScjRtu01UploadServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS, 5 tests.

### Task 3: Fixed `/data/upload` controller

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisScjRtu01DataUploadController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`

**Interfaces:**
- Consumes:
  - `IGisScjRtu01UploadService.handleUpload(String rawContent): Map<String, Object>`
- Produces:
  - `POST /data/upload`
  - `Map<String, Object> upload(String rawContent)`

- [x] **Step 1: Create the controller**

Create `GisScjRtu01DataUploadController.java`:

```java
package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import lombok.RequiredArgsConstructor;
import org.dromara.gis.service.IGisScjRtu01UploadService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * SCJ-RTU01设备数据上传控制器。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/data")
public class GisScjRtu01DataUploadController {

    private final IGisScjRtu01UploadService uploadService;

    /**
     * 接收SCJ-RTU01设备上传数据。
     *
     * @param rawContent 原始JSON内容
     * @return 设备协议响应
     */
    @SaIgnore
    @PostMapping("/upload")
    public Map<String, Object> upload(@RequestBody String rawContent) {
        return uploadService.handleUpload(rawContent);
    }
}
```

- [x] **Step 2: Run the controller policy test and verify it passes**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisPhase3ControllerPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS, including `scjRtu01UploadControllerExposesFixedPublicRoute`.

### Task 4: Documentation and final verification

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes:
  - Task 1-3 verified implementation.
- Produces:
  - Updated GIS change log, phase 3 ledger, pitfalls, and skill memory.

- [x] **Step 1: Update GIS design change status**

In `docs/superpowers/GIS-DESIGN-CHANGES.md`, change `GIS-CHANGE-0082` status from `🔄 处理中` to `✅ 已处理` and update result text to include:

```md
已新增 `POST /data/upload` 免登录设备上传入口、SCJ-RTU01 JSON 解析服务、设备编号匹配、指标 `source_field` 映射和统一监测写入调用；未知设备、无指标配置和部分指标失败均返回协议 ACK，并记录原始解析失败或部分成功原因。
```

- [x] **Step 2: Update phase 3 ledger**

In `docs/superpowers/gis-phase3/README.md`:

- Change `真实设备接入` overall status to `✅ 已完成`.
- Change task `SCJ-RTU01 HTTP 适配器实现` status to `✅ 已完成`.
- Fill verification record with the target test command from Step 4.
- Change `GIS-P3-Q005` status to `✅ 已确认`.

- [x] **Step 3: Append integration pitfall**

Append this entry to `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`:

```md
## SCJ-RTU01设备上传不能用业务异常阻断ACK

**现象**：SCJ-RTU01 上传数据时，如果后端因未知设备、缺少指标配置或单个指标重复数据直接返回业务失败，设备会按通信失败或响应错误处理并触发重发。

**根因**：设备文档要求服务器尽快返回 `ST/TM/MARK/SERIAL`，且设备存在重试和缓存补发机制；协议 ACK 表示服务器已收到报文，不应等同于所有指标成功入库。

**解决方案**：`/data/upload` 协议层优先返回普通 JSON ACK，业务解析结果通过 `gis_device_raw_data.parse_status/error_message` 和服务日志追踪；真正可写指标仍必须调用 `IGisMonitorDataWriteService`，不能直接写散表。

**相关文件**：`GisScjRtu01DataUploadController.java`、`GisScjRtu01UploadServiceImpl.java`、`GisDeviceRawDataMapper.java`
```

- [x] **Step 4: Update GIS skill memory**

In `.codex/skills/gis/SKILL.md`:

- Add current progress line:

```md
- 2026-07-20：SCJ-RTU01 真实设备 HTTP JSON 接入完成；新增固定 `/data/upload` 免登录入口，按 `ST` 匹配监测设备编号，按指标配置 `source_field` 映射传感器字段并调用统一监测写入服务；未知设备、无指标配置和部分指标失败仍返回 ACK，并记录原始解析状态。
```

- Add known issue line:

```md
- SCJ-RTU01 设备上传响应必须是普通 JSON ACK，不能返回系统 `R<T>` 包装；未知设备、无指标配置或部分指标失败不应阻断 ACK，否则设备会触发重发。现场配置必须保证 `gis_monitor_device.device_code = ST`，并维护 `gis_device_metric_config.source_field`。
```

- [x] **Step 5: Run full target tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests install

JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
-Dtest=GisScjRtu01UploadServiceImplTest,GisPhase3ControllerPolicyTest,GisMonitorDataWriteServiceImplTest \
-Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS. The output should report all selected tests passing.

- [x] **Step 6: Run main compile**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: SUCCESS for `ruoyi-gis` and required reactor modules.

- [x] **Step 7: Run static checks**

Run:

```bash
git diff --check
rg -n "临时|假数据" ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis docs/superpowers/specs/2026-07-20-gis-scj-rtu01-http-adapter-design.md docs/superpowers/plans/2026-07-20-gis-scj-rtu01-http-adapter.md
```

Expected: `git diff --check` has no output. The marker scan has no production-code temporary markers introduced by this work.

- [x] **Step 8: Review final diff**

Run:

```bash
git diff --stat
git diff -- ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisScjRtu01DataUploadController.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisScjRtu01UploadServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisScjRtu01UploadServiceImplTest.java
```

Expected: Diff only contains SCJ-RTU01 adapter, mapper helpers, target tests, and required GIS documentation updates.

- [x] **Step 9: Commit implementation**

Stage only SCJ-RTU01 related files and commit:

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDeviceMapper.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceMetricConfigMapper.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisScjRtu01UploadService.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisScjRtu01UploadServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisScjRtu01DataUploadController.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisScjRtu01UploadServiceImplTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java \
  docs/superpowers/GIS-DESIGN-CHANGES.md \
  docs/superpowers/gis-phase3/README.md \
  docs/superpowers/GIS-INTEGRATION-PITFALLS.md \
  .codex/skills/gis/SKILL.md
git commit -m "feat(gis): 接入SCJ-RTU01设备数据"
```

Expected: commit succeeds without staging unrelated pre-existing marker or relation response changes.

## Self-Review

- Spec coverage: `/data/upload`、ACK 普通 JSON、`ST` 匹配设备编号、`source_field` 指标映射、统一写入服务、未知设备 ACK、无前端和无独立表均有任务覆盖。
- Placeholder scan: 计划中没有未定义实现细节；阶段性 “Expected” 说明用于测试预期。
- Type consistency: 服务接口统一为 `Map<String, Object> handleUpload(String rawContent)`，控制器方法为 `Map<String, Object> upload(String rawContent)`，测试和实现签名一致。
