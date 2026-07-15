package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;

import java.time.LocalDateTime;

/**
 * GIS历史监测数据Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMonitorDataHistoryMapper extends BaseMapperPlus<GisMonitorDataHistory, GisMonitorDataHistoryVo> {

    /**
     * 判断监测数据是否重复。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @param collectTime 采集时间
     * @param sourceType 数据来源
     * @return true 表示重复
     */
    default boolean existsDuplicate(Long deviceId, String metricCode, LocalDateTime collectTime, String sourceType) {
        return exists(Wrappers.lambdaQuery(GisMonitorDataHistory.class)
            .eq(GisMonitorDataHistory::getDeviceId, deviceId)
            .eq(GisMonitorDataHistory::getMetricCode, metricCode)
            .eq(GisMonitorDataHistory::getCollectTime, collectTime)
            .eq(GisMonitorDataHistory::getSourceType, sourceType));
    }
}
