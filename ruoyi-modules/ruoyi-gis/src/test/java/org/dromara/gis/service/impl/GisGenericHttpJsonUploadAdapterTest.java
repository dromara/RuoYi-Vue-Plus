package org.dromara.gis.service.impl;

import cn.hutool.core.lang.Dict;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.http.GisHttpDeviceUploadContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 通用HTTP JSON设备上传适配器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisGenericHttpJsonUploadAdapterTest {

    private GisMonitorDeviceMapper monitorDeviceMapper;
    private GisDeviceMetricConfigMapper metricConfigMapper;
    private GisDeviceRawDataMapper rawDataMapper;
    private IGisMonitorDataWriteService monitorDataWriteService;
    private GisHttpDeviceAccessConfigResolver accessConfigResolver;
    private GisGenericHttpJsonUploadAdapter adapter;

    /**
     * 初始化测试对象。
     */
    @BeforeEach
    void setUp() {
        monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
        metricConfigMapper = mock(GisDeviceMetricConfigMapper.class);
        rawDataMapper = mock(GisDeviceRawDataMapper.class);
        monitorDataWriteService = mock(IGisMonitorDataWriteService.class);
        accessConfigResolver = mock(GisHttpDeviceAccessConfigResolver.class);
        adapter = new GisGenericHttpJsonUploadAdapter(
            monitorDeviceMapper,
            metricConfigMapper,
            rawDataMapper,
            monitorDataWriteService,
            accessConfigResolver
        );
        doAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(200L);
            return 1;
        }).when(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>any());
    }

    /**
     * 通用JSON按设备编号和sourceField写入多个指标。
     */
    @Test
    void handleWritesGenericJsonMetricsBySourceField() {
        GisHttpDeviceUploadContext context = context(Dict.create()
            .set("ST", "GEN-001")
            .set("TT", "2026-07-21 12:10:00")
            .set("FLOW", 1.23)
            .set("PH", 7.2)
            .set("SERIAL", 9));
        when(monitorDeviceMapper.selectByDeviceCode("GEN-001")).thenReturn(device());
        when(metricConfigMapper.selectEnabledByDeviceScope(
            ArgumentMatchers.any(GisMonitorDeviceVo.class),
            ArgumentMatchers.eq(300L)
        ))
            .thenReturn(List.of(metric("FLOW", "流量", "flow", "m3/s"), metric("PH", "pH", "ph", null)));
        when(monitorDataWriteService.write(ArgumentMatchers.any())).thenReturn(new GisMonitorDataHistoryVo());
        when(accessConfigResolver.resolveId("HTTP_GENERIC_JSON")).thenReturn(300L);

        assertThat(adapter.supports(context)).isTrue();
        Map<String, Object> ack = adapter.handle(context);

        assertThat(ack).containsEntry("ST", "GEN-001").containsEntry("MARK", 1).containsEntry("SERIAL", 9);
        ArgumentCaptor<GisMonitorDataWriteBo> captor = ArgumentCaptor.forClass(GisMonitorDataWriteBo.class);
        verify(monitorDataWriteService, org.mockito.Mockito.times(2)).write(captor.capture());
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getMetricCode).containsExactly("FLOW", "PH");
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getMetricValue).containsExactly("1.23", "7.2");
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getRawDataId).containsOnly(200L);
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getCollectTime)
            .containsOnly(LocalDateTime.parse("2026-07-21T12:10:00"));
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "HTTP".equals(raw.getProtocolType())
                && "SUCCESS".equals(raw.getParseStatus())
                && Long.valueOf(300L).equals(raw.getAccessConfigId())
                && raw.getReceiveTime().equals(LocalDateTime.parse("2026-07-21T12:10:00"))
        ));
    }

    /**
     * SCJ-RTU01报文也按通用HTTP JSON字段映射写入。
     */
    @Test
    void handleWritesScjPayloadByGenericHttpJsonAdapter() {
        GisHttpDeviceUploadContext context = context(Dict.create()
            .set("ST", "1234567890")
            .set("TT", "2022-03-12 18:15:00")
            .set("Q", 2.345789)
            .set("PH", 7.01)
            .set("SERIAL", 1));
        when(monitorDeviceMapper.selectByDeviceCode("1234567890")).thenReturn(device("1234567890", "FLOW"));
        when(metricConfigMapper.selectEnabledByDeviceScope(
            ArgumentMatchers.any(GisMonitorDeviceVo.class),
            ArgumentMatchers.eq(300L)
        ))
            .thenReturn(List.of(metric("FLOW", "总瞬时流量", "Q", "m3/s"), metric("PH", "pH", "PH", null)));
        when(monitorDataWriteService.write(ArgumentMatchers.any())).thenReturn(new GisMonitorDataHistoryVo());
        when(accessConfigResolver.resolveId("HTTP_GENERIC_JSON")).thenReturn(300L);

        assertThat(adapter.supports(context)).isTrue();
        Map<String, Object> ack = adapter.handle(context);

        assertThat(ack).containsEntry("ST", "1234567890").containsEntry("MARK", 1).containsEntry("SERIAL", 1);
        ArgumentCaptor<GisMonitorDataWriteBo> captor = ArgumentCaptor.forClass(GisMonitorDataWriteBo.class);
        verify(monitorDataWriteService, org.mockito.Mockito.times(2)).write(captor.capture());
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getMetricCode).containsExactly("FLOW", "PH");
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getMetricValue).containsExactly("2.345789", "7.01");
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getRawDataId).containsOnly(200L);
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getCollectTime)
            .containsOnly(LocalDateTime.parse("2022-03-12T18:15:00"));
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "HTTP".equals(raw.getProtocolType())
                && "SUCCESS".equals(raw.getParseStatus())
                && Long.valueOf(300L).equals(raw.getAccessConfigId())
                && raw.getReceiveTime().equals(LocalDateTime.parse("2022-03-12T18:15:00"))
        ));
    }

    /**
     * 通用JSON按品牌型号作用域选择更具体的sourceField映射。
     */
    @Test
    void handlePrefersBrandScopedMetricMappingWhenSourceFieldConflicts() {
        GisHttpDeviceUploadContext context = context(Dict.create()
            .set("ST", "BRAND-B-001")
            .set("TT", "2026-07-21 12:10:00")
            .set("BAT", 88)
            .set("POWER", 76)
            .set("SERIAL", 10));
        when(monitorDeviceMapper.selectByDeviceCode("BRAND-B-001"))
            .thenReturn(device("BRAND-B-001", "WATER_QUALITY", "B品牌", "B-100"));
        when(accessConfigResolver.resolveId("HTTP_GENERIC_JSON")).thenReturn(300L);
        when(metricConfigMapper.selectEnabledByDeviceScope(
            ArgumentMatchers.any(GisMonitorDeviceVo.class),
            ArgumentMatchers.eq(300L)
        )).thenReturn(List.of(
            metric("BATTERY_LEVEL", "电池电量", "BAT", "%"),
            metric("OTHER_METRIC", "其他指标", "BAT", null, null, "B品牌", null, null),
            metric("BATTERY_LEVEL", "电池电量", "POWER", "%", null, "B品牌", null, null)
        ));
        when(monitorDataWriteService.write(ArgumentMatchers.any())).thenReturn(new GisMonitorDataHistoryVo());

        Map<String, Object> ack = adapter.handle(context);

        assertThat(ack).containsEntry("ST", "BRAND-B-001").containsEntry("MARK", 1).containsEntry("SERIAL", 10);
        ArgumentCaptor<GisMonitorDataWriteBo> captor = ArgumentCaptor.forClass(GisMonitorDataWriteBo.class);
        verify(monitorDataWriteService, org.mockito.Mockito.times(2)).write(captor.capture());
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getMetricCode)
            .containsExactly("OTHER_METRIC", "BATTERY_LEVEL");
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getMetricValue)
            .containsExactly("88", "76");
    }

    /**
     * 通用JSON支持按点路径读取嵌套来源字段并统一为系统指标编码。
     */
    @Test
    void handleMapsNestedSourceFieldPathToStandardMetricCode() {
        GisHttpDeviceUploadContext context = context(Dict.create()
            .set("ST", "BRAND-B-002")
            .set("TT", "2026-07-21 12:10:00")
            .set("DATA", Map.of("A", 12.3))
            .set("SERIAL", 11));
        when(monitorDeviceMapper.selectByDeviceCode("BRAND-B-002"))
            .thenReturn(device("BRAND-B-002", "WATER_QUALITY", "B品牌", "B-100"));
        when(accessConfigResolver.resolveId("HTTP_GENERIC_JSON")).thenReturn(300L);
        when(metricConfigMapper.selectEnabledByDeviceScope(
            ArgumentMatchers.any(GisMonitorDeviceVo.class),
            ArgumentMatchers.eq(300L)
        )).thenReturn(List.of(
            metric("VT", "电压", "DATA.A", "V", null, "B品牌", null, null)
        ));
        when(monitorDataWriteService.write(ArgumentMatchers.any())).thenReturn(new GisMonitorDataHistoryVo());

        Map<String, Object> ack = adapter.handle(context);

        assertThat(ack).containsEntry("ST", "BRAND-B-002").containsEntry("MARK", 1).containsEntry("SERIAL", 11);
        ArgumentCaptor<GisMonitorDataWriteBo> captor = ArgumentCaptor.forClass(GisMonitorDataWriteBo.class);
        verify(monitorDataWriteService).write(captor.capture());
        assertThat(captor.getValue().getMetricCode()).isEqualTo("VT");
        assertThat(captor.getValue().getMetricValue()).isEqualTo("12.3");
    }

    /**
     * 通用JSON只支持ST作为设备编号字段。
     */
    @Test
    void onlySupportsStAsDeviceCodeField() {
        GisHttpDeviceUploadContext stContext = context(Dict.create()
            .set("ST", "BRAND-A-ST-001")
            .set("TT", "2026-07-21 12:05:00")
            .set("BAT", 86)
            .set("SERIAL", 12));
        GisHttpDeviceUploadContext snContext = context(Dict.create()
            .set("SN", "BRAND-B-SN-001")
            .set("TT", "2026-07-21 12:10:00")
            .set("BAT", 86)
            .set("SERIAL", 13));
        GisHttpDeviceUploadContext noContext = context(Dict.create()
            .set("NO", "BRAND-C-NO-001")
            .set("TT", "2026-07-21 12:15:00")
            .set("POWER", 91)
            .set("SERIAL", 14));
        GisHttpDeviceUploadContext deviceCodeContext = context(Dict.create()
            .set("DEVICECODE", "BRAND-D-CODE-001")
            .set("TT", "2026-07-21 12:20:00")
            .set("POWER", 91)
            .set("SERIAL", 15));

        assertThat(adapter.supports(stContext)).isTrue();
        assertThat(adapter.supports(snContext)).isFalse();
        assertThat(adapter.supports(noContext)).isFalse();
        assertThat(adapter.supports(deviceCodeContext)).isFalse();
    }

    /**
     * 通用JSON只支持TT作为采集时间字段，缺少TT时使用接收时间。
     */
    @Test
    void onlyUsesTtAsCollectTimeField() {
        GisHttpDeviceUploadContext context = context(Dict.create()
            .set("ST", "GEN-002")
            .set("COLLECTTIME", "2026-07-21 12:10:00")
            .set("FLOW", 1.23)
            .set("SERIAL", 16));
        when(monitorDeviceMapper.selectByDeviceCode("GEN-002")).thenReturn(device("GEN-002", "WATER_QUALITY"));
        when(metricConfigMapper.selectEnabledByDeviceScope(
            ArgumentMatchers.any(GisMonitorDeviceVo.class),
            ArgumentMatchers.eq(300L)
        )).thenReturn(List.of(metric("FLOW", "流量", "FLOW", "m3/s")));
        when(monitorDataWriteService.write(ArgumentMatchers.any())).thenReturn(new GisMonitorDataHistoryVo());
        when(accessConfigResolver.resolveId("HTTP_GENERIC_JSON")).thenReturn(300L);

        adapter.handle(context);

        ArgumentCaptor<GisMonitorDataWriteBo> captor = ArgumentCaptor.forClass(GisMonitorDataWriteBo.class);
        verify(monitorDataWriteService).write(captor.capture());
        assertThat(captor.getValue().getCollectTime()).isEqualTo(LocalDateTime.parse("2026-07-21T12:00:00"));
    }

    /**
     * 构造HTTP上传上下文。
     *
     * @param payload 上传字段
     * @return HTTP上传上下文
     */
    private GisHttpDeviceUploadContext context(Dict payload) {
        return new GisHttpDeviceUploadContext(
            "{\"deviceCode\":\"GEN-001\",\"flow\":1.23,\"ph\":7.2}",
            payload,
            LocalDateTime.parse("2026-07-21T12:00:00")
        );
    }

    /**
     * 构造监测设备。
     *
     * @return 监测设备
     */
    private GisMonitorDeviceVo device() {
        return device("GEN-001", "WATER_QUALITY");
    }

    /**
     * 构造监测设备。
     *
     * @param deviceCode 设备编号
     * @param deviceType 设备类型
     * @return 监测设备
     */
    private GisMonitorDeviceVo device(String deviceCode, String deviceType) {
        return device(deviceCode, deviceType, null, null);
    }

    /**
     * 构造监测设备。
     *
     * @param deviceCode 设备编号
     * @param deviceType 设备类型
     * @param deviceBrand 设备品牌
     * @param deviceModel 设备型号
     * @return 监测设备
     */
    private GisMonitorDeviceVo device(String deviceCode, String deviceType, String deviceBrand, String deviceModel) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(20L);
        device.setDeviceCode(deviceCode);
        device.setDeviceType(deviceType);
        device.setDeviceBrand(deviceBrand);
        device.setDeviceModel(deviceModel);
        device.setProtocolType("HTTP");
        device.setStatus("0");
        return device;
    }

    /**
     * 构造指标配置。
     *
     * @param code 指标编码
     * @param name 指标名称
     * @param sourceField 来源字段
     * @param unit 单位
     * @return 指标配置
     */
    private GisDeviceMetricConfigVo metric(String code, String name, String sourceField, String unit) {
        return metric(code, name, sourceField, unit, null, null, null, null);
    }

    /**
     * 构造指标配置。
     *
     * @param code 指标编码
     * @param name 指标名称
     * @param sourceField 来源字段
     * @param unit 单位
     * @param deviceId 设备ID
     * @param deviceBrand 设备品牌
     * @param deviceModel 设备型号
     * @param accessConfigId 接入配置ID
     * @return 指标配置
     */
    private GisDeviceMetricConfigVo metric(
        String code,
        String name,
        String sourceField,
        String unit,
        Long deviceId,
        String deviceBrand,
        String deviceModel,
        Long accessConfigId
    ) {
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setMetricCode(code);
        metric.setMetricName(name);
        metric.setSourceField(sourceField);
        metric.setUnit(unit);
        metric.setDeviceId(deviceId);
        metric.setDeviceBrand(deviceBrand);
        metric.setDeviceModel(deviceModel);
        metric.setAccessConfigId(accessConfigId);
        return metric;
    }
}
