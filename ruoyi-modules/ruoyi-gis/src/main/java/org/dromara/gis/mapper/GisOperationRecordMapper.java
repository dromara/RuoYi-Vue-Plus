package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisOperationRecord;
import org.dromara.gis.domain.vo.GisOperationRecordVo;

/**
 * GIS要素运维记录Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisOperationRecordMapper extends BaseMapperPlus<GisOperationRecord, GisOperationRecordVo> {
}
