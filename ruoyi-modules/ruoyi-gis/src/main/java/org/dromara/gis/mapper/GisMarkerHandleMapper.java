package org.dromara.gis.mapper;

import cn.hutool.core.collection.CollUtil;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.gis.domain.GisMarkerHandle;
import org.dromara.gis.domain.vo.GisMarkerHandleVo;

import java.util.Collection;

/**
 * GIS标注处理记录 数据层
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMarkerHandleMapper extends BaseMapperPlus<GisMarkerHandle, GisMarkerHandleVo> {

    /**
     * 统计标注处理记录数量。
     *
     * @param markerId 标注ID
     * @return 处理记录数量
     */
    default long countByMarkerId(Long markerId) {
        return this.selectCount(QueryBuilder.lambda(GisMarkerHandle.class)
            .eq(GisMarkerHandle::getMarkerId, markerId)
            .build());
    }

    /**
     * 批量删除标注处理记录。
     *
     * @param markerIds 标注ID集合
     * @return 影响行数
     */
    default int deleteByMarkerIds(Collection<Long> markerIds) {
        if (CollUtil.isEmpty(markerIds)) {
            return 0;
        }
        return this.delete(QueryBuilder.lambda(GisMarkerHandle.class)
            .inIfNotEmpty(GisMarkerHandle::getMarkerId, markerIds)
            .build());
    }
}
