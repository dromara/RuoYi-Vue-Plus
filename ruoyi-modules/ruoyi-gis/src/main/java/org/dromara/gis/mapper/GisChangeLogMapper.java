package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisChangeLog;
import org.dromara.gis.domain.vo.GisChangeLogVo;

/**
 * GIS业务变更日志Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisChangeLogMapper extends BaseMapperPlus<GisChangeLog, GisChangeLogVo> {
}
