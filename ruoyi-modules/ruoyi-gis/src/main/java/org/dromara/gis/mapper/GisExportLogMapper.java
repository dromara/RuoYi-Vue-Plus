package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisExportLog;
import org.dromara.gis.domain.vo.GisExportLogVo;

/**
 * GIS导出日志Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisExportLogMapper extends BaseMapperPlus<GisExportLog, GisExportLogVo> {
}
