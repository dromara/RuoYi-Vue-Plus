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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * 监测设备Mapper测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMonitorDeviceMapperTest {

    /**
     * 初始化实体表信息，供Lambda条件构造器解析列名。
     */
    @BeforeAll
    static void initTableInfo() {
        GisTestMyBatisPlusUtils.initTableInfo(GisMonitorDevice.class);
    }

    /**
     * 水质评估查询必须带回指标配置匹配所需的品牌与型号。
     */
    @Test
    void selectMonitorDevicesByIdsIncludesBrandAndModelForMetricConfigLookup() {
        GisMonitorDeviceMapper mapper = mock(GisMonitorDeviceMapper.class, CALLS_REAL_METHODS);
        doReturn(List.of()).when(mapper).selectList(any());

        mapper.selectMonitorDevicesByIds(List.of(10L));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaQueryWrapper<GisMonitorDevice>> captor =
            ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(mapper).selectList(captor.capture());
        String selectColumns = captor.getValue().getSqlSelect();

        assertThat(selectColumns)
            .as("缺少设备品牌或型号时，按品牌型号读取指标开关会退化为“配置缺失”，从而继续产出预警")
            .contains("device_brand", "device_model");
    }
}
