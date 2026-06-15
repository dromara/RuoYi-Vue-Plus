package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisUserMarker;
import org.dromara.gis.domain.vo.GisUserMarkerVo;

/**
 * GIS用户标注 数据层
 *
 * @author Liu Hao
 */
@Mapper
public interface GisUserMarkerMapper extends BaseMapperPlus<GisUserMarker, GisUserMarkerVo> {

    /**
     * 判断标注编号是否已存在。
     *
     * @param markerCode 标注编号
     * @param markerId 排除的标注ID
     * @return true 已存在，false 不存在
     */
    default boolean existsByMarkerCode(String markerCode, Long markerId) {
        return this.lambda()
            .eq(GisUserMarker::getMarkerCode, markerCode)
            .ne(markerId != null, GisUserMarker::getMarkerId, markerId)
            .exists();
    }
}
