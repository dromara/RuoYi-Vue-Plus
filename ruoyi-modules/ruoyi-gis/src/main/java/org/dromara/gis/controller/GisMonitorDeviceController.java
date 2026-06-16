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
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.service.IGisDeviceBindService;
import org.dromara.gis.service.IGisMonitorDeviceService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 监测设备控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/monitor-device")
public class GisMonitorDeviceController extends BaseController {

    private final IGisMonitorDeviceService monitorDeviceService;
    private final IGisDeviceBindService deviceBindService;

    /**
     * 查询监测设备列表。
     */
    @SaCheckPermission("gis:monitor-device:list")
    @GetMapping("/list")
    public R<PageResult<GisMonitorDeviceVo>> list(GisMonitorDeviceBo bo, PageQuery pageQuery) {
        return R.ok(monitorDeviceService.queryPageList(bo, pageQuery));
    }

    /**
     * 获取监测设备详情。
     *
     * @param deviceId 设备ID
     */
    @SaCheckPermission("gis:monitor-device:query")
    @GetMapping("/{deviceId}")
    public R<GisMonitorDeviceVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long deviceId) {
        return R.ok(monitorDeviceService.queryById(deviceId));
    }

    /**
     * 新增监测设备。
     */
    @SaCheckPermission("gis:monitor-device:add")
    @Log(title = "监测设备", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisMonitorDeviceBo bo) {
        return toAjax(monitorDeviceService.insertByBo(bo));
    }

    /**
     * 修改监测设备。
     */
    @SaCheckPermission("gis:monitor-device:edit")
    @Log(title = "监测设备", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisMonitorDeviceBo bo) {
        return toAjax(monitorDeviceService.updateByBo(bo));
    }

    /**
     * 修改监测设备状态。
     */
    @SaCheckPermission("gis:monitor-device:status")
    @Log(title = "监测设备", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisMonitorDeviceBo bo) {
        return toAjax(monitorDeviceService.updateStatus(bo.getDeviceId(), bo.getStatus()));
    }

    /**
     * 删除监测设备。
     *
     * @param deviceIds 设备ID数组
     */
    @SaCheckPermission("gis:monitor-device:remove")
    @Log(title = "监测设备", businessType = BusinessType.DELETE)
    @DeleteMapping("/{deviceIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] deviceIds) {
        return toAjax(monitorDeviceService.deleteWithValidByIds(List.of(deviceIds), true));
    }

    /**
     * 查询设备绑定点位。
     *
     * @param deviceId 设备ID
     */
    @SaCheckPermission("gis:device-bind:list")
    @GetMapping("/{deviceId}/binds")
    public R<List<GisDeviceBindVo>> binds(@NotNull(message = "设备ID不能为空") @PathVariable Long deviceId) {
        return R.ok(deviceBindService.queryByDeviceId(deviceId));
    }
}
