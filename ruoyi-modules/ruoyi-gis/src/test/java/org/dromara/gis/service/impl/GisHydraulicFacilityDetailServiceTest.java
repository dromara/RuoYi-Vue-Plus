package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceBriefVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisHydraulicFacilityService;
import org.dromara.gis.service.IGisMonitorDataLatestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 水利设施聚合详情查询服务测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisHydraulicFacilityDetailServiceTest {

    private IGisHydraulicFacilityService hydraulicFacilityService;
    private GisDeviceBindMapper deviceBindMapper;
    private GisMonitorDeviceMapper monitorDeviceMapper;
    private IGisMonitorDataLatestService latestService;
    private GisHydraulicFacilityDetailService service;

    /**
     * 初始化测试依赖。
     */
    @BeforeEach
    void setUp() {
        hydraulicFacilityService = mock(IGisHydraulicFacilityService.class);
        deviceBindMapper = mock(GisDeviceBindMapper.class);
        monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
        latestService = mock(IGisMonitorDataLatestService.class);
        service = new GisHydraulicFacilityDetailService(hydraulicFacilityService, deviceBindMapper, monitorDeviceMapper, latestService);
    }

    /**
     * 详情按设备类型分组并过滤重复和禁用设备。
     */
    @Test
    void queryDetailGroupsEnabledDevicesByType() {
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(10L);
        river.setRiverCode("RV-001");
        river.setRiverName("一号河道");
        river.setBoundaryJson("{\"type\":\"Polygon\"}");
        river.setContactPerson("张三");
        river.setLength(12.5);
        GisHydraulicFacilityVo facility = new GisHydraulicFacilityVo();
        facility.setFacilityId(100L);
        facility.setFacilityName("一号泵站");
        facility.setRiverId(10L);
        facility.setRiver(river);
        when(hydraulicFacilityService.queryById(100L)).thenReturn(facility);

        when(deviceBindMapper.selectEnabledByTarget("HYDRAULIC_FACILITY", 100L)).thenReturn(List.of(
            bind(1L), bind(1L), bind(2L), bind(3L), bind(4L), bind(5L)
        ));
        when(monitorDeviceMapper.selectVoByIds(any())).thenReturn(List.of(
            device(1L, "PUMP_STATION", "0"),
            device(2L, "ELECTRIC_CABINET", "0"),
            device(3L, "VIDEO,PUMP_STATION", "0"),
            device(4L, "VIDEO", "1"),
            device(5L, "GATE", "0")
        ));
        when(latestService.queryDeviceLatest(any(), any(), org.mockito.ArgumentMatchers.eq("MINUTE")))
            .thenAnswer(invocation -> List.of(metric(invocation.getArgument(0))));

        var result = service.queryDetail(100L);

        assertThat(result.getFacility()).isSameAs(facility);
        assertThat(result.getFacility().getRiver()).isNull();
        assertThat(result.getFacility().getRiverBrief()).isNotNull()
            .satisfies(brief -> {
                assertThat(brief.getRiverId()).isEqualTo(10L);
                assertThat(brief.getRiverCode()).isEqualTo("RV-001");
                assertThat(brief.getRiverName()).isEqualTo("一号河道");
            });
        assertThat(result.getPumps()).extracting(item -> item.getDevice().getDeviceId()).containsExactly(1L, 3L);
        assertThat(result.getElectricCabinets()).extracting(item -> item.getDevice().getDeviceId()).containsExactly(2L);
        assertThat(result.getVideos()).extracting(item -> item.getDevice().getDeviceId()).containsExactly(3L);
        assertThat(result.getGates()).extracting(item -> item.getDevice().getDeviceId()).containsExactly(5L);
        assertThat(result.getPumps()).allSatisfy(item -> assertThat(item.getMetrics()).hasSize(1));
        assertThat(result.getElectricCabinets()).allSatisfy(item -> assertThat(item.getMetrics()).hasSize(1));
        assertThat(result.getVideos()).allSatisfy(item -> assertThat(item.getMetrics()).hasSize(1));
        assertThat(result.getGates()).allSatisfy(item -> assertThat(item.getMetrics()).hasSize(1));
        assertThat(result.getPumps()).allSatisfy(item -> {
            assertThat(item.getDevice()).isInstanceOf(GisMonitorDeviceBriefVo.class);
            assertThat(item.getMetrics()).allSatisfy(metric -> {
                assertThat(metric).isInstanceOf(org.dromara.gis.domain.vo.GisMonitorMetricBriefVo.class);
                assertThat(metric.getMetricCode()).isEqualTo("FLOW");
                assertThat(metric.getMetricValue()).isEqualTo("1.0");
            });
        });
        verify(latestService, times(1)).queryDeviceLatest(1L, null, "MINUTE");
        verify(latestService, times(1)).queryDeviceLatest(2L, null, "MINUTE");
        verify(latestService, times(1)).queryDeviceLatest(3L, null, "MINUTE");
        verify(latestService, times(1)).queryDeviceLatest(5L, null, "MINUTE");
    }

    /**
     * 设备没有最新指标时仍保留设备项并返回空指标列表。
     */
    @Test
    void queryDetailKeepsDeviceWhenLatestMetricsAreEmpty() {
        GisHydraulicFacilityVo facility = new GisHydraulicFacilityVo();
        facility.setFacilityId(100L);
        when(hydraulicFacilityService.queryById(100L)).thenReturn(facility);
        when(deviceBindMapper.selectEnabledByTarget("HYDRAULIC_FACILITY", 100L)).thenReturn(List.of(bind(1L)));
        when(monitorDeviceMapper.selectVoByIds(any())).thenReturn(List.of(device(1L, "PUMP_STATION", "0")));
        when(latestService.queryDeviceLatest(1L, null, "MINUTE")).thenReturn(List.of());

        var result = service.queryDetail(100L);

        assertThat(result.getPumps()).singleElement().satisfies(item -> {
            assertThat(item.getDevice().getDeviceId()).isEqualTo(1L);
            assertThat(item.getMetrics()).isEmpty();
        });
    }

    /**
     * 设施不存在时返回明确业务异常。
     */
    @Test
    void queryDetailRejectsMissingFacility() {
        when(hydraulicFacilityService.queryById(100L)).thenReturn(null);

        assertThatThrownBy(() -> service.queryDetail(100L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("水利设施不存在");
    }

    /**
     * 构造设备绑定响应。
     *
     * @param deviceId 设备ID
     * @return 设备绑定响应
     */
    private GisDeviceBindVo bind(Long deviceId) {
        GisDeviceBindVo bind = new GisDeviceBindVo();
        bind.setDeviceId(deviceId);
        return bind;
    }

    /**
     * 构造监测设备响应。
     *
     * @param deviceId 设备ID
     * @param deviceType 设备类型
     * @param status 设备状态
     * @return 监测设备响应
     */
    private GisMonitorDeviceVo device(Long deviceId, String deviceType, String status) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(deviceId);
        device.setDeviceCode("DEV-" + deviceId);
        device.setDeviceType(deviceType);
        device.setStatus(status);
        return device;
    }

    /**
     * 构造最新指标响应。
     *
     * @param deviceId 设备ID
     * @return 最新指标
     */
    private GisMonitorDataLatestVo metric(Long deviceId) {
        GisMonitorDataLatestVo metric = new GisMonitorDataLatestVo();
        metric.setLatestId(1000L);
        metric.setDeviceId(deviceId);
        metric.setEnterpriseId(900L);
        metric.setTargetType("HYDRAULIC_FACILITY");
        metric.setTargetId(100L);
        metric.setSourceType("MANUAL");
        metric.setRawDataId(800L);
        metric.setDataStatus("NORMAL");
        metric.setMetricCode("FLOW");
        metric.setMetricValue("1.0");
        return metric;
    }
}
