package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisDeviceStatusLog;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.vo.GisDashboardRealtimeEventVo;
import org.dromara.gis.domain.vo.GisDeviceStatusLogVo;

import java.util.List;

/**
 * GIS设备状态日志Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisDeviceStatusLogMapper extends BaseMapperPlus<GisDeviceStatusLog, GisDeviceStatusLogVo> {

    /**
     * 查询设备状态实时动态。
     *
     * @param bo 查询条件
     * @return 实时动态
     */
    default List<GisDashboardRealtimeEventVo> selectRecentEvents(GisDashboardQueryBo bo) {
        return selectList(Wrappers.lambdaQuery(GisDeviceStatusLog.class)
                .ge(bo != null && bo.getBeginTime() != null, GisDeviceStatusLog::getChangeTime, bo == null ? null : bo.getBeginTime())
                .le(bo != null && bo.getEndTime() != null, GisDeviceStatusLog::getChangeTime, bo == null ? null : bo.getEndTime())
                .orderByDesc(GisDeviceStatusLog::getChangeTime)
                .last("limit 10"))
            .stream()
            .map(log -> event(log))
            .toList();
    }

    /**
     * 转换状态日志事件。
     *
     * @param log 状态日志
     * @return 实时动态
     */
    default GisDashboardRealtimeEventVo event(GisDeviceStatusLog log) {
        GisDashboardRealtimeEventVo event = new GisDashboardRealtimeEventVo();
        event.setEventType("DEVICE_STATUS");
        event.setEventTitle("设备状态变化");
        event.setEventContent(log.getBeforeStatus() + " -> " + log.getAfterStatus());
        event.setEventLevel(log.getAfterStatus());
        event.setEventTime(log.getChangeTime());
        event.setBizId(log.getStatusLogId());
        return event;
    }
}
