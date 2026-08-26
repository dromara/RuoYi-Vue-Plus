package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.control.adapter.GisDeviceControlAdapterRegistry;
import org.dromara.gis.domain.vo.GisDeviceControlAdapterVo;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS设备控制协议适配器控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/control-adapter")
public class GisDeviceControlAdapterController extends BaseController {

    private final GisDeviceControlAdapterRegistry adapterRegistry;

    /**
     * 查询已注册的控制协议适配器列表，支持按名称或编码模糊筛选。
     *
     * @param name 适配器名称关键字
     * @param code 适配器编码关键字
     * @return 控制适配器列表
     */
    @SaCheckPermission("gis:deviceControlAction:list")
    @GetMapping("/list")
    public R<List<GisDeviceControlAdapterVo>> list(
        @RequestParam(required = false) String name,
        @RequestParam(required = false) String code) {
        return R.ok(adapterRegistry.list(name, code));
    }
}
