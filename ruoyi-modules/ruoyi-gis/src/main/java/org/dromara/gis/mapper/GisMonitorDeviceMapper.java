package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;

/**
 * 监测设备Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMonitorDeviceMapper extends BaseMapperPlus<GisMonitorDevice, GisMonitorDeviceVo> {

    /**
     * 判断设备编号是否存在。
     *
     * @param deviceCode 设备编号
     * @param excludeId  排除的设备ID
     * @return true 表示存在
     */
    default boolean existsByDeviceCode(String deviceCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisMonitorDevice.class)
            .eq(GisMonitorDevice::getDeviceCode, deviceCode)
            .ne(excludeId != null, GisMonitorDevice::getDeviceId, excludeId));
    }
}
