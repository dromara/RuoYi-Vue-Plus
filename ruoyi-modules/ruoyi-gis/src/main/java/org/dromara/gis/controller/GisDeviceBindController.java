package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisDeviceBindBo;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.service.IGisDeviceBindService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 设备点位绑定关系控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/device-bind")
public class GisDeviceBindController extends BaseController {

    private final IGisDeviceBindService deviceBindService;

    /**
     * 查询设备点位绑定关系列表。
     */
    @SaCheckPermission("gis:device-bind:list")
    @GetMapping("/list")
    public R<PageResult<GisDeviceBindVo>> list(GisDeviceBindBo bo, PageQuery pageQuery) {
        return R.ok(deviceBindService.queryPageList(bo, pageQuery));
    }

    /**
     * 获取设备点位绑定关系详情。
     *
     * @param bindId 绑定ID
     */
    @SaCheckPermission("gis:device-bind:query")
    @GetMapping("/{bindId}")
    public R<GisDeviceBindVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long bindId) {
        return R.ok(deviceBindService.queryById(bindId));
    }

    /**
     * 新增设备点位绑定关系。
     */
    @SaCheckPermission("gis:device-bind:add")
    @Log(title = "设备点位绑定关系", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisDeviceBindBo bo) {
        return toAjax(deviceBindService.insertByBo(bo));
    }

    /**
     * 解除设备点位绑定关系。
     *
     * @param bindIds 绑定ID数组
     */
    @SaCheckPermission("gis:device-bind:remove")
    @Log(title = "设备点位绑定关系", businessType = BusinessType.DELETE)
    @DeleteMapping("/{bindIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] bindIds) {
        return toAjax(deviceBindService.unbindByIds(List.of(bindIds)));
    }

    /**
     * 按设备查询绑定点位。
     *
     * @param deviceId 设备ID
     */
    @SaCheckPermission("gis:device-bind:list")
    @GetMapping("/by-device/{deviceId}")
    public R<List<GisDeviceBindVo>> byDevice(@NotNull(message = "设备ID不能为空") @PathVariable Long deviceId) {
        return R.ok(deviceBindService.queryByDeviceId(deviceId));
    }

    /**
     * 按业务点位查询绑定设备。
     *
     * @param targetType 绑定对象类型
     * @param targetId   绑定对象ID
     */
    @SaCheckPermission("gis:device-bind:list")
    @GetMapping("/by-target")
    public R<List<GisDeviceBindVo>> byTarget(
        @NotNull(message = "绑定对象类型不能为空") String targetType,
        @NotNull(message = "绑定对象ID不能为空") Long targetId
    ) {
        return R.ok(deviceBindService.queryByTarget(targetType, targetId));
    }
}
