package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMapLegend;
import org.dromara.gis.domain.vo.GisMapLegendVo;

/**
 * GIS地图图例配置 数据层
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMapLegendMapper extends BaseMapperPlus<GisMapLegend, GisMapLegendVo> {
}
