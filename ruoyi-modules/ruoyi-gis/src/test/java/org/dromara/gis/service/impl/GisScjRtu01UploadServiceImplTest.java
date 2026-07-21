package org.dromara.gis.service.impl;

import cn.hutool.core.lang.Dict;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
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
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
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
    private GisHttpDeviceAccessConfigResolver accessConfigResolver;

    @jakarta.annotation.Resource
    private GisScjRtu01UploadServiceImpl service;

    /**
     * 重置Mock。
     */
    @BeforeEach
    void resetMock() {
        reset(monitorDeviceMapper, metricConfigMapper, rawDataMapper, monitorDataWriteService, accessConfigResolver);
        doAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        }).when(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>any());
    }

    /**
     * 正常上传按sourceField映射多个指标并返回ACK。
     */
    @Test
    void handleUploadWritesConfiguredMetricsAndReturnsAck() {
        when(monitorDeviceMapper.selectByDeviceCode("1234567890")).thenReturn(device());
        when(metricConfigMapper.selectEnabledByDeviceType("FLOW"))
            .thenReturn(List.of(metric("FLOW", "总瞬时流量", "Q", "m3/s"), metric("PH", "pH", "PH", null)));
        when(monitorDataWriteService.write(ArgumentMatchers.any())).thenReturn(new GisMonitorDataHistoryVo());
        when(accessConfigResolver.resolveId("SCJ_RTU01_HTTP")).thenReturn(301L);

        Map<String, Object> ack = service.handleUpload(RAW);

        assertThat(ack).containsEntry("ST", "1234567890").containsEntry("MARK", 1).containsEntry("SERIAL", 1);
        assertThat(String.valueOf(ack.get("TM"))).matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}");
        ArgumentCaptor<GisMonitorDataWriteBo> captor = ArgumentCaptor.forClass(GisMonitorDataWriteBo.class);
        verify(monitorDataWriteService, org.mockito.Mockito.times(2)).write(captor.capture());
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getMetricCode).containsExactly("FLOW", "PH");
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getMetricValue).containsExactly("2.345789", "7.01");
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getRawDataId).containsOnly(100L);
        assertThat(captor.getAllValues().getFirst().getCollectTime()).hasToString("2022-03-12T18:15");
        assertThat(captor.getAllValues().getFirst().getSourceType()).isEqualTo("HTTP");
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "HTTP".equals(raw.getProtocolType())
                && "SUCCESS".equals(raw.getParseStatus())
                && Long.valueOf(301L).equals(raw.getAccessConfigId())
                && raw.getRawContent().contains("\"ST\":\"1234567890\"")
        ));
    }

    /**
     * 未知设备仍返回ACK并记录失败原始数据。
     */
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

    /**
     * 单个指标写入失败不影响其他指标和ACK。
     */
    @Test
    void handleUploadKeepsAckWhenOneMetricFails() {
        when(monitorDeviceMapper.selectByDeviceCode("1234567890")).thenReturn(device());
        when(metricConfigMapper.selectEnabledByDeviceType("FLOW"))
            .thenReturn(List.of(metric("FLOW", "总瞬时流量", "Q", "m3/s"), metric("PH", "pH", "PH", null)));
        when(monitorDataWriteService.write(ArgumentMatchers.argThat(bo -> bo != null && "FLOW".equals(bo.getMetricCode()))))
            .thenThrow(new ServiceException("监测数据重复"));
        when(monitorDataWriteService.write(ArgumentMatchers.argThat(bo -> bo != null && "PH".equals(bo.getMetricCode()))))
            .thenReturn(new GisMonitorDataHistoryVo());

        Map<String, Object> ack = service.handleUpload(RAW);

        assertThat(ack).containsEntry("MARK", 1);
        verify(monitorDataWriteService, org.mockito.Mockito.times(2)).write(ArgumentMatchers.any());
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>any());
        verify(rawDataMapper).updateById(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "PARTIAL_SUCCESS".equals(raw.getParseStatus())
                && raw.getErrorMessage().contains("FLOW")
        ));
    }

    /**
     * 无指标配置时返回ACK并记录失败原始数据。
     */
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

    /**
     * 非法JSON返回保底响应并记录失败原始数据。
     */
    @Test
    void handleUploadReturnsFallbackAckForInvalidJson() {
        Map<String, Object> ack = service.handleUpload("{invalid");

        assertThat(ack).containsEntry("MARK", 1);
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "FAILED".equals(raw.getParseStatus())
                && raw.getErrorMessage().contains("JSON解析失败")
        ));
    }

    /**
     * 仅SCJ协议特征报文由SCJ适配器处理。
     */
    @Test
    void supportsOnlyScjProtocolPayload() {
        GisHttpDeviceUploadContext scj = context(Dict.create()
            .set("ST", "1234567890")
            .set("SERIAL", 1)
            .set("FUN", "33H")
            .set("TYPE", "48H"));
        GisHttpDeviceUploadContext generic = context(Dict.create()
            .set("DEVICECODE", "GEN-001")
            .set("SERIAL", 9));

        assertThat(service.supports(scj)).isTrue();
        assertThat(service.supports(generic)).isFalse();
    }

    /**
     * 构造监测设备。
     *
     * @return 监测设备
     */
    private GisMonitorDeviceVo device() {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(10L);
        device.setDeviceCode("1234567890");
        device.setDeviceType("FLOW");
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
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setMetricCode(code);
        metric.setMetricName(name);
        metric.setSourceField(sourceField);
        metric.setUnit(unit);
        return metric;
    }

    /**
     * 构造HTTP上传上下文。
     *
     * @param payload 上传字段
     * @return HTTP上传上下文
     */
    private GisHttpDeviceUploadContext context(Dict payload) {
        return new GisHttpDeviceUploadContext(RAW, payload, LocalDateTime.parse("2026-07-21T12:00:00"));
    }

    /**
     * 测试配置。
     */
    @Configuration
    static class TestConfig {

        /**
         * 监测设备Mapper。
         *
         * @return 监测设备Mapper
         */
        @Bean
        GisMonitorDeviceMapper monitorDeviceMapper() {
            return mock(GisMonitorDeviceMapper.class);
        }

        /**
         * 指标配置Mapper。
         *
         * @return 指标配置Mapper
         */
        @Bean
        GisDeviceMetricConfigMapper metricConfigMapper() {
            return mock(GisDeviceMetricConfigMapper.class);
        }

        /**
         * 原始数据Mapper。
         *
         * @return 原始数据Mapper
         */
        @Bean
        GisDeviceRawDataMapper rawDataMapper() {
            return mock(GisDeviceRawDataMapper.class);
        }

        /**
         * 监测数据统一写入服务。
         *
         * @return 监测数据统一写入服务
         */
        @Bean
        IGisMonitorDataWriteService monitorDataWriteService() {
            return mock(IGisMonitorDataWriteService.class);
        }

        /**
         * HTTP设备接入配置解析器。
         *
         * @return HTTP设备接入配置解析器
         */
        @Bean
        GisHttpDeviceAccessConfigResolver accessConfigResolver() {
            return mock(GisHttpDeviceAccessConfigResolver.class);
        }

        /**
         * SCJ-RTU01设备上传服务。
         *
         * @param monitorDeviceMapper 监测设备Mapper
         * @param metricConfigMapper 指标配置Mapper
         * @param rawDataMapper 原始数据Mapper
         * @param monitorDataWriteService 监测数据统一写入服务
         * @param accessConfigResolver HTTP设备接入配置解析器
         * @return SCJ-RTU01设备上传服务
         */
        @Bean
        GisScjRtu01UploadServiceImpl service(
            GisMonitorDeviceMapper monitorDeviceMapper,
            GisDeviceMetricConfigMapper metricConfigMapper,
            GisDeviceRawDataMapper rawDataMapper,
            IGisMonitorDataWriteService monitorDataWriteService,
            GisHttpDeviceAccessConfigResolver accessConfigResolver
        ) {
            return new GisScjRtu01UploadServiceImpl(
                monitorDeviceMapper,
                metricConfigMapper,
                rawDataMapper,
                monitorDataWriteService,
                accessConfigResolver
            );
        }

        /**
         * Spring工具。
         *
         * @return Spring工具
         */
        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }
    }
}
