package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.tdengine.core.BaseTaosMapper;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaos;

/**
 * GIS历史监测数据TDengine Mapper。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMonitorDataHistoryTaosMapper extends BaseTaosMapper<GisMonitorDataHistoryTaos> {
}
