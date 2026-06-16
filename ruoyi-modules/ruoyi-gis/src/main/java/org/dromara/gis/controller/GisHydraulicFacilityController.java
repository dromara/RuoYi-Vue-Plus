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
import org.dromara.gis.domain.bo.GisHydraulicFacilityBo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.service.IGisHydraulicFacilityService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 河道水利设施控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/hydraulicFacility")
public class GisHydraulicFacilityController extends BaseController {

    private final IGisHydraulicFacilityService hydraulicFacilityService;

    /**
     * 查询河道水利设施列表。
     */
    @SaCheckPermission("gis:hydraulicFacility:list")
    @GetMapping("/list")
    public R<PageResult<GisHydraulicFacilityVo>> list(GisHydraulicFacilityBo bo, PageQuery pageQuery) {
        return R.ok(hydraulicFacilityService.queryPageList(bo, pageQuery));
    }

    /**
     * 获取河道水利设施详情。
     *
     * @param facilityId 水利设施ID
     */
    @SaCheckPermission("gis:hydraulicFacility:query")
    @GetMapping("/{facilityId}")
    public R<GisHydraulicFacilityVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long facilityId) {
        return R.ok(hydraulicFacilityService.queryById(facilityId));
    }

    /**
     * 新增河道水利设施。
     */
    @SaCheckPermission("gis:hydraulicFacility:add")
    @Log(title = "河道水利设施", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisHydraulicFacilityBo bo) {
        return toAjax(hydraulicFacilityService.insertByBo(bo));
    }

    /**
     * 修改河道水利设施。
     */
    @SaCheckPermission("gis:hydraulicFacility:edit")
    @Log(title = "河道水利设施", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisHydraulicFacilityBo bo) {
        return toAjax(hydraulicFacilityService.updateByBo(bo));
    }

    /**
     * 修改河道水利设施状态。
     */
    @SaCheckPermission("gis:hydraulicFacility:status")
    @Log(title = "河道水利设施", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisHydraulicFacilityBo bo) {
        return toAjax(hydraulicFacilityService.updateStatus(bo.getFacilityId(), bo.getStatus()));
    }

    /**
     * 删除河道水利设施。
     *
     * @param facilityIds 水利设施ID数组
     */
    @SaCheckPermission("gis:hydraulicFacility:remove")
    @Log(title = "河道水利设施", businessType = BusinessType.DELETE)
    @DeleteMapping("/{facilityIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] facilityIds) {
        return toAjax(hydraulicFacilityService.deleteWithValidByIds(List.of(facilityIds), true));
    }
}
