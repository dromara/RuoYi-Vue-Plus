package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisDeviceStatusLog;
import org.dromara.gis.domain.vo.GisDeviceStatusLogVo;

/**
 * GIS设备状态日志Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisDeviceStatusLogMapper extends BaseMapperPlus<GisDeviceStatusLog, GisDeviceStatusLogVo> {
}
