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
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBo;
import org.dromara.gis.domain.vo.GisDeviceCollectTaskVo;
import org.dromara.gis.service.IGisDeviceCollectTaskService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * GIS设备采集任务控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/device-collect-task")
public class GisDeviceCollectTaskController extends BaseController {

    private final IGisDeviceCollectTaskService deviceCollectTaskService;

    /**
     * 查询设备采集任务列表。
     */
    @SaCheckPermission("gis:deviceCollectTask:list")
    @GetMapping("/list")
    public R<PageResult<GisDeviceCollectTaskVo>> list(GisDeviceCollectTaskBo bo, PageQuery pageQuery) {
        return R.ok(deviceCollectTaskService.queryPageList(bo, pageQuery));
    }

    /**
     * 获取设备采集任务详情。
     *
     * @param taskId 任务ID
     */
    @SaCheckPermission("gis:deviceCollectTask:query")
    @GetMapping("/{taskId}")
    public R<GisDeviceCollectTaskVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long taskId) {
        return R.ok(deviceCollectTaskService.queryById(taskId));
    }

    /**
     * 新增设备采集任务。
     */
    @SaCheckPermission("gis:deviceCollectTask:add")
    @Log(title = "设备采集任务", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisDeviceCollectTaskBo bo) {
        return toAjax(deviceCollectTaskService.insertByBo(bo));
    }

    /**
     * 修改设备采集任务。
     */
    @SaCheckPermission("gis:deviceCollectTask:edit")
    @Log(title = "设备采集任务", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisDeviceCollectTaskBo bo) {
        return toAjax(deviceCollectTaskService.updateByBo(bo));
    }

    /**
     * 修改设备采集任务状态。
     *
     * @param bo 设备采集任务（仅使用主键与状态）
     */
    @SaCheckPermission("gis:deviceCollectTask:edit")
    @Log(title = "设备采集任务", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisDeviceCollectTaskBo bo) {
        return toAjax(deviceCollectTaskService.updateStatus(bo.getTaskId(), bo.getStatus()));
    }

    /**
     * 删除设备采集任务。
     *
     * @param taskIds 任务ID数组
     */
    @SaCheckPermission("gis:deviceCollectTask:remove")
    @Log(title = "设备采集任务", businessType = BusinessType.DELETE)
    @DeleteMapping("/{taskIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] taskIds) {
        return toAjax(deviceCollectTaskService.deleteWithValidByIds(List.of(taskIds), true));
    }

    /**
     * 手动执行一次采集任务。
     *
     * @param taskId 任务ID
     */
    @SaCheckPermission("gis:deviceCollectTask:run")
    @Log(title = "设备采集任务", businessType = BusinessType.OTHER)
    @PostMapping("/{taskId}/run")
    public R<Boolean> run(@PathVariable Long taskId) {
        return R.ok(deviceCollectTaskService.runOnce(taskId));
    }
}
