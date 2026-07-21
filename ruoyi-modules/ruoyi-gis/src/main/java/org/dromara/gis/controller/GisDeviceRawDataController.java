package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisDeviceRawDataBo;
import org.dromara.gis.domain.vo.GisDeviceRawDataVo;
import org.dromara.gis.service.IGisDeviceRawDataService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GIS设备原始数据控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/device-raw-data")
public class GisDeviceRawDataController extends BaseController {

    private final IGisDeviceRawDataService deviceRawDataService;

    /**
     * 查询设备原始数据列表。
     */
    @SaCheckPermission("gis:deviceRawData:list")
    @GetMapping("/list")
    public R<PageResult<GisDeviceRawDataVo>> list(GisDeviceRawDataBo bo, PageQuery pageQuery) {
        return R.ok(deviceRawDataService.queryPageList(bo, pageQuery));
    }

    /**
     * 获取设备原始数据详情。
     *
     * @param rawDataId 原始数据ID
     */
    @SaCheckPermission("gis:deviceRawData:query")
    @GetMapping("/{rawDataId}")
    public R<GisDeviceRawDataVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long rawDataId) {
        return R.ok(deviceRawDataService.queryById(rawDataId));
    }
}
