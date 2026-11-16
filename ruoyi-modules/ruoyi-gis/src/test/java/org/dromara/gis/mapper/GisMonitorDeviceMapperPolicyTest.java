package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisMonitorDevice;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

/**
 * 监测设备Mapper查询条件策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMonitorDeviceMapperPolicyTest {

    @BeforeAll
    static void initTableInfo() {
        GisTestMyBatisPlusUtils.initTableInfo(GisMonitorDevice.class);
    }

    @Test
    void healthStatusRefreshExcludesVideoDevices() {
        GisMonitorDeviceMapper mapper = mock(GisMonitorDeviceMapper.class, CALLS_REAL_METHODS);
        ArgumentCaptor<LambdaQueryWrapper<GisMonitorDevice>> captor =
            ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        doReturn(List.of()).when(mapper).selectList(captor.capture());

        mapper.selectAllForHealthStatusRefresh();

        String sql = captor.getValue().getSqlSegment();
        assertThat(sql)
            .as("按采集时间刷新必须排除视频设备，否则会把摄像机反复打回离线")
            .contains("device_type");
        assertThat(captor.getValue().getParamNameValuePairs().values())
            .as("排除条件要带 device_type is null 分支，find_in_set 对 NULL 返回 NULL")
            .isEmpty();
        assertThat(sql).contains("IS NULL").contains("find_in_set");
    }

    @Test
    void videoStatusRefreshSelectsEnabledVideoDevicesOnly() {
        GisMonitorDeviceMapper mapper = mock(GisMonitorDeviceMapper.class, CALLS_REAL_METHODS);
        ArgumentCaptor<LambdaQueryWrapper<GisMonitorDevice>> captor =
            ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        doReturn(List.of()).when(mapper).selectList(captor.capture());

        mapper.selectVideoDevicesForStatusRefresh();

        String sql = captor.getValue().getSqlSegment();
        assertThat(sql).contains("status").contains("find_in_set('VIDEO', device_type)");
        assertThat(captor.getValue().getParamNameValuePairs().values())
            .as("启用条件走参数绑定，VIDEO 直接内联在 apply 里")
            .contains("0");
    }
}
