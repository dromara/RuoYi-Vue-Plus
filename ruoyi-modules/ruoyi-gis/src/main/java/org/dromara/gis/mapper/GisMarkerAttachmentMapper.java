package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMarkerAttachment;
import org.dromara.gis.domain.vo.GisMarkerAttachmentVo;

/**
 * GIS标注图片Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMarkerAttachmentMapper extends BaseMapperPlus<GisMarkerAttachment, GisMarkerAttachmentVo> {

    /**
     * 统计标注点图片数量。
     *
     * @param markerId 标注点ID
     * @return 图片数量
     */
    default Long countByMarkerId(Long markerId) {
        return selectCount(Wrappers.lambdaQuery(GisMarkerAttachment.class)
            .eq(GisMarkerAttachment::getMarkerId, markerId));
    }
}
