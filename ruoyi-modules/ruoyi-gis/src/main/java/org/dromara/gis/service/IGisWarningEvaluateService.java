package org.dromara.gis.service;

import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;

/**
 * GIS预警规则计算Service接口。
 *
 * @author Liu Hao
 */
public interface IGisWarningEvaluateService {

    /**
     * 根据监测数据计算预警。
     *
     * @param history 历史监测数据
     */
    void evaluateMonitorData(GisMonitorDataHistoryVo history);
}
