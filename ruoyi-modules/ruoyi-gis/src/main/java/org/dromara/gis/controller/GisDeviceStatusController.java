package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisDeviceStatusLogBo;
import org.dromara.gis.domain.vo.GisDeviceStatusLogVo;
import org.dromara.gis.service.IGisDeviceStatusLogService;
import org.dromara.gis.service.IGisMonitorDeviceService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * GIS设备状态控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/device-status")
public class GisDeviceStatusController extends BaseController {

    private final IGisDeviceStatusLogService statusLogService;
    private final IGisMonitorDeviceService monitorDeviceService;

    /**
     * 查询设备状态日志列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 设备状态日志分页列表
     */
    @SaCheckPermission("gis:device-status:query")
    @GetMapping("/log/list")
    public R<PageResult<GisDeviceStatusLogVo>> list(GisDeviceStatusLogBo bo, PageQuery pageQuery) {
        return R.ok(statusLogService.queryPageList(bo, pageQuery));
    }

    /**
     * 刷新设备健康状态。
     *
     * @param deviceId 设备ID
     * @return 是否刷新成功
     */
    @SaCheckPermission("gis:device-status:refresh")
    @Log(title = "设备状态", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/{deviceId}/refresh")
    public R<Boolean> refresh(@PathVariable Long deviceId) {
        return R.ok(monitorDeviceService.refreshHealthStatus(deviceId));
    }

    /**
     * 人工标记设备健康状态。
     *
     * @param deviceId 设备ID
     * @param bo 状态日志业务对象
     * @return 是否标记成功
     */
    @SaCheckPermission("gis:device-status:manual")
    @Log(title = "设备状态", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/{deviceId}/manual")
    public R<Boolean> manual(@PathVariable Long deviceId, @RequestBody GisDeviceStatusLogBo bo) {
        return R.ok(monitorDeviceService.markHealthStatus(deviceId, bo.getAfterStatus(), bo.getChangeReason()));
    }
}
