package org.dromara.gis.mapper;

import cn.hutool.core.collection.CollUtil;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.gis.domain.GisMarkerAttachment;
import org.dromara.gis.domain.vo.GisMarkerAttachmentVo;

import java.util.Collection;

/**
 * GIS标注附件 数据层
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMarkerAttachmentMapper extends BaseMapperPlus<GisMarkerAttachment, GisMarkerAttachmentVo> {

    /**
     * 统计标注附件数量。
     *
     * @param markerId 标注ID
     * @return 附件数量
     */
    default long countByMarkerId(Long markerId) {
        return this.selectCount(QueryBuilder.lambda(GisMarkerAttachment.class)
            .eq(GisMarkerAttachment::getMarkerId, markerId)
            .build());
    }

    /**
     * 批量删除标注附件。
     *
     * @param markerIds 标注ID集合
     * @return 影响行数
     */
    default int deleteByMarkerIds(Collection<Long> markerIds) {
        if (CollUtil.isEmpty(markerIds)) {
            return 0;
        }
        return this.delete(QueryBuilder.lambda(GisMarkerAttachment.class)
            .inIfNotEmpty(GisMarkerAttachment::getMarkerId, markerIds)
            .build());
    }
}
