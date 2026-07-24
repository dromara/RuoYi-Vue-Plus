package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.vo.GisDashboardChartItemVo;
import org.dromara.gis.domain.vo.GisDashboardRealtimeEventVo;
import org.dromara.gis.domain.vo.GisDashboardSummaryVo;
import org.dromara.gis.domain.vo.GisDashboardTrendPointVo;
import org.dromara.gis.service.IGisDashboardService;
import org.dromara.gis.service.cache.GisDashboardCacheService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * GIS监测看板Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDashboardServiceImpl implements IGisDashboardService {

    private final GisDashboardCacheService dashboardCacheService;

    /**
     * 查询核心指标。
     *
     * @param bo 查询条件
     * @return 核心指标
     */
    @Override
    public GisDashboardSummaryVo summary(GisDashboardQueryBo bo) {
        return dashboardCacheService.summary(bo);
    }

    /**
     * 查询预警等级分布。
     *
     * @param bo 查询条件
     * @return 图表项
     */
    @Override
    public List<GisDashboardChartItemVo> warningLevel(GisDashboardQueryBo bo) {
        return dashboardCacheService.warningLevel(bo).getItems();
    }

    /**
     * 查询预警趋势。
     *
     * @param bo 查询条件
     * @return 趋势点
     */
    @Override
    public List<GisDashboardTrendPointVo> warningTrend(GisDashboardQueryBo bo) {
        return dashboardCacheService.warningTrend(bo).getItems();
    }

    /**
     * 查询设备状态分布。
     *
     * @param bo 查询条件
     * @return 图表项
     */
    @Override
    public List<GisDashboardChartItemVo> deviceStatus(GisDashboardQueryBo bo) {
        return dashboardCacheService.deviceStatus(bo).getItems();
    }

    /**
     * 查询排水排行。
     *
     * @param bo 查询条件
     * @return 图表项
     */
    @Override
    public List<GisDashboardChartItemVo> drainageRank(GisDashboardQueryBo bo) {
        return dashboardCacheService.drainageRank(bo).getItems();
    }

    /**
     * 查询实时动态。
     *
     * @param bo 查询条件
     * @return 实时动态
     */
    @Override
    public List<GisDashboardRealtimeEventVo> realtimeEvents(GisDashboardQueryBo bo) {
        return dashboardCacheService.realtimeEvents(bo);
    }

    /**
     * 查询地图态势。
     *
     * @param bo 查询条件
     * @return 图表项
     */
    @Override
    public List<GisDashboardChartItemVo> mapStatus(GisDashboardQueryBo bo) {
        return dashboardCacheService.mapStatus(bo).getItems();
    }
}
