package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.vo.GisEmergencyPoolStatisticsVo;
import org.dromara.gis.domain.vo.GisEnterpriseStatisticsVo;
import org.dromara.gis.domain.vo.GisFacilityStatisticsVo;
import org.dromara.gis.domain.vo.GisOutfallStatisticsVo;
import org.dromara.gis.domain.vo.GisPipelineLengthStatisticsVo;
import org.dromara.gis.domain.vo.GisRiverStatisticsVo;
import org.dromara.gis.service.IGisStatisticsService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * GIS统计控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/statistics")
public class GisStatisticsController extends BaseController {

    private final IGisStatisticsService statisticsService;

    /**
     * 统计企业与排水户数据。
     *
     * @return 企业与排水户统计
     */
    @SaCheckPermission("gis:statistics:query")
    @GetMapping("/enterprise")
    public R<GisEnterpriseStatisticsVo> enterprise() {
        return R.ok(statisticsService.enterpriseStatistics());
    }

    /**
     * 按管网类型统计管网长度。
     *
     * @param pipelineType 管网类型（RAIN 雨水 / SEWAGE 污水）
     * @return 管网长度统计
     */
    @SaCheckPermission("gis:statistics:query")
    @GetMapping("/pipeline-length")
    public R<GisPipelineLengthStatisticsVo> pipelineLength(@NotBlank(message = "管网类型不能为空") @RequestParam String pipelineType) {
        return R.ok(statisticsService.pipelineLengthStatistics(pipelineType));
    }

    /**
     * 统计排口数据。
     *
     * @return 排口统计
     */
    @SaCheckPermission("gis:statistics:query")
    @GetMapping("/outfall")
    public R<GisOutfallStatisticsVo> outfall() {
        return R.ok(statisticsService.outfallStatistics());
    }

    /**
     * 统计河道数据。
     *
     * @return 河道统计
     */
    @SaCheckPermission("gis:statistics:query")
    @GetMapping("/river")
    public R<GisRiverStatisticsVo> river() {
        return R.ok(statisticsService.riverStatistics());
    }

    /**
     * 统计设施数据（雨水井、雨水篦、污水井、泵站、节制闸、监测设备数量）。
     *
     * @return 设施统计
     */
    @SaCheckPermission("gis:statistics:query")
    @GetMapping("/facility")
    public R<GisFacilityStatisticsVo> facility() {
        return R.ok(statisticsService.facilityStatistics());
    }

    /**
     * 统计应急池数据（公共/排水户应急池数量、总容量与可用容量合计）。
     *
     * @return 应急池统计
     */
    @SaCheckPermission("gis:statistics:query")
    @GetMapping("/emergency-pool")
    public R<GisEmergencyPoolStatisticsVo> emergencyPool() {
        return R.ok(statisticsService.emergencyPoolStatistics());
    }
}
