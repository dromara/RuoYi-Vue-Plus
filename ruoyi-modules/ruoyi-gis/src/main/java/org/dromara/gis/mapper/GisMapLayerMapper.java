package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMapLayer;
import org.dromara.gis.domain.vo.GisMapLayerVo;

/**
 * GIS地图图层配置 数据层
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMapLayerMapper extends BaseMapperPlus<GisMapLayer, GisMapLayerVo> {
}
