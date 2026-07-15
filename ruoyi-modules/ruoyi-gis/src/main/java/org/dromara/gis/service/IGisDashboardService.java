package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.vo.GisDashboardChartItemVo;
import org.dromara.gis.domain.vo.GisDashboardRealtimeEventVo;
import org.dromara.gis.domain.vo.GisDashboardSummaryVo;
import org.dromara.gis.domain.vo.GisDashboardTrendPointVo;

import java.util.List;

/**
 * GIS监测看板Service接口。
 *
 * @author Liu Hao
 */
public interface IGisDashboardService {

    /** 查询核心指标。 */
    GisDashboardSummaryVo summary(GisDashboardQueryBo bo);
    /** 查询预警等级分布。 */
    List<GisDashboardChartItemVo> warningLevel(GisDashboardQueryBo bo);
    /** 查询预警趋势。 */
    List<GisDashboardTrendPointVo> warningTrend(GisDashboardQueryBo bo);
    /** 查询设备状态分布。 */
    List<GisDashboardChartItemVo> deviceStatus(GisDashboardQueryBo bo);
    /** 查询排水排行。 */
    List<GisDashboardChartItemVo> drainageRank(GisDashboardQueryBo bo);
    /** 查询实时动态。 */
    List<GisDashboardRealtimeEventVo> realtimeEvents(GisDashboardQueryBo bo);
    /** 查询地图态势。 */
    List<GisDashboardChartItemVo> mapStatus(GisDashboardQueryBo bo);
}
