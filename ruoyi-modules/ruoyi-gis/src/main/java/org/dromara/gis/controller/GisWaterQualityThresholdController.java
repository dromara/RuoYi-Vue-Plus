package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisWaterQualityThresholdBo;
import org.dromara.gis.domain.bo.GisWaterQualityThresholdManualCalcBo;
import org.dromara.gis.domain.bo.GisWaterQualityThresholdSampleBo;
import org.dromara.gis.domain.vo.GisWaterQualityThresholdManualCalcResultVo;
import org.dromara.gis.domain.vo.GisWaterQualityThresholdSampleVo;
import org.dromara.gis.domain.vo.GisWaterQualityThresholdVo;
import org.dromara.gis.enums.GisExportResultStatusEnum;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.gis.service.IGisWaterQualityThresholdService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 水质自适应阈值核查控制器。
 *
 * <p>只读：阈值由引擎按 30 天窗口滚动派生，不提供人工新增或修改。
 * 运维可以改的是算法口径参数（见 {@link GisWaterQualityWarningParamController}），
 * 而不是某台设备的阈值本身——手工改一条阈值会被下一次重算覆盖，
 * 与其给出一个会被冲掉的入口，不如只允许查看。</p>
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/water-quality-threshold")
public class GisWaterQualityThresholdController extends BaseController {

    private final IGisWaterQualityThresholdService thresholdService;
    private final GisAuditLogService auditLogService;

    /**
     * 分页查询阈值。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @SaCheckPermission("gis:waterQualityThreshold:list")
    @GetMapping("/list")
    public R<PageResult<GisWaterQualityThresholdVo>> list(GisWaterQualityThresholdBo bo, PageQuery pageQuery) {
        return R.ok(thresholdService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询阈值详情。
     *
     * @param thresholdId 阈值ID
     * @return 阈值详情
     */
    @SaCheckPermission("gis:waterQualityThreshold:query")
    @GetMapping("/{thresholdId}")
    public R<GisWaterQualityThresholdVo> queryById(@NotNull(message = "主键不能为空")
                                                   @PathVariable Long thresholdId) {
        return R.ok(thresholdService.queryById(thresholdId));
    }

    /**
     * 按用户指定的日期范围手动复算阈值。
     *
     * <p>自动计算仍由定时任务按 30 天滚动窗口执行；本接口只提供「指定窗口立即复算」的入口，
     * 两种方式共用同一套算法与落库链路。</p>
     *
     * @param bo 手动计算入参
     * @return 计算摘要
     */
    @SaCheckPermission("gis:waterQualityThreshold:manualCalc")
    @Log(title = "水质自适应阈值", businessType = BusinessType.UPDATE)
    @PostMapping("/manual-calculate")
    public R<GisWaterQualityThresholdManualCalcResultVo> manualCalculate(
        @Validated @RequestBody GisWaterQualityThresholdManualCalcBo bo) {
        return R.ok(thresholdService.manualCalculate(bo));
    }

    /**
     * 分页查询某阈值记录的样本明细。
     *
     * @param thresholdId 阈值ID
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 样本明细分页结果
     */
    @SaCheckPermission("gis:waterQualityThreshold:sample")
    @GetMapping("/{thresholdId}/samples")
    public R<PageResult<GisWaterQualityThresholdSampleVo>> samples(
        @NotNull(message = "主键不能为空") @PathVariable Long thresholdId,
        GisWaterQualityThresholdSampleBo bo, PageQuery pageQuery) {
        bo.setThresholdId(thresholdId);
        return R.ok(thresholdService.querySamplePageList(bo, pageQuery));
    }

    /**
     * 导出阈值。
     *
     * @param bo 查询条件
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:waterQualityThreshold:export")
    @Log(title = "水质自适应阈值", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisWaterQualityThresholdBo bo, HttpServletResponse response) {
        List<GisWaterQualityThresholdVo> list = thresholdService.queryList(bo);
        ExcelBuilder.of(list, GisWaterQualityThresholdVo.class).sheetName("水质自适应阈值").toResponse(response);
        auditLogService.recordExport("water-quality-threshold", bo, list.size(),
            GisExportResultStatusEnum.SUCCESS.getCode(), "导出水质自适应阈值");
    }
}
