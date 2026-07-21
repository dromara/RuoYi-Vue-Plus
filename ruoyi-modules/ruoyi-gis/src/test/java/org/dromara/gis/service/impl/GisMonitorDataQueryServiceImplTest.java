package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDataHistoryMapper;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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

    private GisMonitorDataHistoryMapper historyMapper;
    private GisMonitorDataLatestMapper latestMapper;
    private GisMonitorDeviceMapper monitorDeviceMapper;
    private GisEnterpriseMapper enterpriseMapper;
    private GisMonitorDataHistoryServiceImpl historyService;
    private GisMonitorDataLatestServiceImpl latestService;

    /**
     * 初始化测试依赖。
     */
    @BeforeEach
    void setUp() {
        GisTestMyBatisPlusUtils.initTableInfo(GisMonitorDataHistory.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisMonitorDataLatest.class);
        historyMapper = mock(GisMonitorDataHistoryMapper.class);
        latestMapper = mock(GisMonitorDataLatestMapper.class);
        monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
        enterpriseMapper = mock(GisEnterpriseMapper.class);
        historyService = new GisMonitorDataHistoryServiceImpl(historyMapper, monitorDeviceMapper, enterpriseMapper);
        latestService = new GisMonitorDataLatestServiceImpl(latestMapper, monitorDeviceMapper, enterpriseMapper);
        reset(historyMapper, latestMapper, monitorDeviceMapper, enterpriseMapper);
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
        when(historyMapper.selectVoPage(any(), any())).thenReturn(new Page<>());

        historyService.queryPageList(bo, new PageQuery());

        ArgumentCaptor<LambdaQueryWrapper<GisMonitorDataHistory>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(historyMapper).selectVoPage(any(), captor.capture());
        LambdaQueryWrapper<GisMonitorDataHistory> wrapper = captor.getValue();
        String sqlSegment = wrapper.getSqlSegment();
        Map<String, Object> params = wrapper.getParamNameValuePairs();
        assertThat(sqlSegment).contains("enterprise_id", "collect_time");
        assertThat(params).containsValue(200L).containsValue(beginTime).containsValue(endTime);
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
     * 设备最新指标查询按设备和指标过滤。
     */
    @Test
    void queryDeviceLatestFiltersByDeviceAndMetric() {
        when(latestMapper.selectVoList(any())).thenReturn(List.of());

        latestService.queryDeviceLatest(10L, "PH");

        ArgumentCaptor<LambdaQueryWrapper<GisMonitorDataLatest>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(latestMapper).selectVoList(captor.capture());
        LambdaQueryWrapper<GisMonitorDataLatest> wrapper = captor.getValue();
        String sqlSegment = wrapper.getSqlSegment();
        Map<String, Object> params = wrapper.getParamNameValuePairs();

        assertThat(sqlSegment).contains("device_id", "metric_code", "ORDER BY");
        assertThat(params).containsValue(10L).containsValue("PH");
    }

    /**
     * 设备历史趋势查询按设备、指标和采集时间范围过滤。
     */
    @Test
    void queryDeviceHistoryFiltersByDeviceMetricAndCollectTimeRange() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 7, 21, 0, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 7, 21, 23, 59);
        when(historyMapper.selectVoPage(any(), any())).thenReturn(new Page<>());

        historyService.queryDeviceHistory(10L, "PH", beginTime, endTime, new PageQuery());

        ArgumentCaptor<LambdaQueryWrapper<GisMonitorDataHistory>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(historyMapper).selectVoPage(any(), captor.capture());
        LambdaQueryWrapper<GisMonitorDataHistory> wrapper = captor.getValue();
        String sqlSegment = wrapper.getSqlSegment();
        Map<String, Object> params = wrapper.getParamNameValuePairs();

        assertThat(sqlSegment).contains("device_id", "metric_code", "collect_time", "ORDER BY");
        assertThat(params).containsValue(10L).containsValue("PH").containsValue(beginTime).containsValue(endTime);
    }

    /**
     * 历史数据分页响应补齐设备对象。
     */
    @Test
    void historyPageFillsDeviceObject() {
        GisMonitorDataHistoryVo record = new GisMonitorDataHistoryVo();
        record.setDeviceId(11L);
        record.setEnterpriseId(21L);
        Page<GisMonitorDataHistoryVo> page = new Page<>();
        page.setRecords(List.of(record));
        page.setTotal(1);
        when(historyMapper.selectVoPage(any(), any())).thenReturn(page);
        GisMonitorDeviceVo device = device(11L, "DEV-011", "一号监测设备");
        GisEnterpriseVo enterprise = enterprise(21L, "一号企业");
        when(monitorDeviceMapper.selectVoByIds(List.of(11L))).thenReturn(List.of(device));
        when(enterpriseMapper.selectVoByIds(List.of(21L))).thenReturn(List.of(enterprise));

        Collection<GisMonitorDataHistoryVo> rows = historyService.queryPageList(new GisMonitorDataHistoryBo(), new PageQuery()).getRows();

        assertThat(rows).singleElement().satisfies(item -> {
            assertThat(item.getDevice()).isSameAs(device);
            assertThat(item.getDevice().getDeviceCode()).isEqualTo("DEV-011");
            assertThat(item.getDevice().getDeviceName()).isEqualTo("一号监测设备");
            assertThat(item.getEnterprise()).isSameAs(enterprise);
            assertThat(item.getEnterprise().getEnterpriseName()).isEqualTo("一号企业");
        });
    }

    /**
     * 最新数据分页响应补齐设备对象。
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
            assertThat(item.getDevice()).isSameAs(device);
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
}
