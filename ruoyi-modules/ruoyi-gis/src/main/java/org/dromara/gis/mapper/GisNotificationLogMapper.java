package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisNotificationLog;
import org.dromara.gis.domain.vo.GisNotificationLogVo;

/**
 * GIS通知日志Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisNotificationLogMapper extends BaseMapperPlus<GisNotificationLog, GisNotificationLogVo> {
}
