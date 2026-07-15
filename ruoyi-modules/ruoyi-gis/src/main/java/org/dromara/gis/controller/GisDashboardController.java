package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.vo.GisDashboardChartItemVo;
import org.dromara.gis.domain.vo.GisDashboardRealtimeEventVo;
import org.dromara.gis.domain.vo.GisDashboardSummaryVo;
import org.dromara.gis.domain.vo.GisDashboardTrendPointVo;
import org.dromara.gis.service.IGisDashboardService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS监测看板控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/dashboard")
public class GisDashboardController extends BaseController {

    private final IGisDashboardService dashboardService;

    /** 查询核心指标。 */
    @SaCheckPermission("gis:dashboard:query")
    @GetMapping("/summary")
    public R<GisDashboardSummaryVo> summary(GisDashboardQueryBo bo) {
        return R.ok(dashboardService.summary(bo));
    }

    /** 查询预警等级分布。 */
    @SaCheckPermission("gis:dashboard:query")
    @GetMapping("/warning-level")
    public R<List<GisDashboardChartItemVo>> warningLevel(GisDashboardQueryBo bo) {
        return R.ok(dashboardService.warningLevel(bo));
    }

    /** 查询预警趋势。 */
    @SaCheckPermission("gis:dashboard:query")
    @GetMapping("/warning-trend")
    public R<List<GisDashboardTrendPointVo>> warningTrend(GisDashboardQueryBo bo) {
        return R.ok(dashboardService.warningTrend(bo));
    }

    /** 查询设备状态分布。 */
    @SaCheckPermission("gis:dashboard:query")
    @GetMapping("/device-status")
    public R<List<GisDashboardChartItemVo>> deviceStatus(GisDashboardQueryBo bo) {
        return R.ok(dashboardService.deviceStatus(bo));
    }

    /** 查询排水排行。 */
    @SaCheckPermission("gis:dashboard:query")
    @GetMapping("/drainage-rank")
    public R<List<GisDashboardChartItemVo>> drainageRank(GisDashboardQueryBo bo) {
        return R.ok(dashboardService.drainageRank(bo));
    }

    /** 查询实时动态。 */
    @SaCheckPermission("gis:dashboard:query")
    @GetMapping("/realtime-events")
    public R<List<GisDashboardRealtimeEventVo>> realtimeEvents(GisDashboardQueryBo bo) {
        return R.ok(dashboardService.realtimeEvents(bo));
    }

    /** 查询地图态势。 */
    @SaCheckPermission("gis:dashboard:query")
    @GetMapping("/map-status")
    public R<List<GisDashboardChartItemVo>> mapStatus(GisDashboardQueryBo bo) {
        return R.ok(dashboardService.mapStatus(bo));
    }
}
