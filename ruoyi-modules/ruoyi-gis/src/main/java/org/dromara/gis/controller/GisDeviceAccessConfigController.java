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
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.service.IGisDeviceAccessConfigService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * GIS设备接入配置控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/device-access-config")
public class GisDeviceAccessConfigController extends BaseController {

    private final IGisDeviceAccessConfigService deviceAccessConfigService;

    /**
     * 查询设备接入配置列表。
     */
    @SaCheckPermission("gis:deviceAccessConfig:list")
    @GetMapping("/list")
    public R<PageResult<GisDeviceAccessConfigVo>> list(GisDeviceAccessConfigBo bo, PageQuery pageQuery) {
        return R.ok(deviceAccessConfigService.queryPageList(bo, pageQuery));
    }

    /**
     * 获取设备接入配置详情。
     *
     * @param configId 配置ID
     */
    @SaCheckPermission("gis:deviceAccessConfig:query")
    @GetMapping("/{configId}")
    public R<GisDeviceAccessConfigVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long configId) {
        return R.ok(deviceAccessConfigService.queryById(configId));
    }

    /**
     * 新增设备接入配置。
     */
    @SaCheckPermission("gis:deviceAccessConfig:add")
    @Log(title = "设备接入配置", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisDeviceAccessConfigBo bo) {
        return toAjax(deviceAccessConfigService.insertByBo(bo));
    }

    /**
     * 修改设备接入配置。
     */
    @SaCheckPermission("gis:deviceAccessConfig:edit")
    @Log(title = "设备接入配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisDeviceAccessConfigBo bo) {
        return toAjax(deviceAccessConfigService.updateByBo(bo));
    }

    /**
     * 修改设备接入配置状态。
     *
     * @param bo 设备接入配置（仅使用主键与状态）
     */
    @SaCheckPermission("gis:deviceAccessConfig:edit")
    @Log(title = "设备接入配置", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisDeviceAccessConfigBo bo) {
        return toAjax(deviceAccessConfigService.updateStatus(bo.getConfigId(), bo.getStatus()));
    }

    /**
     * 删除设备接入配置。
     *
     * @param configIds 配置ID数组
     */
    @SaCheckPermission("gis:deviceAccessConfig:remove")
    @Log(title = "设备接入配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{configIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] configIds) {
        return toAjax(deviceAccessConfigService.deleteWithValidByIds(List.of(configIds), true));
    }

    /**
     * 测试设备接入配置。
     *
     * @param configId 配置ID
     */
    @SaCheckPermission("gis:deviceAccessConfig:test")
    @Log(title = "设备接入配置", businessType = BusinessType.OTHER)
    @PostMapping("/{configId}/test")
    public R<Boolean> test(@PathVariable Long configId) {
        return R.ok(deviceAccessConfigService.testConnection(configId));
    }
}
