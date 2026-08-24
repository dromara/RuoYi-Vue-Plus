package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisDeviceBind;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.enums.GisDeviceBindStatusEnum;

import java.util.List;

/**
 * 设备点位绑定关系Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisDeviceBindMapper extends BaseMapperPlus<GisDeviceBind, GisDeviceBindVo> {

    /**
     * 判断设备与业务点位是否存在有效绑定。
     *
     * @param deviceId   设备ID
     * @param targetType 绑定对象类型
     * @param targetId   绑定对象ID
     * @param excludeId  排除的绑定ID
     * @return true 表示存在
     */
    default boolean existsEnabledBind(Long deviceId, String targetType, Long targetId, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisDeviceBind.class)
            .eq(GisDeviceBind::getDeviceId, deviceId)
            .eq(GisDeviceBind::getTargetType, targetType)
            .eq(GisDeviceBind::getTargetId, targetId)
            .eq(GisDeviceBind::getBindStatus, GisDeviceBindStatusEnum.ENABLED.getCode())
            .ne(excludeId != null, GisDeviceBind::getBindId, excludeId));
    }

    /**
     * 按设备统计有效绑定数量。
     *
     * @param deviceId 设备ID
     * @return 有效绑定数量
     */
    default Long countEnabledByDeviceId(Long deviceId) {
        return selectCount(Wrappers.lambdaQuery(GisDeviceBind.class)
            .eq(GisDeviceBind::getDeviceId, deviceId)
            .eq(GisDeviceBind::getBindStatus, GisDeviceBindStatusEnum.ENABLED.getCode()));
    }

    /**
     * 按业务点位统计有效绑定数量。
     *
     * @param targetType 绑定对象类型
     * @param targetId   绑定对象ID
     * @return 有效绑定数量
     */
    default Long countEnabledByTarget(String targetType, Long targetId) {
        return selectCount(Wrappers.lambdaQuery(GisDeviceBind.class)
            .eq(GisDeviceBind::getTargetType, targetType)
            .eq(GisDeviceBind::getTargetId, targetId)
            .eq(GisDeviceBind::getBindStatus, GisDeviceBindStatusEnum.ENABLED.getCode()));
    }

    /**
     * 按业务点位查询启用绑定列表。
     *
     * @param targetType 绑定对象类型
     * @param targetId   绑定对象ID
     * @return 启用绑定列表
     */
    default List<GisDeviceBindVo> selectEnabledByTarget(String targetType, Long targetId) {
        if (targetType == null || targetId == null) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisDeviceBind.class)
            .eq(GisDeviceBind::getTargetType, targetType)
            .eq(GisDeviceBind::getTargetId, targetId)
            .eq(GisDeviceBind::getBindStatus, GisDeviceBindStatusEnum.ENABLED.getCode()));
    }

    /**
     * 按设备查询启用绑定列表。
     *
     * @param deviceId 设备ID
     * @return 启用绑定列表
     */
    default List<GisDeviceBindVo> selectEnabledByDeviceId(Long deviceId) {
        if (deviceId == null) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisDeviceBind.class)
            .eq(GisDeviceBind::getDeviceId, deviceId)
            .eq(GisDeviceBind::getBindStatus, GisDeviceBindStatusEnum.ENABLED.getCode())
            .orderByDesc(GisDeviceBind::getBindTime)
            .orderByDesc(GisDeviceBind::getBindId));
    }

}
