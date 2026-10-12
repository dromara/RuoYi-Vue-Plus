package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisDeviceMetricConfig;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBo;
import org.dromara.gis.domain.bo.GisMonitorDeviceLatestQueryBo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceBriefVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceLatestGroupVo;
import org.dromara.gis.domain.GisWaterQualityThreshold;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisWaterQualityThresholdMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS监测数据查询服务测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisMonitorDataQueryServiceImplTest {

    private GisMonitorDataLatestMapper latestMapper;
    private GisDeviceMetricConfigMapper metricConfigMapper;
    private GisMonitorDeviceMapper monitorDeviceMapper;
    private GisEnterpriseMapper enterpriseMapper;
    private GisTdengineMonitorDataHistoryStore tdengineStore;
    private GisWaterQualityThresholdMapper thresholdMapper;
    private GisMonitorDataHistoryServiceImpl historyService;
    private GisMonitorDataLatestServiceImpl latestService;

    /**
     * 初始化测试依赖。
     */
    @BeforeEach
    void setUp() {
        GisTestMyBatisPlusUtils.initTableInfo(GisMonitorDataLatest.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisDeviceMetricConfig.class);
        latestMapper = mock(GisMonitorDataLatestMapper.class);
        metricConfigMapper = mock(GisDeviceMetricConfigMapper.class);
        monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
        enterpriseMapper = mock(GisEnterpriseMapper.class);
        tdengineStore = mock(GisTdengineMonitorDataHistoryStore.class);
        thresholdMapper = mock(GisWaterQualityThresholdMapper.class);
        historyService = new GisMonitorDataHistoryServiceImpl(monitorDeviceMapper, enterpriseMapper, tdengineStore, thresholdMapper);
        latestService = new GisMonitorDataLatestServiceImpl(
            latestMapper, metricConfigMapper, monitorDeviceMapper, enterpriseMapper, tdengineStore);
        reset(latestMapper, metricConfigMapper, monitorDeviceMapper, enterpriseMapper, tdengineStore, thresholdMapper);
    }

    /**
     * 历史数据查询支持所属企业和采集时间范围。
     */
    @Test
    void historyQueryFiltersByEnterpriseAndCollectTimeRange() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 7, 15, 8, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 7, 15, 10, 0);
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setEnterpriseId(200L);
        bo.getParams().put("beginTime", beginTime);
        bo.getParams().put("endTime", endTime);
        when(tdengineStore.queryHistory(bo, null, 0, 10)).thenReturn(List.of());
        when(tdengineStore.countHistory(bo, null)).thenReturn(0L);

        historyService.queryPageList(bo, new PageQuery(10, 1));

        verify(tdengineStore).queryHistory(bo, null, 0, 10);
        verify(tdengineStore).countHistory(bo, null);
        assertThat(bo.getEnterpriseId()).isEqualTo(200L);
        assertThat(bo.getParams()).containsEntry("beginTime", beginTime).containsEntry("endTime", endTime);
    }

    /**
     * 后台历史分页固定通过设备ID解析设备编码并查询TDengine。
     */
    @Test
    void historyPageRoutesToTdengineUsingResolvedDeviceCode() {
        GisMonitorDeviceVo device = device(10L, "DEV-010", "十号设备");
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceId(10L);
        bo.setMetricCode("PH");
        PageQuery pageQuery = new PageQuery(20, 2);
        GisMonitorDataHistoryVo row = history(1L, 10L, "PH", "7.0", LocalDateTime.of(2026, 8, 20, 9, 0));
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(tdengineStore.queryHistory(bo, List.of("DEV-010"), 20, 20)).thenReturn(List.of(row));
        when(tdengineStore.countHistory(bo, List.of("DEV-010"))).thenReturn(41L);
        when(monitorDeviceMapper.selectVoByIds(List.of(10L))).thenReturn(List.of(device));

        PageResult<GisMonitorDataHistoryVo> result = historyService.queryPageList(bo, pageQuery);

        assertThat(result.getTotal()).isEqualTo(41L);
        assertThat(result.getRows()).singleElement().satisfies(item ->
            assertThat(item.getDevice().getDeviceCode()).isEqualTo("DEV-010"));
        verify(tdengineStore).queryHistory(bo, List.of("DEV-010"), 20, 20);
    }

    /**
     * 历史数据列表导出查询回填设备与排水户平铺字段。
     */
    @Test
    void historyListFillsFlatDeviceAndEnterpriseFieldsForExport() {
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceId(11L);
        bo.setMetricCode("PH");
        GisMonitorDeviceVo device = device(11L, "DEV-011", "一号监测设备");
        GisEnterpriseVo enterprise = enterprise(40L, "一号企业");
        GisMonitorDataHistoryVo row = history(1L, 11L, "PH", "7.0", LocalDateTime.of(2026, 9, 9, 9, 0));
        when(monitorDeviceMapper.selectVoById(11L)).thenReturn(device);
        when(tdengineStore.queryHistory(bo, List.of("DEV-011"), 0, null)).thenReturn(List.of(row));
        when(monitorDeviceMapper.selectVoByIds(List.of(11L))).thenReturn(List.of(device));
        when(enterpriseMapper.selectVoByIds(List.of(40L))).thenReturn(List.of(enterprise));

        List<GisMonitorDataHistoryVo> result = historyService.queryList(bo);

        assertThat(result).singleElement().satisfies(item -> {
            assertThat(item.getDeviceCode()).isEqualTo("DEV-011");
            assertThat(item.getDeviceName()).isEqualTo("一号监测设备");
            assertThat(item.getEnterpriseName()).isEqualTo("一号企业");
        });
        verify(tdengineStore).queryHistory(bo, List.of("DEV-011"), 0, null);
    }

    /**
     * 历史分页按「设备ID + 指标编码」回填二级阈值 T2。
     *
     * <p>T2 不在 TDengine 历史数据里，必须按组合对齐主库阈值；命中则回填、缺失保持 null，
     * 用一次批量查询覆盖整页，不能退化成逐行查询。</p>
     */
    @Test
    void historyPageFillsSecondaryThresholdT2ByDeviceAndMetric() {
        GisMonitorDeviceVo device = device(11L, "DEV-011", "一号监测设备");
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceId(11L);
        GisMonitorDataHistoryVo hit = history(1L, 11L, "COD", "30", LocalDateTime.of(2026, 9, 9, 9, 0));
        GisMonitorDataHistoryVo miss = history(2L, 11L, "PH", "7.0", LocalDateTime.of(2026, 9, 9, 9, 5));
        when(monitorDeviceMapper.selectVoById(11L)).thenReturn(device);
        when(tdengineStore.queryHistory(bo, List.of("DEV-011"), 0, 10)).thenReturn(List.of(hit, miss));
        when(tdengineStore.countHistory(bo, List.of("DEV-011"))).thenReturn(2L);
        when(monitorDeviceMapper.selectVoByIds(List.of(11L))).thenReturn(List.of(device));
        when(thresholdMapper.selectT2ByDeviceMetricPairs(List.of(11L), List.of("COD", "PH")))
            .thenReturn(List.of(threshold(11L, "COD", 714.0)));

        PageResult<GisMonitorDataHistoryVo> result = historyService.queryPageList(bo, new PageQuery(10, 1));

        assertThat(result.getRows()).hasSize(2);
        assertThat(result.getRows()).extracting(GisMonitorDataHistoryVo::getT2)
            .containsExactlyInAnyOrder(714.0, null);
        verify(thresholdMapper).selectT2ByDeviceMetricPairs(List.of(11L), List.of("COD", "PH"));
    }

    /**
     * 历史导出同样回填二级阈值 T2。
     */
    @Test
    void historyExportFillsSecondaryThresholdT2() {
        GisMonitorDeviceVo device = device(11L, "DEV-011", "一号监测设备");
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceId(11L);
        GisMonitorDataHistoryVo row = history(1L, 11L, "COD", "30", LocalDateTime.of(2026, 9, 9, 9, 0));
        when(monitorDeviceMapper.selectVoById(11L)).thenReturn(device);
        when(tdengineStore.queryHistory(bo, List.of("DEV-011"), 0, null)).thenReturn(List.of(row));
        when(monitorDeviceMapper.selectVoByIds(List.of(11L))).thenReturn(List.of(device));
        when(thresholdMapper.selectT2ByDeviceMetricPairs(List.of(11L), List.of("COD")))
            .thenReturn(List.of(threshold(11L, "COD", 714.0)));

        List<GisMonitorDataHistoryVo> result = historyService.queryList(bo);

        assertThat(result).singleElement()
            .satisfies(item -> assertThat(item.getT2()).isEqualTo(714.0));
    }

    /**
     * 回填的 T2 必须规整为两位小数。
     *
     * <p>T2 虽然在阈值计算器里已按 2 位小数取整，但存的是 double，JSON 序列化可能出现
     * 浮点长尾（例如 33.48515999999999）。这里守住「接口输出固定 2 位小数精度」的口径。</p>
     */
    @Test
    void historyPageRoundsSecondaryThresholdToTwoDecimals() {
        GisMonitorDeviceVo device = device(11L, "DEV-011", "一号监测设备");
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceId(11L);
        GisMonitorDataHistoryVo row = history(1L, 11L, "COD", "30", LocalDateTime.of(2026, 9, 9, 9, 0));
        when(monitorDeviceMapper.selectVoById(11L)).thenReturn(device);
        when(tdengineStore.queryHistory(bo, List.of("DEV-011"), 0, 10)).thenReturn(List.of(row));
        when(tdengineStore.countHistory(bo, List.of("DEV-011"))).thenReturn(1L);
        when(monitorDeviceMapper.selectVoByIds(List.of(11L))).thenReturn(List.of(device));
        when(thresholdMapper.selectT2ByDeviceMetricPairs(List.of(11L), List.of("COD")))
            .thenReturn(List.of(threshold(11L, "COD", 33.48515999999999)));

        PageResult<GisMonitorDataHistoryVo> result = historyService.queryPageList(bo, new PageQuery(10, 1));

        assertThat(result.getRows()).singleElement()
            .satisfies(item -> assertThat(item.getT2()).isEqualTo(33.49));
    }

    /**
     * 阈值记录存在但 T2 未产出时保持 null，不得伪造成 0。
     */
    @Test
    void historyPageKeepsT2NullWhenThresholdHasNoValue() {
        GisMonitorDeviceVo device = device(11L, "DEV-011", "一号监测设备");
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceId(11L);
        GisMonitorDataHistoryVo row = history(1L, 11L, "COD", "30", LocalDateTime.of(2026, 9, 9, 9, 0));
        when(monitorDeviceMapper.selectVoById(11L)).thenReturn(device);
        when(tdengineStore.queryHistory(bo, List.of("DEV-011"), 0, 10)).thenReturn(List.of(row));
        when(tdengineStore.countHistory(bo, List.of("DEV-011"))).thenReturn(1L);
        when(monitorDeviceMapper.selectVoByIds(List.of(11L))).thenReturn(List.of(device));
        when(thresholdMapper.selectT2ByDeviceMetricPairs(List.of(11L), List.of("COD")))
            .thenReturn(List.of(threshold(11L, "COD", null)));

        PageResult<GisMonitorDataHistoryVo> result = historyService.queryPageList(bo, new PageQuery(10, 1));

        assertThat(result.getRows()).singleElement()
            .satisfies(item -> assertThat(item.getT2()).isNull());
    }

    /**
     * 单设备历史查询（分钟值）也回填 T2。
     */
    @Test
    void deviceHistoryMinuteFillsSecondaryThresholdT2() {
        GisMonitorDeviceVo device = device(11L, "DEV-011", "一号监测设备");
        GisMonitorDataHistoryVo row = history(1L, 11L, "COD", "30", LocalDateTime.of(2026, 9, 9, 9, 0));
        when(monitorDeviceMapper.selectVoById(11L)).thenReturn(device);
        when(tdengineStore.queryDeviceHistory(
            "DEV-011", "COD", "MINUTE", null, null, 0, 10)).thenReturn(List.of(row));
        when(tdengineStore.countDeviceHistory("DEV-011", "COD", null, null)).thenReturn(1L);
        when(monitorDeviceMapper.selectVoByIds(List.of(11L))).thenReturn(List.of(device));
        when(thresholdMapper.selectT2ByDeviceMetricPairs(List.of(11L), List.of("COD")))
            .thenReturn(List.of(threshold(11L, "COD", 714.0)));

        PageResult<GisMonitorDataHistoryVo> result = historyService.queryDeviceHistory(
            11L, "COD", "MINUTE", null, null, new PageQuery(10, 1));

        assertThat(result.getRows()).singleElement().satisfies(item -> {
            assertThat(item.getDeviceId()).isEqualTo(11L);
            assertThat(item.getT2()).isEqualTo(714.0);
        });
    }

    /**
     * 历史列表与导出未指定采集时间时按今年整年兜底。
     */
    @Test
    void historyQueryFallsBackToCurrentYearWhenCollectTimeMissing() {
        LocalDate today = LocalDate.now();
        LocalDateTime yearBegin = today.withDayOfYear(1).atStartOfDay();
        LocalDateTime yearEnd = LocalDateTime.of(today.withDayOfYear(today.lengthOfYear()), LocalTime.of(23, 59, 59));
        GisMonitorDataHistoryBo pageBo = new GisMonitorDataHistoryBo();
        GisMonitorDataHistoryBo exportBo = new GisMonitorDataHistoryBo();
        when(tdengineStore.queryHistory(pageBo, null, 0, 10)).thenReturn(List.of());
        when(tdengineStore.countHistory(pageBo, null)).thenReturn(0L);
        when(tdengineStore.queryHistory(exportBo, null, 0, null)).thenReturn(List.of());

        historyService.queryPageList(pageBo, new PageQuery(10, 1));
        historyService.queryList(exportBo);

        assertThat(pageBo.getParams())
            .containsEntry("beginTime", yearBegin)
            .containsEntry("endTime", yearEnd);
        assertThat(exportBo.getParams())
            .containsEntry("beginTime", yearBegin)
            .containsEntry("endTime", yearEnd);
    }

    /**
     * 空设备编码返回空历史页，不回退MySQL历史表。
     */
    @Test
    void historyPageReturnsEmptyWhenDeviceCodeIsBlank() {
        GisMonitorDeviceVo device = device(10L, null, "十号设备");
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceId(10L);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);

        PageResult<GisMonitorDataHistoryVo> result = historyService.queryPageList(bo, new PageQuery());

        assertThat(result.getRows()).isEmpty();
        verify(tdengineStore, never()).queryHistory(any(), any(), any(Integer.class), any());
    }

    /**
     * 最新数据查询支持所属企业和采集时间范围。
     */
    @Test
    void latestQueryFiltersByEnterpriseAndCollectTimeRange() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 7, 15, 8, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 7, 15, 10, 0);
        GisMonitorDataLatestBo bo = new GisMonitorDataLatestBo();
        bo.setEnterpriseId(200L);
        bo.getParams().put("beginTime", beginTime);
        bo.getParams().put("endTime", endTime);
        when(latestMapper.selectVoPage(any(), any())).thenReturn(new Page<>());

        latestService.queryPageList(bo, new PageQuery());

        ArgumentCaptor<LambdaQueryWrapper<GisMonitorDataLatest>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(latestMapper).selectVoPage(any(), captor.capture());
        LambdaQueryWrapper<GisMonitorDataLatest> wrapper = captor.getValue();
        String sqlSegment = wrapper.getSqlSegment();
        Map<String, Object> params = wrapper.getParamNameValuePairs();
        assertThat(sqlSegment).contains("enterprise_id", "collect_time");
        assertThat(params).containsValue(200L).containsValue(beginTime).containsValue(endTime);
    }

    /**
     * 多设备最新指标按ID请求顺序返回并追加仅由编号命中的设备。
     */
    @Test
    void queryDevicesLatestMergesIdsAndCodesInStableOrder() {
        GisMonitorDeviceVo first = device(1L, "DEV-001", "一号设备");
        GisMonitorDeviceVo second = device(2L, "DEV-002", "二号设备");
        GisMonitorDeviceVo third = device(3L, "DEV-003", "三号设备");
        List.of(first, second, third).forEach(item -> {
            item.setDeviceBrand("SCJ");
            item.setDeviceModel("RTU01");
        });
        when(monitorDeviceMapper.selectVoByIds(any())).thenReturn(List.of(first, second));
        when(monitorDeviceMapper.selectByDeviceCodes(any())).thenReturn(List.of(third, first));
        when(metricConfigMapper.selectEnabledByDeviceBrandModel(any())).thenReturn(List.of(
            metric("PH", "PH值", null),
            metric("FLOW", "流量", "m3")
        ));
        when(latestMapper.selectVoList(any())).thenReturn(List.of());
        GisMonitorDeviceLatestQueryBo bo = new GisMonitorDeviceLatestQueryBo();
        bo.setDeviceIds(List.of(2L, 1L, 2L));
        bo.setDeviceCodes(List.of("DEV-003", "DEV-001"));
        bo.setMetricCode("PH");
        bo.setType("MINUTE");

        List<GisMonitorDeviceLatestGroupVo> groups = latestService.queryDevicesLatest(bo);

        assertThat(groups).extracting(GisMonitorDeviceLatestGroupVo::getDeviceId).containsExactly(2L, 1L, 3L);
        assertThat(groups).allSatisfy(group -> {
            assertThat(group.getDeviceCode()).isEqualTo(group.getDevice().getDeviceCode());
            assertThat(group.getDevice()).isInstanceOf(GisMonitorDeviceBriefVo.class);
            assertThat(group.getMetrics()).singleElement()
                .satisfies(metric -> {
                    assertThat(metric.getMetricCode()).isEqualTo("PH");
                    assertThat(metric.getDevice()).isNull();
                });
        });
    }

    /**
     * 多设备最新指标拒绝空查询条件和全部不存在的设备。
     */
    @Test
    void queryDevicesLatestRejectsEmptyOrUnknownDevices() {
        assertThatThrownBy(() -> latestService.queryDevicesLatest(new GisMonitorDeviceLatestQueryBo()))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备查询条件不能为空");

        GisMonitorDeviceLatestQueryBo blank = new GisMonitorDeviceLatestQueryBo();
        blank.setDeviceIds(java.util.Arrays.asList((Long) null));
        blank.setDeviceCodes(List.of(" "));

        assertThatThrownBy(() -> latestService.queryDevicesLatest(blank))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备查询条件不能为空");

        GisMonitorDeviceLatestQueryBo unknown = new GisMonitorDeviceLatestQueryBo();
        unknown.setDeviceIds(List.of(999L));
        when(monitorDeviceMapper.selectVoByIds(any())).thenReturn(List.of());

        assertThatThrownBy(() -> latestService.queryDevicesLatest(unknown))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备不存在");
    }

    /**
     * 多设备最新指标复用单设备小时聚合口径。
     */
    @Test
    void queryDevicesLatestReusesHourAggregation() {
        GisMonitorDeviceVo device = device(10L, "DEV-010", "十号设备");
        device.setDeviceBrand("SCJ");
        device.setDeviceModel("RTU01");
        when(monitorDeviceMapper.selectVoByIds(any())).thenReturn(List.of(device));
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByDeviceBrandModel(device)).thenReturn(List.of(metric("PH", "PH值", null)));
        when(latestMapper.selectVoList(any())).thenReturn(List.of(
            latest(10L, "PH", "9.0", LocalDateTime.of(2026, 7, 21, 9, 30))
        ));
        when(tdengineStore.queryBucket(
            "DEV-010", "PH", LocalDateTime.of(2026, 7, 21, 9, 0), LocalDateTime.of(2026, 7, 21, 10, 0)))
            .thenReturn(List.of(
            history(1L, 10L, "PH", "7.0", LocalDateTime.of(2026, 7, 21, 9, 5)),
            history(2L, 10L, "PH", "9.0", LocalDateTime.of(2026, 7, 21, 9, 30))
        ));
        GisMonitorDeviceLatestQueryBo bo = new GisMonitorDeviceLatestQueryBo();
        bo.setDeviceIds(List.of(10L));
        bo.setMetricCode("PH");
        bo.setType("HOUR");

        List<GisMonitorDeviceLatestGroupVo> groups = latestService.queryDevicesLatest(bo);

        assertThat(groups).singleElement().satisfies(group -> assertThat(group.getMetrics())
            .singleElement()
            .satisfies(metric -> {
                assertThat(metric.getMetricValue()).isEqualTo("8");
                assertThat(metric.getCollectTime()).isEqualTo(LocalDateTime.of(2026, 7, 21, 9, 0));
            }));
        verify(tdengineStore).queryBucket(
            "DEV-010", "PH", LocalDateTime.of(2026, 7, 21, 9, 0), LocalDateTime.of(2026, 7, 21, 10, 0));
    }

    /**
     * 设备最新指标查询按设备和指标过滤。
     */
    @Test
    void queryDeviceLatestFiltersByDeviceAndMetric() {
        GisMonitorDeviceVo device = device(10L, "DEV-010", "十号监测设备");
        device.setDeviceBrand("SCJ");
        device.setDeviceModel("RTU01");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByDeviceBrandModel(device)).thenReturn(List.of(metric("PH", "PH值", null)));
        when(latestMapper.selectVoList(any())).thenReturn(List.of());

        latestService.queryDeviceLatest(10L, "PH", "MINUTE");

        ArgumentCaptor<LambdaQueryWrapper<GisMonitorDataLatest>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(latestMapper).selectVoList(captor.capture());
        LambdaQueryWrapper<GisMonitorDataLatest> wrapper = captor.getValue();
        String sqlSegment = wrapper.getSqlSegment();
        Map<String, Object> params = wrapper.getParamNameValuePairs();

        assertThat(sqlSegment).contains("device_id", "metric_code", "ORDER BY");
        assertThat(params).containsValue(10L).containsValue("PH");
    }

    /**
     * 设备最新指标以指标配置为基准补齐未采集指标。
     */
    @Test
    void queryDeviceLatestPadsConfiguredMetricsWithoutCollectedData() {
        GisMonitorDeviceVo device = device(10L, "DEV-010", "十号监测设备");
        device.setDeptId(30L);
        device.setDeviceBrand("SCJ");
        device.setDeviceModel("RTU01");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByDeviceBrandModel(device)).thenReturn(List.of(
            metric("FLOW", "流量", "m3"),
            metric("PH", "PH值", null)
        ));
        GisMonitorDataLatestVo flow = new GisMonitorDataLatestVo();
        flow.setLatestId(100L);
        flow.setDeviceId(10L);
        flow.setDeptId(30L);
        flow.setMetricCode("FLOW");
        flow.setMetricName("流量");
        flow.setMetricValue("12.3");
        flow.setMetricUnit("m3");
        flow.setCollectTime(LocalDateTime.of(2026, 7, 22, 9, 30));
        when(latestMapper.selectVoList(any())).thenReturn(List.of(flow));

        List<GisMonitorDataLatestVo> rows = latestService.queryDeviceLatest(10L, null, "MINUTE");

        assertThat(rows).hasSize(2);
        assertThat(rows).extracting(GisMonitorDataLatestVo::getMetricCode).containsExactly("FLOW", "PH");
        assertThat(rows.get(0).getMetricValue()).isEqualTo("12.3");
        assertThat(rows.get(1)).satisfies(item -> {
            assertThat(item.getLatestId()).isNull();
            assertThat(item.getDeviceId()).isEqualTo(10L);
            assertThat(item.getDevice()).isNull();
            assertThat(item.getDeptId()).isEqualTo(30L);
            assertThat(item.getMetricCode()).isEqualTo("PH");
            assertThat(item.getMetricName()).isEqualTo("PH值");
            assertThat(item.getMetricValue()).isNull();
            assertThat(item.getMetricUnit()).isNull();
            assertThat(item.getCollectTime()).isNull();
        });
        verify(metricConfigMapper).selectEnabledByDeviceBrandModel(device);
    }

    /**
     * 设备最新指标配置只使用品牌型号匹配结果。
     */
    @Test
    void queryDeviceLatestUsesBrandModelMetricsOnly() {
        GisMonitorDeviceVo device = device(10L, "DEV-010", "十号监测设备");
        device.setDeviceBrand("品牌A");
        device.setDeviceModel("型号X");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByDeviceBrandModel(device)).thenReturn(List.of(
            metric("PH", "品牌型号PH", null),
            metric("COD", "品牌型号COD", null),
            metric("FLOW", "类型默认流量", "m3")
        ));
        when(latestMapper.selectVoList(any())).thenReturn(List.of());

        List<GisMonitorDataLatestVo> rows = latestService.queryDeviceLatest(10L, null, "MINUTE");

        assertThat(rows).extracting(GisMonitorDataLatestVo::getMetricCode).containsExactly("PH", "COD", "FLOW");
        assertThat(rows).extracting(GisMonitorDataLatestVo::getMetricName)
            .containsExactly("品牌型号PH", "品牌型号COD", "类型默认流量");
    }

    /**
     * 设备最新指标小时值使用服务层代码聚合最近小时平均值。
     */
    @Test
    void queryDeviceLatestHourAggregatesLatestBucketInServiceCode() {
        GisMonitorDeviceVo device = device(10L, "DEV-010", "十号监测设备");
        device.setDeviceBrand("SCJ");
        device.setDeviceModel("RTU01");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByDeviceBrandModel(device)).thenReturn(List.of(metric("PH", "PH值", null)));
        when(latestMapper.selectVoList(any())).thenReturn(List.of(latest(10L, "PH", "9.0", LocalDateTime.of(2026, 7, 21, 9, 30))));
        when(tdengineStore.queryBucket(
            "DEV-010", "PH", LocalDateTime.of(2026, 7, 21, 9, 0), LocalDateTime.of(2026, 7, 21, 10, 0)))
            .thenReturn(List.of(
            history(2L, 10L, "PH", "7.0", LocalDateTime.of(2026, 7, 21, 9, 5)),
            history(3L, 10L, "PH", "invalid", LocalDateTime.of(2026, 7, 21, 9, 15)),
            history(4L, 10L, "PH", "9.0", LocalDateTime.of(2026, 7, 21, 9, 30))
        ));

        List<GisMonitorDataLatestVo> rows = latestService.queryDeviceLatest(10L, "PH", "HOUR");

        assertThat(rows).singleElement().satisfies(item -> {
            assertThat(item.getDeviceId()).isEqualTo(10L);
            assertThat(item.getDevice()).isNull();
            assertThat(item.getMetricCode()).isEqualTo("PH");
            assertThat(item.getMetricName()).isEqualTo("PH名称");
            assertThat(item.getMetricValue()).isEqualTo("8");
            assertThat(item.getCollectTime()).isEqualTo(LocalDateTime.of(2026, 7, 21, 9, 0));
            assertThat(item.getRawDataId()).isNull();
        });
        verify(tdengineStore).queryBucket(
            "DEV-010", "PH", LocalDateTime.of(2026, 7, 21, 9, 0), LocalDateTime.of(2026, 7, 21, 10, 0));
    }

    /**
     * 设备最新指标小时值平均值规整为最多两位小数。
     */
    @Test
    void queryDeviceLatestHourRoundsAverageToTwoDecimals() {
        GisMonitorDeviceVo device = device(10L, "DEV-010", "十号监测设备");
        device.setDeviceBrand("SCJ");
        device.setDeviceModel("RTU01");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByDeviceBrandModel(device)).thenReturn(List.of(metric("PH", "PH值", null)));
        when(latestMapper.selectVoList(any())).thenReturn(List.of(
            latest(10L, "PH", "9.0", LocalDateTime.of(2026, 7, 21, 9, 30))
        ));
        when(tdengineStore.queryBucket(
            "DEV-010", "PH", LocalDateTime.of(2026, 7, 21, 9, 0), LocalDateTime.of(2026, 7, 21, 10, 0)))
            .thenReturn(List.of(
                history(2L, 10L, "PH", "7.125", LocalDateTime.of(2026, 7, 21, 9, 5)),
                history(4L, 10L, "PH", "9.0", LocalDateTime.of(2026, 7, 21, 9, 30))
            ));

        List<GisMonitorDataLatestVo> rows = latestService.queryDeviceLatest(10L, "PH", "HOUR");

        assertThat(rows).singleElement().satisfies(item -> {
            assertThat(item.getMetricValue()).isEqualTo("8.06");
            assertThat(item.getCollectTime()).isEqualTo(LocalDateTime.of(2026, 7, 21, 9, 0));
        });
    }

    /**
     * 设备最新指标分钟值规整为最多两位小数。
     */
    @Test
    void queryDeviceLatestMinuteRoundsMetricValuesToTwoDecimals() {
        GisMonitorDeviceVo device = device(10L, "DEV-010", "十号监测设备");
        device.setDeviceBrand("SCJ");
        device.setDeviceModel("RTU01");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByDeviceBrandModel(device)).thenReturn(List.of(metric("PH", "PH值", null)));
        when(latestMapper.selectVoList(any())).thenReturn(List.of(
            latest(10L, "PH", "7.126", LocalDateTime.of(2026, 7, 21, 9, 30))
        ));

        List<GisMonitorDataLatestVo> rows = latestService.queryDeviceLatest(10L, "PH", "MINUTE");

        assertThat(rows).singleElement().satisfies(item -> assertThat(item.getMetricValue()).isEqualTo("7.13"));
    }

    /**
     * 设备最新指标小时值只查询最近小时桶内历史数据，避免加载全量历史。
     */
    @Test
    void queryDeviceLatestHourOnlyLoadsLatestBucketHistory() {
        GisMonitorDeviceVo device = device(10L, "DEV-010", "十号监测设备");
        device.setDeviceBrand("SCJ");
        device.setDeviceModel("RTU01");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByDeviceBrandModel(device)).thenReturn(List.of(metric("PH", "PH值", null)));
        when(latestMapper.selectVoList(any())).thenReturn(List.of(latest(10L, "PH", "9.0", LocalDateTime.of(2026, 7, 21, 9, 30))));
        when(tdengineStore.queryBucket(
            "DEV-010", "PH", LocalDateTime.of(2026, 7, 21, 9, 0), LocalDateTime.of(2026, 7, 21, 10, 0)))
            .thenReturn(List.of(
            history(2L, 10L, "PH", "7.0", LocalDateTime.of(2026, 7, 21, 9, 5)),
            history(3L, 10L, "PH", "invalid", LocalDateTime.of(2026, 7, 21, 9, 15)),
            history(4L, 10L, "PH", "9.0", LocalDateTime.of(2026, 7, 21, 9, 30))
        ));

        List<GisMonitorDataLatestVo> rows = latestService.queryDeviceLatest(10L, "PH", "HOUR");

        assertThat(rows).singleElement().satisfies(item -> {
            assertThat(item.getMetricCode()).isEqualTo("PH");
            assertThat(item.getMetricValue()).isEqualTo("8");
            assertThat(item.getCollectTime()).isEqualTo(LocalDateTime.of(2026, 7, 21, 9, 0));
        });
        ArgumentCaptor<LambdaQueryWrapper<GisMonitorDataLatest>> latestCaptor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(latestMapper).selectVoList(latestCaptor.capture());
        LambdaQueryWrapper<GisMonitorDataLatest> latestWrapper = latestCaptor.getValue();
        String latestSqlSegment = latestWrapper.getSqlSegment();
        Map<String, Object> latestParams = latestWrapper.getParamNameValuePairs();
        assertThat(latestSqlSegment).contains("device_id", "metric_code");
        assertThat(latestParams).containsValue(10L).containsValue("PH");

        verify(tdengineStore).queryBucket(
            "DEV-010", "PH", LocalDateTime.of(2026, 7, 21, 9, 0), LocalDateTime.of(2026, 7, 21, 10, 0));
    }

    /**
     * 设备历史趋势查询按设备、指标和采集时间范围过滤。
     */
    @Test
    void queryDeviceHistoryFiltersByDeviceMetricAndCollectTimeRange() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 7, 21, 0, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 7, 21, 23, 59);
        GisMonitorDeviceVo device = device(10L, "DEV-010", "十号监测设备");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(tdengineStore.queryDeviceHistory("DEV-010", "PH", "MINUTE", beginTime, endTime, 0, 10))
            .thenReturn(List.of());
        when(tdengineStore.countDeviceHistory("DEV-010", "PH", beginTime, endTime)).thenReturn(0L);

        historyService.queryDeviceHistory(10L, "PH", "MINUTE", beginTime, endTime, new PageQuery(10, 1));

        verify(tdengineStore).queryDeviceHistory("DEV-010", "PH", "MINUTE", beginTime, endTime, 0, 10);
        verify(tdengineStore).countDeviceHistory("DEV-010", "PH", beginTime, endTime);
    }

    /**
     * 设备历史趋势分钟值指标值规整为最多两位小数，非数值原样返回。
     */
    @Test
    void queryDeviceHistoryMinuteRoundsMetricValuesToTwoDecimals() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 7, 21, 0, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 7, 21, 23, 59);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device(10L, "DEV-010", "十号监测设备"));
        when(tdengineStore.queryDeviceHistory("DEV-010", "PH", "MINUTE", beginTime, endTime, 0, 10))
            .thenReturn(List.of(
                history(1L, 10L, "PH", "7.126", LocalDateTime.of(2026, 7, 21, 9, 5)),
                history(2L, 10L, "PH", "8", LocalDateTime.of(2026, 7, 21, 9, 6)),
                history(3L, 10L, "PH", "正常", LocalDateTime.of(2026, 7, 21, 9, 7))
            ));
        when(tdengineStore.countDeviceHistory("DEV-010", "PH", beginTime, endTime)).thenReturn(3L);

        PageResult<GisMonitorDataHistoryVo> result = historyService.queryDeviceHistory(
            10L, "PH", "MINUTE", beginTime, endTime, new PageQuery(10, 1));

        assertThat(result.getRows()).extracting(GisMonitorDataHistoryVo::getMetricValue)
            .containsExactly("7.13", "8", "正常");
    }

    /**
     * 设备历史趋势小时值使用TDengine聚合结果并分页。
     */
    @Test
    void queryDeviceHistoryHourPagesTdengineAverages() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 7, 21, 0, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 7, 21, 23, 59);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device(10L, "DEV-010", "十号监测设备"));
        GisMonitorDataHistoryVo latestAverage = history(null, 10L, "PH", "9", LocalDateTime.of(2026, 7, 21, 9, 0));
        latestAverage.setRawDataId(null);
        GisMonitorDataHistoryVo previousAverage = history(null, 10L, "PH", "7", LocalDateTime.of(2026, 7, 21, 8, 0));
        previousAverage.setRawDataId(null);
        when(tdengineStore.queryDeviceAverage("DEV-010", "PH", "HOUR", beginTime, endTime))
            .thenReturn(List.of(latestAverage, previousAverage));

        PageResult<GisMonitorDataHistoryVo> result = historyService.queryDeviceHistory(
            10L, "PH", "HOUR", beginTime, endTime, new PageQuery(1, 1));

        assertThat(result.getTotal()).isEqualTo(2);
        assertThat(result.getRows()).extracting(GisMonitorDataHistoryVo::getCollectTime)
            .containsExactly(LocalDateTime.of(2026, 7, 21, 9, 0));
        assertThat(result.getRows()).singleElement().satisfies(item -> {
            assertThat(item.getMetricCode()).isEqualTo("PH");
            assertThat(item.getMetricValue()).isEqualTo("9");
            assertThat(item.getRawDataId()).isNull();
        });
        verify(tdengineStore).queryDeviceAverage("DEV-010", "PH", "HOUR", beginTime, endTime);
    }

    /**
     * 设备历史趋势小时值聚合结果规整为最多两位小数。
     */
    @Test
    void queryDeviceHistoryHourRoundsTdengineAveragesToTwoDecimals() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 7, 21, 0, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 7, 21, 23, 59);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device(10L, "DEV-010", "十号监测设备"));
        when(tdengineStore.queryDeviceAverage("DEV-010", "PH", "HOUR", beginTime, endTime))
            .thenReturn(List.of(
                history(null, 10L, "PH", "8.0625", LocalDateTime.of(2026, 7, 21, 9, 0)),
                history(null, 10L, "PH", "9.0", LocalDateTime.of(2026, 7, 21, 8, 0))
            ));

        PageResult<GisMonitorDataHistoryVo> result = historyService.queryDeviceHistory(
            10L, "PH", "HOUR", beginTime, endTime, new PageQuery());

        assertThat(result.getRows()).extracting(GisMonitorDataHistoryVo::getMetricValue)
            .containsExactly("8.06", "9");
    }

    /**
     * 设备历史趋势日均值使用TDengine聚合结果。
     */
    @Test
    void queryDeviceHistoryDayUsesTdengineAverages() {
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device(10L, "DEV-010", "十号监测设备"));
        when(tdengineStore.queryDeviceAverage("DEV-010", "PH", "DAY", null, null)).thenReturn(List.of(
            history(null, 10L, "PH", "10", LocalDateTime.of(2026, 7, 21, 0, 0)),
            history(null, 10L, "PH", "7", LocalDateTime.of(2026, 7, 20, 0, 0))
        ));

        PageResult<GisMonitorDataHistoryVo> result = historyService.queryDeviceHistory(
            10L, "PH", "DAY", null, null, new PageQuery());

        assertThat(result.getTotal()).isEqualTo(2);
        assertThat(result.getRows()).extracting(GisMonitorDataHistoryVo::getCollectTime)
            .containsExactly(
                LocalDateTime.of(2026, 7, 21, 0, 0),
                LocalDateTime.of(2026, 7, 20, 0, 0)
            );
        assertThat(result.getRows()).extracting(GisMonitorDataHistoryVo::getMetricValue)
            .containsExactly("10", "7");
        verify(tdengineStore).queryDeviceAverage("DEV-010", "PH", "DAY", null, null);
    }

    /**
     * 历史数据分页响应补齐精简设备对象。
     */
    @Test
    void historyPageFillsDeviceObject() {
        GisMonitorDataHistoryVo record = new GisMonitorDataHistoryVo();
        record.setDeviceId(11L);
        record.setEnterpriseId(21L);
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        when(tdengineStore.queryHistory(bo, null, 0, 10)).thenReturn(List.of(record));
        when(tdengineStore.countHistory(bo, null)).thenReturn(1L);
        GisMonitorDeviceVo device = device(11L, "DEV-011", "一号监测设备");
        GisEnterpriseVo enterprise = enterprise(21L, "一号企业");
        when(monitorDeviceMapper.selectVoByIds(List.of(11L))).thenReturn(List.of(device));
        when(enterpriseMapper.selectVoByIds(List.of(21L))).thenReturn(List.of(enterprise));

        Collection<GisMonitorDataHistoryVo> rows = historyService.queryPageList(bo, new PageQuery(10, 1)).getRows();

        assertThat(rows).singleElement().satisfies(item -> {
            assertThat(item.getDevice()).isInstanceOf(GisMonitorDeviceBriefVo.class);
            assertThat(item.getDevice()).isNotSameAs(device);
            assertThat(item.getDevice().getDeviceCode()).isEqualTo("DEV-011");
            assertThat(item.getDevice().getDeviceName()).isEqualTo("一号监测设备");
            assertThat(item.getEnterprise()).isSameAs(enterprise);
            assertThat(item.getEnterprise().getEnterpriseName()).isEqualTo("一号企业");
        });
    }

    /**
     * 最新数据分页响应补齐精简设备对象。
     */
    @Test
    void latestPageFillsDeviceObject() {
        GisMonitorDataLatestVo record = new GisMonitorDataLatestVo();
        record.setDeviceId(12L);
        record.setEnterpriseId(22L);
        Page<GisMonitorDataLatestVo> page = new Page<>();
        page.setRecords(List.of(record));
        page.setTotal(1);
        when(latestMapper.selectVoPage(any(), any())).thenReturn(page);
        GisMonitorDeviceVo device = device(12L, "DEV-012", "二号监测设备");
        GisEnterpriseVo enterprise = enterprise(22L, "二号企业");
        when(monitorDeviceMapper.selectVoByIds(List.of(12L))).thenReturn(List.of(device));
        when(enterpriseMapper.selectVoByIds(List.of(22L))).thenReturn(List.of(enterprise));

        Collection<GisMonitorDataLatestVo> rows = latestService.queryPageList(new GisMonitorDataLatestBo(), new PageQuery()).getRows();

        assertThat(rows).singleElement().satisfies(item -> {
            assertThat(item.getDevice()).isInstanceOf(GisMonitorDeviceBriefVo.class);
            assertThat(item.getDevice()).isNotSameAs(device);
            assertThat(item.getDevice().getDeviceCode()).isEqualTo("DEV-012");
            assertThat(item.getDevice().getDeviceName()).isEqualTo("二号监测设备");
            assertThat(item.getEnterprise()).isSameAs(enterprise);
            assertThat(item.getEnterprise().getEnterpriseName()).isEqualTo("二号企业");
        });
    }

    /**
     * 构造设备响应对象。
     *
     * @param deviceId 设备ID
     * @param deviceCode 设备编码
     * @param deviceName 设备名称
     * @return 设备响应对象
     */
    private GisMonitorDeviceVo device(Long deviceId, String deviceCode, String deviceName) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(deviceId);
        device.setDeviceCode(deviceCode);
        device.setDeviceName(deviceName);
        return device;
    }

    /**
     * 构造企业响应对象。
     *
     * @param enterpriseId 企业ID
     * @param enterpriseName 企业名称
     * @return 企业响应对象
     */
    private GisEnterpriseVo enterprise(Long enterpriseId, String enterpriseName) {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(enterpriseId);
        enterprise.setEnterpriseName(enterpriseName);
        return enterprise;
    }

    /**
     * 构造指标配置响应对象。
     *
     * @param metricCode 指标编码
     * @param metricName 指标名称
     * @param unit 指标单位
     * @return 指标配置响应对象
     */
    private GisDeviceMetricConfigVo metric(String metricCode, String metricName, String unit) {
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setMetricCode(metricCode);
        metric.setMetricName(metricName);
        metric.setUnit(unit);
        metric.setDeviceBrand("SCJ");
        metric.setDeviceModel("RTU01");
        return metric;
    }

    /**
     * 构造历史监测数据响应对象。
     *
     * @param historyId 历史数据ID
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @param metricValue 指标值
     * @param collectTime 采集时间
     * @return 历史监测数据响应对象
     */
    private GisMonitorDataHistoryVo history(
        Long historyId,
        Long deviceId,
        String metricCode,
        String metricValue,
        LocalDateTime collectTime) {
        GisMonitorDataHistoryVo history = new GisMonitorDataHistoryVo();
        history.setHistoryId(historyId);
        history.setDeviceId(deviceId);
        history.setDeptId(30L);
        history.setEnterpriseId(40L);
        history.setTargetType("OUTFALL");
        history.setTargetId(50L);
        history.setMetricCode(metricCode);
        history.setMetricName(metricCode + "名称");
        history.setMetricValue(metricValue);
        history.setMetricUnit("mg/L");
        history.setCollectTime(collectTime);
        history.setDataStatus("NORMAL");
        history.setSourceType("MANUAL");
        history.setRawDataId(60L);
        return history;
    }

    /**
     * 构造水质阈值对象（只填定位与 T2）。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @param t2         二级阈值
     * @return 阈值对象
     */
    private GisWaterQualityThreshold threshold(Long deviceId, String metricCode, Double t2) {
        GisWaterQualityThreshold threshold = new GisWaterQualityThreshold();
        threshold.setDeviceId(deviceId);
        threshold.setMetricCode(metricCode);
        threshold.setT2(t2);
        return threshold;
    }

    /**
     * 构造最新监测数据响应对象。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @param metricValue 指标值
     * @param collectTime 采集时间
     * @return 最新监测数据响应对象
     */
    private GisMonitorDataLatestVo latest(Long deviceId, String metricCode, String metricValue, LocalDateTime collectTime) {
        GisMonitorDataLatestVo latest = new GisMonitorDataLatestVo();
        latest.setDeviceId(deviceId);
        latest.setDeptId(30L);
        latest.setEnterpriseId(40L);
        latest.setTargetType("OUTFALL");
        latest.setTargetId(50L);
        latest.setMetricCode(metricCode);
        latest.setMetricName(metricCode + "名称");
        latest.setMetricValue(metricValue);
        latest.setMetricUnit("mg/L");
        latest.setCollectTime(collectTime);
        latest.setDataStatus("NORMAL");
        latest.setSourceType("MANUAL");
        latest.setRawDataId(60L);
        return latest;
    }
}
