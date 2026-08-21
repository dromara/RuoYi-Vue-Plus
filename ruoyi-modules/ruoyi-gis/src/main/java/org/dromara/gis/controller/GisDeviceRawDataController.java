package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.gis.domain.bo.GisDeviceRawDataBo;
import org.dromara.gis.domain.vo.GisDeviceRawDataVo;
import org.dromara.gis.service.IGisDeviceRawDataService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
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

    /**
     * 按设备批量删除上报记录。
     *
     * @param deviceId 设备ID
     * @return 删除结果
     */
    @SaCheckPermission("gis:deviceRawData:remove")
    @Log(title = "设备上报记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/device/{deviceId}")
    public R<Void> removeByDevice(@NotNull(message = "设备ID不能为空") @PathVariable Long deviceId) {
        return toAjax(deviceRawDataService.deleteByDeviceId(deviceId));
    }

    /**
     * 按接入配置批量删除上报记录。
     *
     * @param configId 接入配置ID
     * @return 删除结果
     */
    @SaCheckPermission("gis:deviceRawData:remove")
    @Log(title = "设备上报记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/access-config/{configId}")
    public R<Void> removeByAccessConfig(@NotNull(message = "接入配置ID不能为空") @PathVariable Long configId) {
        return toAjax(deviceRawDataService.deleteByAccessConfigId(configId));
    }
}
