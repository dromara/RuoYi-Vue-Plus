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
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.service.IGisEmergencyPoolService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 应急池信息控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/emergencyPool")
public class GisEmergencyPoolController extends BaseController {

    private final IGisEmergencyPoolService emergencyPoolService;

    /**
     * 查询应急池信息列表。
     */
    @SaCheckPermission("gis:emergencyPool:list")
    @GetMapping("/list")
    public R<PageResult<GisEmergencyPoolVo>> list(GisEmergencyPoolBo bo, PageQuery pageQuery) {
        return R.ok(emergencyPoolService.queryPageList(bo, pageQuery));
    }

    /**
     * 获取应急池信息详情。
     *
     * @param poolId 应急池ID
     */
    @SaCheckPermission("gis:emergencyPool:query")
    @GetMapping("/{poolId}")
    public R<GisEmergencyPoolVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long poolId) {
        return R.ok(emergencyPoolService.queryById(poolId));
    }

    /**
     * 新增应急池信息。
     */
    @SaCheckPermission("gis:emergencyPool:add")
    @Log(title = "应急池信息", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisEmergencyPoolBo bo) {
        return toAjax(emergencyPoolService.insertByBo(bo));
    }

    /**
     * 修改应急池信息。
     */
    @SaCheckPermission("gis:emergencyPool:edit")
    @Log(title = "应急池信息", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisEmergencyPoolBo bo) {
        return toAjax(emergencyPoolService.updateByBo(bo));
    }

    /**
     * 修改应急池状态。
     */
    @SaCheckPermission("gis:emergencyPool:status")
    @Log(title = "应急池信息", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisEmergencyPoolBo bo) {
        return toAjax(emergencyPoolService.updateStatus(bo.getPoolId(), bo.getStatus()));
    }

    /**
     * 删除应急池信息。
     *
     * @param poolIds 应急池ID数组
     */
    @SaCheckPermission("gis:emergencyPool:remove")
    @Log(title = "应急池信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{poolIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] poolIds) {
        return toAjax(emergencyPoolService.deleteWithValidByIds(List.of(poolIds), true));
    }
}
