package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMarkerProcessRecord;
import org.dromara.gis.domain.vo.GisMarkerProcessRecordVo;

/**
 * GIS标注处理记录Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMarkerProcessRecordMapper extends BaseMapperPlus<GisMarkerProcessRecord, GisMarkerProcessRecordVo> {
}
