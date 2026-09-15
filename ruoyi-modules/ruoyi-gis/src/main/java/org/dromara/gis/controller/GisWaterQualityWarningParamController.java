package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisWaterQualityWarningParamBo;
import org.dromara.gis.domain.vo.GisWaterQualityWarningParamVo;
import org.dromara.gis.service.IGisWaterQualityWarningParamService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 水质报警规则算法参数控制器。
 *
 * <p>只提供查询与「改值」，不提供增删：参数的键、作用域与值类型是算法的结构，
 * 应由开发侧通过增量脚本维护，避免运维在界面上改出一个引擎无法解释的参数集。</p>
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/water-quality-warning-param")
public class GisWaterQualityWarningParamController extends BaseController {

    private final IGisWaterQualityWarningParamService paramService;

    /**
     * 查询算法参数列表。
     *
     * @param metricCode 指标编码筛选，{@code *} 为全局
     * @return 参数列表
     */
    @SaCheckPermission("gis:waterQualityWarningParam:list")
    @GetMapping("/list")
    public R<List<GisWaterQualityWarningParamVo>> list(
        @RequestParam(required = false) String metricCode) {
        return R.ok(paramService.queryList(metricCode));
    }

    /**
     * 修改参数值。
     *
     * @param bo 参数修改对象
     * @return 操作结果
     */
    @SaCheckPermission("gis:waterQualityWarningParam:edit")
    @Log(title = "水质报警算法参数", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisWaterQualityWarningParamBo bo) {
        return toAjax(paramService.updateParam(bo));
    }

    /**
     * 恢复参数为出厂默认值。
     *
     * @param paramId 参数ID
     * @return 操作结果
     */
    @SaCheckPermission("gis:waterQualityWarningParam:edit")
    @Log(title = "水质报警算法参数", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/reset/{paramId}")
    public R<Void> reset(@NotNull(message = "主键不能为空") @PathVariable Long paramId) {
        return toAjax(paramService.resetToDefault(paramId));
    }
}
