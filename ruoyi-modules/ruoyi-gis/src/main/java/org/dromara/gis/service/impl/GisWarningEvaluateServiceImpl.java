package org.dromara.gis.service.impl;

import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.service.IGisWarningEvaluateService;
import org.springframework.stereotype.Service;

/**
 * GIS预警规则计算Service业务层处理。
 *
 * @author Liu Hao
 */
@Service
public class GisWarningEvaluateServiceImpl implements IGisWarningEvaluateService {

    /**
     * 根据监测数据计算预警。
     *
     * @param history 历史监测数据
     */
    @Override
    public void evaluateMonitorData(GisMonitorDataHistoryVo history) {
        // Task 5 实现完整预警规则计算；当前阶段仅保留统一写入后的扩展入口。
    }
}
