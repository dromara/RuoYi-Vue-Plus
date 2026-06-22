package org.dromara.gis.mapper;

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
}
