package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisImportLog;
import org.dromara.gis.domain.vo.GisImportLogVo;

/**
 * GIS导入日志Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisImportLogMapper extends BaseMapperPlus<GisImportLog, GisImportLogVo> {
}
