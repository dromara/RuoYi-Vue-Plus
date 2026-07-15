package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisDeviceCollectTask;
import org.dromara.gis.domain.vo.GisDeviceCollectTaskVo;

/**
 * GIS设备采集任务Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisDeviceCollectTaskMapper extends BaseMapperPlus<GisDeviceCollectTask, GisDeviceCollectTaskVo> {

    /**
     * 判断任务编号是否存在。
     *
     * @param taskCode 任务编号
     * @param excludeId 排除的任务ID
     * @return true 表示存在
     */
    default boolean existsByTaskCode(String taskCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisDeviceCollectTask.class)
            .eq(GisDeviceCollectTask::getTaskCode, taskCode)
            .ne(excludeId != null, GisDeviceCollectTask::getTaskId, excludeId));
    }

    /**
     * 查询设备启用采集任务中的最小采集间隔。
     *
     * @param deviceId 设备ID
     * @return 最小采集间隔秒数
     */
    default Integer selectMinEnabledIntervalByDeviceId(Long deviceId) {
        GisDeviceCollectTask task = selectOne(Wrappers.lambdaQuery(GisDeviceCollectTask.class)
            .select(GisDeviceCollectTask::getCollectInterval)
            .eq(GisDeviceCollectTask::getDeviceId, deviceId)
            .eq(GisDeviceCollectTask::getEnabled, "0")
            .eq(GisDeviceCollectTask::getStatus, "0")
            .orderByAsc(GisDeviceCollectTask::getCollectInterval)
            .last("limit 1"));
        return task == null ? null : task.getCollectInterval();
    }
}
