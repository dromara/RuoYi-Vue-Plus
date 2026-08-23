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
import org.dromara.gis.domain.bo.GisDeviceControlActionBo;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.service.IGisDeviceControlActionService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS设备控制动作配置控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/device-control-action")
public class GisDeviceControlActionController extends BaseController {

    private final IGisDeviceControlActionService actionService;

    /** 查询设备控制动作配置列表。 */
    @SaCheckPermission("gis:deviceControlAction:list")
    @GetMapping("/list")
    public R<PageResult<GisDeviceControlActionVo>> list(GisDeviceControlActionBo bo, PageQuery pageQuery) {
        return R.ok(actionService.queryPageList(bo, pageQuery));
    }

    /** 获取设备控制动作配置详情。 */
    @SaCheckPermission("gis:deviceControlAction:query")
    @GetMapping("/{actionConfigId}")
    public R<GisDeviceControlActionVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long actionConfigId) {
        return R.ok(actionService.queryById(actionConfigId));
    }

    /** 新增设备控制动作配置。 */
    @SaCheckPermission("gis:deviceControlAction:add")
    @Log(title = "设备控制动作配置", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisDeviceControlActionBo bo) {
        return toAjax(actionService.insertByBo(bo));
    }

    /** 修改设备控制动作配置。 */
    @SaCheckPermission("gis:deviceControlAction:edit")
    @Log(title = "设备控制动作配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisDeviceControlActionBo bo) {
        return toAjax(actionService.updateByBo(bo));
    }

    /** 修改设备控制动作配置状态。 */
    @SaCheckPermission("gis:deviceControlAction:edit")
    @Log(title = "设备控制动作配置", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> changeStatus(@RequestBody GisDeviceControlActionBo bo) {
        return toAjax(actionService.updateStatus(bo.getActionConfigId(), bo.getStatus()));
    }

    /** 删除设备控制动作配置。 */
    @SaCheckPermission("gis:deviceControlAction:remove")
    @Log(title = "设备控制动作配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{actionConfigIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] actionConfigIds) {
        return toAjax(actionService.deleteWithValidByIds(List.of(actionConfigIds), true));
    }
}
