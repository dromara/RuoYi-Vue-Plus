package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;

/**
 * GIS监测数据统一写入Service接口。
 *
 * @author Liu Hao
 */
public interface IGisMonitorDataWriteService {

    /**
     * 写入监测数据。
     *
     * @param bo 监测数据写入请求
     * @return 历史监测数据
     */
    GisMonitorDataHistoryVo write(GisMonitorDataWriteBo bo);
}
