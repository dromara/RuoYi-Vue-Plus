package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisPipelineOperationRecord;
import org.dromara.gis.domain.vo.GisPipelineOperationRecordVo;

/**
 * GIS管网运维记录Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisPipelineOperationRecordMapper extends BaseMapperPlus<GisPipelineOperationRecord, GisPipelineOperationRecordVo> {
}
