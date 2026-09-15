package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisDeviceCollectTask;
import org.dromara.gis.domain.vo.GisDeviceCollectTaskVo;
import org.dromara.gis.enums.GisDeviceCollectModeEnum;

import java.time.LocalDateTime;
import java.util.List;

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

    /**
     * 查询到期的主动拉取任务。
     *
     * <p>{@code next_collect_time} 为空视为「从未采集过」，立即到期。
     * 调用方需按 {@code access_config_id} 分组后单次抓取，避免逐任务发请求。</p>
     *
     * @param now 当前时刻
     * @return 到期任务列表
     */
    default List<GisDeviceCollectTaskVo> selectDuePullTasks(LocalDateTime now) {
        return selectVoList(Wrappers.lambdaQuery(GisDeviceCollectTask.class)
            .eq(GisDeviceCollectTask::getEnabled, "0")
            .eq(GisDeviceCollectTask::getStatus, "0")
            .eq(GisDeviceCollectTask::getCollectMode, GisDeviceCollectModeEnum.PULL.getCode())
            .and(wrapper -> wrapper
                .isNull(GisDeviceCollectTask::getNextCollectTime)
                .or()
                .le(GisDeviceCollectTask::getNextCollectTime, now))
            .orderByAsc(GisDeviceCollectTask::getTaskId));
    }

    /**
     * 回写一次采集结果。
     *
     * <p>用 {@code set} 显式赋值而非空值穿透，是为了让备注能被清空或改写，
     * 而不是在字段为 null 时被忽略、留下上一次的失败说明。</p>
     *
     * @param taskId          任务ID
     * @param lastCollectTime 最近采集时间
     * @param nextCollectTime 下次采集时间
     * @param lastResultStatus 采集结果状态
     * @param remark          结果说明
     * @return 更新行数
     */
    default int updateCollectResult(Long taskId, LocalDateTime lastCollectTime, LocalDateTime nextCollectTime,
                                    String lastResultStatus, String remark) {
        return update(new GisDeviceCollectTask(), Wrappers.lambdaUpdate(GisDeviceCollectTask.class)
            .eq(GisDeviceCollectTask::getTaskId, taskId)
            .set(GisDeviceCollectTask::getLastCollectTime, lastCollectTime)
            .set(GisDeviceCollectTask::getNextCollectTime, nextCollectTime)
            .set(GisDeviceCollectTask::getLastResultStatus, lastResultStatus)
            .set(GisDeviceCollectTask::getRemark, remark));
    }
}
