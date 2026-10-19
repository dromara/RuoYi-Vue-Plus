package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaos;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.service.IGisWarningEvaluateService;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.service.support.GisMetricValueConvertService;
import org.dromara.gis.service.support.GisMonitorTargetResolveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS监测数据统一写入服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisMonitorDataWriteServiceImplTest.TestConfig.class)
class GisMonitorDataWriteServiceImplTest {

    private static final LocalDateTime COLLECT_TIME = LocalDateTime.of(2026, 7, 15, 9, 0);

    @Autowired
    private GisDeviceRawDataMapper rawDataMapper;

    @Autowired
    private GisMonitorDataLatestMapper latestMapper;

    @Autowired
    private GisMonitorDeviceMapper monitorDeviceMapper;

    @Autowired
    private GisDeviceAccessConfigMapper accessConfigMapper;

    @Autowired
    private GisDeviceMetricConfigMapper metricConfigMapper;

    @Autowired
    private IGisWarningEvaluateService warningEvaluateService;

    @Autowired
    private GisDeviceBindMapper deviceBindMapper;

    @Autowired
    private GisEnterpriseMapper enterpriseMapper;

    @Autowired
    private GisOutfallMapper outfallMapper;

    @Autowired
    private GisEmergencyPoolMapper emergencyPoolMapper;

    @Autowired
    private GisMonitorDataWriteServiceImpl service;

    private GisTdengineMonitorDataHistoryStore tdengineStore;

    /**
     * 重置Mock。
     */
    @BeforeEach
    void resetMock() {
        reset(rawDataMapper, latestMapper, monitorDeviceMapper, metricConfigMapper,
            accessConfigMapper, warningEvaluateService, deviceBindMapper, enterpriseMapper, outfallMapper, emergencyPoolMapper);
        tdengineStore = mock(GisTdengineMonitorDataHistoryStore.class);
        ReflectionTestUtils.setField(service, "tdengineStore", tdengineStore);
    }

    /**
     * 禁用设备不允许写入监测数据。
     */
    @Test
    void writeRejectsDisabledDevice() {
        GisMonitorDeviceVo device = device("FLOW", "1");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);

        assertThatThrownBy(() -> service.write(writeBo()))
            .isInstanceOf(ServiceException.class)
            .hasMessage("禁用设备不允许写入监测数据");

        verify(rawDataMapper, never()).insert(ArgumentMatchers.<GisDeviceRawData>any());
    }

    /**
     * 正常数据写入原始数据、历史数据、最新数据并触发预警计算。
     */
    @Test
    void writeStoresRawHistoryLatestAndEvaluatesWarnings() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 100D);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        });
        when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(null);
        when(latestMapper.insert(ArgumentMatchers.<GisMonitorDataLatest>any())).thenReturn(1);
        when(monitorDeviceMapper.updateById(ArgumentMatchers.<GisMonitorDevice>any())).thenReturn(1);

        GisMonitorDataHistoryVo result = service.write(writeBo());

        assertThat(result.getHistoryId()).isNotNull();
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(raw -> "SUCCESS".equals(raw.getParseStatus())));
        verify(tdengineStore).insertBatch(ArgumentMatchers.<List<GisMonitorDataHistoryTaos>>argThat(rows ->
            rows.size() == 1
                && "NORMAL".equals(rows.get(0).getDataStatus())
                && "DEV-001".equals(rows.get(0).getDeviceCode())));
        verify(latestMapper).insert(ArgumentMatchers.<GisMonitorDataLatest>argThat(latest -> latest.getRawDataId().equals(100L)));
        verify(warningEvaluateService).evaluateMonitorData(ArgumentMatchers.<GisMonitorDataHistoryVo>any());
    }

    /** 设备关闭上报记录后只保留监测数据，不生成原始数据。 */
    @Test
    void writeSkipsRawWhenDeviceReportLogDisabled() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        device.setReportLogEnabled("1");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 100D);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(null);
        when(latestMapper.insert(ArgumentMatchers.<GisMonitorDataLatest>any())).thenReturn(1);

        GisMonitorDataHistoryVo result = service.write(writeBo());

        assertThat(result.getRawDataId()).isNull();
        verify(rawDataMapper, never()).insert(ArgumentMatchers.<GisDeviceRawData>any());
        verify(latestMapper).insert(ArgumentMatchers.<GisMonitorDataLatest>argThat(latest -> latest.getRawDataId() == null));
    }

    /** 接入配置关闭上报记录后只保留监测数据，不生成原始数据。 */
    @Test
    void writeSkipsRawWhenAccessConfigReportLogDisabled() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        device.setAccessConfigId(20L);
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 100D);
        var accessConfig = new org.dromara.gis.domain.vo.GisDeviceAccessConfigVo();
        accessConfig.setConfigId(20L);
        accessConfig.setReportLogEnabled("1");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(accessConfigMapper.selectVoById(20L)).thenReturn(accessConfig);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(null);
        when(latestMapper.insert(ArgumentMatchers.<GisMonitorDataLatest>any())).thenReturn(1);

        GisMonitorDataHistoryVo result = service.write(writeBo());

        assertThat(result.getRawDataId()).isNull();
        verify(rawDataMapper, never()).insert(ArgumentMatchers.<GisDeviceRawData>any());
    }

    /** 历史数据直接通过Taos实体批量入口写入TDengine。 */
    @Test
    void writeNeverStoresHistoryInMysqlWhenTdengineIsAvailable() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 100D);
        doAnswer(invocation -> null).when(tdengineStore).insertBatch(ArgumentMatchers.anyList());
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        });
        when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(null);
        when(latestMapper.insert(ArgumentMatchers.<GisMonitorDataLatest>any())).thenReturn(1);

        GisMonitorDataHistoryVo result = service.write(writeBo());

        assertThat(result.getHistoryId()).isNotNull();
        verify(tdengineStore).insertBatch(ArgumentMatchers.<List<GisMonitorDataHistoryTaos>>argThat(rows ->
            rows.size() == 1 && "DEV-001".equals(rows.get(0).getDeviceCode())));
    }

    /**
     * TDengine模式遇到空设备编码时拒绝写入，避免历史数据落回MySQL。
     */
    @Test
    void writeRejectsBlankDeviceCodeWithoutMysqlFallback() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        device.setDeviceCode(null);
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 100D);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        });
        assertThatThrownBy(() -> service.write(writeBo()))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备编号不能为空，无法写入TDengine历史数据");

        verify(tdengineStore, never()).insertBatch(ArgumentMatchers.anyList());
    }

    /**
     * 写入监测数据时按设备启用绑定补齐业务对象和企业归属。
     */
    @Test
    void writeFillsTargetAndEnterpriseFromEnabledDeviceBind() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 10D);
        GisDeviceBindVo bind = new GisDeviceBindVo();
        bind.setTargetType("OUTFALL");
        bind.setTargetId(1001L);
        GisOutfallVo outfall = new GisOutfallVo();
        outfall.setOutfallId(1001L);
        outfall.setOutfallCode("OUT-001");
        outfall.setOutfallName("一号排口");
        outfall.setTargetType("ENTERPRISE");
        outfall.setTargetId(2001L);
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(2001L);
        enterprise.setEnterpriseName("南大企业");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(deviceBindMapper.selectEnabledByDeviceId(10L)).thenReturn(List.of(bind));
        when(outfallMapper.selectVoById(1001L)).thenReturn(outfall);
        when(enterpriseMapper.selectVoById(2001L)).thenReturn(enterprise);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(3001L);
            return 1;
        });

        service.write(writeBo());

        verify(tdengineStore).insertBatch(ArgumentMatchers.<List<GisMonitorDataHistoryTaos>>argThat(rows -> {
            GisMonitorDataHistoryTaos history = rows.get(0);
            return "OUTFALL".equals(history.getTargetType())
                && Long.valueOf(1001L).equals(history.getTargetId())
                && Long.valueOf(2001L).equals(history.getEnterpriseId());
        }));
        verify(warningEvaluateService).evaluateMonitorData(ArgumentMatchers.<GisMonitorDataHistoryVo>argThat(history ->
            "OUTFALL".equals(history.getTargetType())
                && Long.valueOf(1001L).equals(history.getTargetId())
                && Long.valueOf(2001L).equals(history.getEnterpriseId())
                && history.getDevice() != null
                && "DEV-001".equals(history.getDevice().getDeviceCode())
                && "水质监测仪".equals(history.getDevice().getDeviceName())
                && "OUT-001".equals(history.getTargetCode())
                && "一号排口".equals(history.getTargetName())
                && history.getEnterprise() != null
                && Long.valueOf(2001L).equals(history.getEnterprise().getEnterpriseId())
                && "南大企业".equals(history.getEnterprise().getEnterpriseName())
        ));
    }

    /**
     * 重复采集时间的监测数据不拦截，仍然直接写入历史数据。
     */
    @Test
    void writeDoesNotRejectDuplicateHistoryData() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 100D);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        });
        when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(null);
        when(latestMapper.insert(ArgumentMatchers.<GisMonitorDataLatest>any())).thenReturn(1);

        GisMonitorDataHistoryVo result = service.write(writeBo());

        assertThat(result.getHistoryId()).isNotNull();
        verify(tdengineStore).insertBatch(ArgumentMatchers.<List<GisMonitorDataHistoryTaos>>argThat(rows -> {
            GisMonitorDataHistoryTaos history = rows.get(0);
            return history.getDeviceId().equals(10L)
                && "FLOW".equals(history.getMetricCode())
                && COLLECT_TIME.equals(history.getCollectTime());
        }));
    }

    /**
     * 超范围数据保留历史数据并更新最新数据。
     */
    @Test
    void writeOutOfRangeDataUpdatesLatestAndKeepsHistory() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 10D);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        });
        when(monitorDeviceMapper.updateById(ArgumentMatchers.<GisMonitorDevice>any())).thenReturn(1);

        GisMonitorDataWriteBo bo = writeBo();
        bo.setMetricValue("20");
        GisMonitorDataHistoryVo result = service.write(bo);

        assertThat(result.getDataStatus()).isEqualTo("EXCEEDED");
        verify(tdengineStore).insertBatch(ArgumentMatchers.anyList());
        verify(latestMapper).insert(ArgumentMatchers.<GisMonitorDataLatest>argThat(latest ->
            "EXCEEDED".equals(latest.getDataStatus())));
    }

    /**
     * 不记录历史时仍更新最新数据、设备采集时间并执行预警。
     */
    @Test
    void writeWithoutHistoryStillUpdatesLatestAndEvaluatesWarning() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 10D);
        metric.setHistoryEnabled("1");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        });
        when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(null);
        when(latestMapper.insert(ArgumentMatchers.<GisMonitorDataLatest>any())).thenReturn(1);

        GisMonitorDataWriteBo bo = writeBo();
        bo.setMetricValue("20");
        service.write(bo);

        verify(tdengineStore, never()).insertBatch(ArgumentMatchers.anyList());
        verify(latestMapper).insert(ArgumentMatchers.<GisMonitorDataLatest>argThat(latest ->
            "EXCEEDED".equals(latest.getDataStatus())));
        verify(monitorDeviceMapper).updateLastCollectTimeIfNewer(10L, COLLECT_TIME);
        verify(warningEvaluateService).evaluateMonitorData(ArgumentMatchers.any(GisMonitorDataHistoryVo.class));
    }

    /**
     * 指标配置为不参与预警时不执行预警评估，但监测数据照常写入。
     */
    @Test
    void writeSkipsWarningEvaluationWhenMetricWarningDisabled() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 10D);
        metric.setWarningEnabled("1");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        });
        when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(null);
        when(latestMapper.insert(ArgumentMatchers.<GisMonitorDataLatest>any())).thenReturn(1);

        GisMonitorDataWriteBo bo = writeBo();
        bo.setMetricValue("20");
        service.write(bo);

        verify(tdengineStore).insertBatch(ArgumentMatchers.anyList());
        verify(latestMapper).insert(ArgumentMatchers.<GisMonitorDataLatest>argThat(latest ->
            "EXCEEDED".equals(latest.getDataStatus())));
        verify(warningEvaluateService, never())
            .evaluateMonitorData(ArgumentMatchers.any(GisMonitorDataHistoryVo.class));
    }

    /**
     * 异常数据也应更新最新数据。
     */
    @Test
    void writeAbnormalDataUpdatesLatest() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 10D);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        });
        when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(null);
        when(latestMapper.insert(ArgumentMatchers.<GisMonitorDataLatest>any())).thenReturn(1);

        GisMonitorDataWriteBo bo = writeBo();
        bo.setMetricValue("not-a-number");
        service.write(bo);

        verify(tdengineStore).insertBatch(ArgumentMatchers.anyList());
        verify(latestMapper).insert(ArgumentMatchers.<GisMonitorDataLatest>argThat(latest ->
            "ABNORMAL".equals(latest.getDataStatus())));
    }

    /**
     * 写入口对带换算表达式的配置先换算再做最小值/最大值校验。
     */
    @Test
    void writeAppliesConvertExpressionBeforeMinMaxValidation() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 10D);
        metric.setConvertExpr("value * 0.1");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        });
        when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(null);
        when(latestMapper.insert(ArgumentMatchers.<GisMonitorDataLatest>any())).thenReturn(1);

        GisMonitorDataWriteBo bo = writeBo();
        bo.setMetricValue("80");
        service.write(bo);

        verify(latestMapper).insert(ArgumentMatchers.<GisMonitorDataLatest>argThat(latest ->
            "8".equals(latest.getMetricValue()) && "NORMAL".equals(latest.getDataStatus())));
        verify(tdengineStore).insertBatch(ArgumentMatchers.<List<GisMonitorDataHistoryTaos>>argThat(rows ->
            rows.size() == 1 && "NORMAL".equals(rows.get(0).getDataStatus())));
    }

    /**
     * 换算表达式执行失败时拒绝写入，不产生原始数据与最新数据。
     */
    @Test
    void writeFailsWhenConvertExpressionEvaluationFails() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 100D);
        metric.setConvertExpr("value *");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);

        assertThatThrownBy(() -> service.write(writeBo()))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("指标换算");

        verify(rawDataMapper, never()).insert(ArgumentMatchers.<GisDeviceRawData>any());
        verify(latestMapper, never()).insert(ArgumentMatchers.<GisMonitorDataLatest>any());
    }

    /**
     * 传入指标配置ID时按命中的作用域配置校验数据状态。
     */
    @Test
    void writeUsesMetricConfigIdWhenScopedAdapterMappingMatched() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo scopedMetric = metric("FLOW", "品牌瞬时流量", "m3/h", 0D, 5D);
        scopedMetric.setMetricConfigId(600L);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectVoById(600L)).thenReturn(scopedMetric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        });
        when(monitorDeviceMapper.updateById(ArgumentMatchers.<GisMonitorDevice>any())).thenReturn(1);

        GisMonitorDataWriteBo bo = writeBo();
        bo.setMetricConfigId(600L);
        GisMonitorDataHistoryVo result = service.write(bo);

        assertThat(result.getMetricName()).isEqualTo("品牌瞬时流量");
        assertThat(result.getDataStatus()).isEqualTo("EXCEEDED");
        verify(metricConfigMapper, never()).selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW");
    }

    /**
     * 乱序补传旧数据不回退最新数据和设备最新采集时间。
     */
    @Test
    void writeOlderNormalDataDoesNotRollbackLatestOrDeviceCollectTime() {
        LocalDateTime newerTime = COLLECT_TIME.plusMinutes(10);
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 100D);
        GisMonitorDataLatest latest = new GisMonitorDataLatest();
        latest.setLatestId(300L);
        latest.setCollectTime(newerTime);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        });
        when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(latest);

        service.write(writeBo());

        verify(latestMapper, never()).updateById(ArgumentMatchers.<GisMonitorDataLatest>any());
        verify(monitorDeviceMapper).updateLastCollectTimeIfNewer(10L, COLLECT_TIME);
    }

    /**
     * 设备上报更新已有最新数据时使用无登录上下文的专用更新入口。
     */
    @Test
    void writeNewerNormalDataUpdatesExistingLatestWithoutDataPermission() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 100D);
        GisMonitorDataLatest latest = new GisMonitorDataLatest();
        latest.setLatestId(300L);
        latest.setCollectTime(COLLECT_TIME.minusMinutes(10));
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        });
        when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(latest);

        service.write(writeBo());

        verify(latestMapper, never()).updateById(ArgumentMatchers.<GisMonitorDataLatest>any());
        verify(latestMapper).updateLatestByIdWithoutDataPermission(ArgumentMatchers.<GisMonitorDataLatest>argThat(save ->
            save.getLatestId().equals(300L) && save.getRawDataId() != null
        ));
    }

    /**
     * 最新数据并发插入冲突后重查并按采集时间更新，不丢弃历史数据。
     */
    @Test
    void writeKeepsHistoryWhenLatestInsertHitsDuplicateKey() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 100D);
        GisMonitorDataLatest latest = new GisMonitorDataLatest();
        latest.setLatestId(300L);
        latest.setCollectTime(COLLECT_TIME.minusMinutes(1));
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenReturn(1);
        when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(null, latest);
        when(latestMapper.insert(ArgumentMatchers.<GisMonitorDataLatest>any()))
            .thenThrow(new DuplicateKeyException("latest duplicate"));

        service.write(writeBo());

        verify(tdengineStore).insertBatch(ArgumentMatchers.anyList());
        verify(latestMapper).updateLatestByIdWithoutDataPermission(
            ArgumentMatchers.<GisMonitorDataLatest>argThat(save -> save.getLatestId().equals(300L))
        );
    }

    /**
     * 构造写入请求。
     *
     * @return 写入请求
     */
    private GisMonitorDataWriteBo writeBo() {
        GisMonitorDataWriteBo bo = new GisMonitorDataWriteBo();
        bo.setDeviceId(10L);
        bo.setMetricCode("FLOW");
        bo.setMetricValue("8");
        bo.setCollectTime(COLLECT_TIME);
        bo.setSourceType("MANUAL");
        bo.setRawContent("{\"FLOW\":8}");
        bo.setRemark("单元测试");
        return bo;
    }

    /**
     * 构造设备视图对象。
     *
     * @param deviceType 设备类型
     * @param status 状态
     * @return 设备视图对象
     */
    private GisMonitorDeviceVo device(String deviceType, String status) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(10L);
        device.setDeptId(100L);
        device.setDeviceCode("DEV-001");
        device.setDeviceName("水质监测仪");
        device.setDeviceType(deviceType);
        device.setDeviceBrand("SCJ");
        device.setDeviceModel("RTU01");
        device.setStatus(status);
        return device;
    }

    /**
     * 构造指标配置视图对象。
     *
     * @param metricCode 指标编码
     * @param metricName 指标名称
     * @param unit 指标单位
     * @param minValue 最小合法值
     * @param maxValue 最大合法值
     * @return 指标配置视图对象
     */
    private GisDeviceMetricConfigVo metric(String metricCode, String metricName, String unit, Double minValue, Double maxValue) {
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setDeviceBrand("SCJ");
        metric.setDeviceModel("RTU01");
        metric.setMetricCode(metricCode);
        metric.setMetricName(metricName);
        metric.setUnit(unit);
        metric.setMinValue(minValue);
        metric.setMaxValue(maxValue);
        metric.setStatus("0");
        return metric;
    }

    /**
     * 测试配置。
     */
    @Configuration
    static class TestConfig {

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
         * 最新数据Mapper。
         *
         * @return 最新数据Mapper
         */
        @Bean
        GisMonitorDataLatestMapper latestMapper() {
            return mock(GisMonitorDataLatestMapper.class);
        }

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
         * 设备接入配置Mapper。
         *
         * @return 设备接入配置Mapper
         */
        @Bean
        GisDeviceAccessConfigMapper accessConfigMapper() {
            return mock(GisDeviceAccessConfigMapper.class);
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
         * 预警计算服务。
         *
         * @return 预警计算服务
         */
        @Bean
        IGisWarningEvaluateService warningEvaluateService() {
            return mock(IGisWarningEvaluateService.class);
        }

        /**
         * 设备绑定Mapper。
         *
         * @return 设备绑定Mapper
         */
        @Bean
        GisDeviceBindMapper deviceBindMapper() {
            return mock(GisDeviceBindMapper.class);
        }

        /**
         * 企业Mapper。
         *
         * @return 企业Mapper
         */
        @Bean
        GisEnterpriseMapper enterpriseMapper() {
            return mock(GisEnterpriseMapper.class);
        }

        /**
         * 排口Mapper。
         *
         * @return 排口Mapper
         */
        @Bean
        GisOutfallMapper outfallMapper() {
            return mock(GisOutfallMapper.class);
        }

        /**
         * 应急池Mapper。
         *
         * @return 应急池Mapper
         */
        @Bean
        GisEmergencyPoolMapper emergencyPoolMapper() {
            return mock(GisEmergencyPoolMapper.class);
        }

        /**
         * 河道Mapper。
         *
         * @return 河道Mapper
         */
        @Bean
        GisRiverMapper riverMapper() {
            return mock(GisRiverMapper.class);
        }

        /**
         * 水利设施Mapper。
         *
         * @return 水利设施Mapper
         */
        @Bean
        GisHydraulicFacilityMapper hydraulicFacilityMapper() {
            return mock(GisHydraulicFacilityMapper.class);
        }

        /**
         * 管网Mapper。
         *
         * @return 管网Mapper
         */
        @Bean
        GisPipelineMapper pipelineMapper() {
            return mock(GisPipelineMapper.class);
        }

        /**
         * 排水节点Mapper。
         *
         * @return 排水节点Mapper
         */
        @Bean
        GisPipelineNodeMapper pipelineNodeMapper() {
            return mock(GisPipelineNodeMapper.class);
        }

        /**
         * 监测业务归属解析服务。
         *
         * @param deviceBindMapper 设备绑定Mapper
         * @param enterpriseMapper 企业Mapper
         * @param outfallMapper 排口Mapper
         * @param emergencyPoolMapper 应急池Mapper
         * @param riverMapper 河道Mapper
         * @param hydraulicFacilityMapper 水利设施Mapper
         * @param pipelineMapper 管网Mapper
         * @param pipelineNodeMapper 排水节点Mapper
         * @return 监测业务归属解析服务
         */
        @Bean
        GisMonitorTargetResolveService targetResolveService(
            GisDeviceBindMapper deviceBindMapper,
            GisEnterpriseMapper enterpriseMapper,
            GisOutfallMapper outfallMapper,
            GisEmergencyPoolMapper emergencyPoolMapper,
            GisRiverMapper riverMapper,
            GisHydraulicFacilityMapper hydraulicFacilityMapper,
            GisPipelineMapper pipelineMapper,
            GisPipelineNodeMapper pipelineNodeMapper
        ) {
            return new GisMonitorTargetResolveService(
                deviceBindMapper,
                enterpriseMapper,
                outfallMapper,
                emergencyPoolMapper,
                riverMapper,
                hydraulicFacilityMapper,
                pipelineMapper,
                pipelineNodeMapper
            );
        }

        /**
         * 指标配置缓存服务。
         *
         * @param metricConfigMapper 指标配置Mapper
         * @return 指标配置缓存服务
         */
        @Bean
        GisDeviceMetricConfigCacheService metricConfigCacheService(GisDeviceMetricConfigMapper metricConfigMapper) {
            return new GisDeviceMetricConfigCacheService(metricConfigMapper);
        }

        /**
         * 指标值SpEL换算服务。
         *
         * @return 换算服务
         */
        @Bean
        GisMetricValueConvertService metricValueConvertService() {
            return new GisMetricValueConvertService();
        }

        /**
         * 监测数据统一写入服务。
         *
         * @param rawDataMapper 原始数据Mapper
         * @param latestMapper 最新数据Mapper
         * @param monitorDeviceMapper 监测设备Mapper
         * @param metricConfigMapper 指标配置Mapper
         * @param metricConfigCacheService 指标配置缓存服务
         * @param warningEvaluateService 预警计算服务
         * @param targetResolveService 监测业务归属解析服务
         * @param metricValueConvertService 指标值SpEL换算服务
         * @return 监测数据统一写入服务
         */
        @Bean
        GisMonitorDataWriteServiceImpl service(
            GisDeviceRawDataMapper rawDataMapper,
            GisMonitorDataLatestMapper latestMapper,
            GisMonitorDeviceMapper monitorDeviceMapper,
            GisDeviceAccessConfigMapper accessConfigMapper,
            GisDeviceMetricConfigMapper metricConfigMapper,
            GisDeviceMetricConfigCacheService metricConfigCacheService,
            IGisWarningEvaluateService warningEvaluateService,
            GisMonitorTargetResolveService targetResolveService,
            GisMetricValueConvertService metricValueConvertService
        ) {
            return new GisMonitorDataWriteServiceImpl(
                rawDataMapper,
                latestMapper,
                monitorDeviceMapper,
                accessConfigMapper,
                metricConfigMapper,
                metricConfigCacheService,
                warningEvaluateService,
                targetResolveService,
                metricValueConvertService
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

        /**
         * MapStruct Plus转换器。
         *
         * @return 转换器
         */
        @Bean
        io.github.linpeilie.Converter converter() {
            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
        }
    }
}
