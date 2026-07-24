package org.dromara.gis.service.cache;

import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS设备指标配置缓存服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisDeviceMetricConfigCacheServiceTest {

    @Test
    void selectEnabledByDeviceBrandModelDelegatesToMapper() {
        GisDeviceMetricConfigMapper metricConfigMapper = mock(GisDeviceMetricConfigMapper.class);
        GisDeviceMetricConfigCacheService cacheService = new GisDeviceMetricConfigCacheService(metricConfigMapper);
        GisMonitorDeviceVo device = device("SCJ", "RTU01");
        when(metricConfigMapper.selectEnabledByDeviceBrandModel(any(GisMonitorDeviceVo.class)))
            .thenReturn(List.of(metric("FLOW")));

        List<GisDeviceMetricConfigVo> metrics = cacheService.selectEnabledByDeviceBrandModel(device).getItems();

        assertThat(metrics).extracting(GisDeviceMetricConfigVo::getMetricCode).containsExactly("FLOW");
        verify(metricConfigMapper).selectEnabledByDeviceBrandModel(any(GisMonitorDeviceVo.class));
    }

    @Test
    void selectEnabledByDeviceBrandModelReturnsEmptyWhenMapperReturnsNull() {
        GisDeviceMetricConfigMapper metricConfigMapper = mock(GisDeviceMetricConfigMapper.class);
        GisDeviceMetricConfigCacheService cacheService = new GisDeviceMetricConfigCacheService(metricConfigMapper);
        GisMonitorDeviceVo device = device("SCJ", "RTU01");
        when(metricConfigMapper.selectEnabledByDeviceBrandModel(any(GisMonitorDeviceVo.class))).thenReturn(null);

        List<GisDeviceMetricConfigVo> metrics = cacheService.selectEnabledByDeviceBrandModel(device).getItems();

        assertThat(metrics).isEmpty();
    }

    @Test
    void selectEnabledByBrandModelAndMetricCodeSkipsBlankArguments() {
        GisDeviceMetricConfigMapper metricConfigMapper = mock(GisDeviceMetricConfigMapper.class);
        GisDeviceMetricConfigCacheService cacheService = new GisDeviceMetricConfigCacheService(metricConfigMapper);

        GisDeviceMetricConfigVo metric = cacheService.selectEnabledByBrandModelAndMetricCode("", "RTU01", "FLOW");

        assertThat(metric).isNull();
        verify(metricConfigMapper, never()).selectEnabledByBrandModelAndMetricCode("", "RTU01", "FLOW");
    }

    private GisMonitorDeviceVo device(String deviceBrand, String deviceModel) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceBrand(deviceBrand);
        device.setDeviceModel(deviceModel);
        return device;
    }

    private GisDeviceMetricConfigVo metric(String metricCode) {
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setMetricCode(metricCode);
        return metric;
    }
}
