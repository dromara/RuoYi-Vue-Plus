package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.service.IGisDeviceMetricConfigService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * GIS设备指标配置控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/device-metric-config")
public class GisDeviceMetricConfigController extends BaseController {

    private final IGisDeviceMetricConfigService deviceMetricConfigService;

    /**
     * 查询设备指标配置列表。
     */
    @SaCheckPermission("gis:deviceMetricConfig:list")
    @GetMapping("/list")
    public R<PageResult<GisDeviceMetricConfigVo>> list(GisDeviceMetricConfigBo bo, PageQuery pageQuery) {
        return R.ok(deviceMetricConfigService.queryPageList(bo, pageQuery));
    }

    /**
     * 获取设备指标配置详情。
     *
     * @param metricConfigId 指标配置ID
     */
    @SaCheckPermission("gis:deviceMetricConfig:query")
    @GetMapping("/{metricConfigId}")
    public R<GisDeviceMetricConfigVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long metricConfigId) {
        return R.ok(deviceMetricConfigService.queryById(metricConfigId));
    }

    /**
     * 新增设备指标配置。
     */
    @SaCheckPermission("gis:deviceMetricConfig:add")
    @Log(title = "设备指标配置", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisDeviceMetricConfigBo bo) {
        return toAjax(deviceMetricConfigService.insertByBo(bo));
    }

    /**
     * 修改设备指标配置。
     */
    @SaCheckPermission("gis:deviceMetricConfig:edit")
    @Log(title = "设备指标配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisDeviceMetricConfigBo bo) {
        return toAjax(deviceMetricConfigService.updateByBo(bo));
    }

    /**
     * 修改设备指标配置状态。
     *
     * @param bo 设备指标配置（仅使用主键与状态）
     */
    @SaCheckPermission("gis:deviceMetricConfig:edit")
    @Log(title = "设备指标配置", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisDeviceMetricConfigBo bo) {
        return toAjax(deviceMetricConfigService.updateStatus(bo.getMetricConfigId(), bo.getStatus()));
    }

    /**
     * 删除设备指标配置。
     *
     * @param metricConfigIds 指标配置ID数组
     */
    @SaCheckPermission("gis:deviceMetricConfig:remove")
    @Log(title = "设备指标配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{metricConfigIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] metricConfigIds) {
        return toAjax(deviceMetricConfigService.deleteWithValidByIds(List.of(metricConfigIds), true));
    }
}
