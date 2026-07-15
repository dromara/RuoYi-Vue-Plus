package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisWarningProcessRecord;
import org.dromara.gis.domain.vo.GisWarningProcessRecordVo;

/**
 * GIS预警处置记录Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisWarningProcessRecordMapper extends BaseMapperPlus<GisWarningProcessRecord, GisWarningProcessRecordVo> {
}
