package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.control.state.GisDeviceStateConfirmationAdapterRegistry;
import org.dromara.gis.domain.vo.GisStateConfirmationAdapterVo;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS设备状态确认适配器控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/state-confirmation-adapter")
public class GisStateConfirmationAdapterController extends BaseController {

    private final GisDeviceStateConfirmationAdapterRegistry adapterRegistry;

    /**
     * 查询已注册的状态确认适配器列表，支持按名称或编码模糊筛选。
     *
     * @param name 适配器名称关键字
     * @param code 适配器编码关键字
     * @return 状态确认适配器列表
     */
    @SaCheckPermission("gis:deviceControlAction:list")
    @GetMapping("/list")
    public R<List<GisStateConfirmationAdapterVo>> list(
        @RequestParam(required = false) String name,
        @RequestParam(required = false) String code) {
        return R.ok(adapterRegistry.list(name, code));
    }
}
