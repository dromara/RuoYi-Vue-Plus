package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisWarningPopup;
import org.dromara.gis.domain.vo.GisWarningPopupVo;
import org.dromara.gis.enums.GisWarningPointStatusEnum;
import org.dromara.gis.enums.GisWarningPopupStatusEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 报警提示窗Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisWarningPopupMapper extends BaseMapperPlus<GisWarningPopup, GisWarningPopupVo> {

    /**
     * 查询某点位的活动提示窗。
     *
     * <p>同一设备同一时刻至多一个活动窗；多行时取最新一轮，避免历史脏数据导致重复开窗。</p>
     *
     * @param deviceId 设备ID
     * @return 活动提示窗，不存在时返回null
     */
    default GisWarningPopup selectActiveByDeviceId(Long deviceId) {
        if (deviceId == null) {
            return null;
        }
        return selectOne(Wrappers.lambdaQuery(GisWarningPopup.class)
            .eq(GisWarningPopup::getDeviceId, deviceId)
            .eq(GisWarningPopup::getPopupStatus, GisWarningPopupStatusEnum.ACTIVE.getCode())
            .orderByDesc(GisWarningPopup::getRoundNo)
            .last("limit 1"));
    }

    /**
     * 查询某点位最新一轮提示窗（含终态），用于推进轮次。
     *
     * @param deviceId 设备ID
     * @return 最新一轮提示窗，不存在时返回null
     */
    default GisWarningPopup selectLatestByDeviceId(Long deviceId) {
        if (deviceId == null) {
            return null;
        }
        return selectOne(Wrappers.lambdaQuery(GisWarningPopup.class)
            .eq(GisWarningPopup::getDeviceId, deviceId)
            .orderByDesc(GisWarningPopup::getRoundNo)
            .last("limit 1"));
    }

    /**
     * 查询全部活动提示窗。
     *
     * @return 活动提示窗列表，按最后更新时间倒序
     */
    default List<GisWarningPopup> selectActiveList() {
        return selectList(Wrappers.lambdaQuery(GisWarningPopup.class)
            .eq(GisWarningPopup::getPopupStatus, GisWarningPopupStatusEnum.ACTIVE.getCode())
            .orderByDesc(GisWarningPopup::getLatestUpdateTime));
    }

    /**
     * 按时间批量把上一周期的活动提示窗置为已过期。
     *
     * <p>以「最后更新时间早于重置边界」为判据而非逐设备遍历：设备停报后遗留的活动窗同样会被关闭。
     * 幂等——第二遍执行时已无 {@code ACTIVE} 行命中。</p>
     *
     * @param cutoff 重置边界时刻
     * @return 受影响行数
     */
    default int expireActiveBefore(LocalDateTime cutoff) {
        if (cutoff == null) {
            return 0;
        }
        return update(null, Wrappers.lambdaUpdate(GisWarningPopup.class)
            .eq(GisWarningPopup::getPopupStatus, GisWarningPopupStatusEnum.ACTIVE.getCode())
            .lt(GisWarningPopup::getLatestUpdateTime, cutoff)
            .set(GisWarningPopup::getPopupStatus, GisWarningPopupStatusEnum.EXPIRED.getCode())
            .set(GisWarningPopup::getPointStatus, GisWarningPointStatusEnum.NONE.getCode())
            .set(GisWarningPopup::getRemark, "跨重置周期自动刷新"));
    }
}
