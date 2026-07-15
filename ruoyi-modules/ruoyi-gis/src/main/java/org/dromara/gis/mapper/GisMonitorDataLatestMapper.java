package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;

/**
 * GIS最新监测数据Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMonitorDataLatestMapper extends BaseMapperPlus<GisMonitorDataLatest, GisMonitorDataLatestVo> {

    /**
     * 按设备和指标编码查询最新数据。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @return 最新监测数据
     */
    default GisMonitorDataLatest selectByDeviceIdAndMetricCode(Long deviceId, String metricCode) {
        return selectOne(Wrappers.lambdaQuery(GisMonitorDataLatest.class)
            .eq(GisMonitorDataLatest::getDeviceId, deviceId)
            .eq(GisMonitorDataLatest::getMetricCode, metricCode));
    }
}
