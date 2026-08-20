package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisInspectionRecord;
import org.dromara.gis.domain.vo.GisInspectionRecordVo;

/**
 * GIS检测记录Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisInspectionRecordMapper extends BaseMapperPlus<GisInspectionRecord, GisInspectionRecordVo> {
}
