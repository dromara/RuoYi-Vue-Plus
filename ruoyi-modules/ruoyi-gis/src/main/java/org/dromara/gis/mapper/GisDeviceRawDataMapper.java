package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.vo.GisDeviceRawDataVo;

/**
 * GIS设备原始数据Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisDeviceRawDataMapper extends BaseMapperPlus<GisDeviceRawData, GisDeviceRawDataVo> {
}
