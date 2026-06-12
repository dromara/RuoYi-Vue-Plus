package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.service.IGisEmergencyPoolService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS应急池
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
     * 查询应急池列表。
     */
    @SaCheckPermission("gis:emergencyPool:list")
    @GetMapping("/list")
    public R<PageResult<GisEmergencyPoolVo>> list(GisEmergencyPoolBo bo, PageQuery pageQuery) {
        return R.ok(emergencyPoolService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出应急池列表。
     */
    @SaCheckPermission("gis:emergencyPool:export")
    @Log(title = "GIS应急池", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisEmergencyPoolBo bo, HttpServletResponse response) {
        List<GisEmergencyPoolVo> list = emergencyPoolService.queryList(bo);
        ExcelBuilder.of(list, GisEmergencyPoolVo.class).sheetName("GIS应急池").toResponse(response);
    }

    /**
     * 获取应急池详细信息。
     *
     * @param poolId 应急池ID
     */
    @SaCheckPermission("gis:emergencyPool:query")
    @GetMapping("/{poolId}")
    public R<GisEmergencyPoolVo> getInfo(@NotNull(message = "应急池ID不能为空")
                                         @PathVariable Long poolId) {
        return R.ok(emergencyPoolService.queryById(poolId));
    }

    /**
     * 新增应急池。
     */
    @SaCheckPermission("gis:emergencyPool:add")
    @Log(title = "GIS应急池", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisEmergencyPoolBo bo) {
        return toAjax(emergencyPoolService.insertByBo(bo));
    }

    /**
     * 修改应急池。
     */
    @SaCheckPermission("gis:emergencyPool:edit")
    @Log(title = "GIS应急池", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisEmergencyPoolBo bo) {
        return toAjax(emergencyPoolService.updateByBo(bo));
    }

    /**
     * 删除应急池。
     *
     * @param poolIds 应急池ID数组
     */
    @SaCheckPermission("gis:emergencyPool:remove")
    @Log(title = "GIS应急池", businessType = BusinessType.DELETE)
    @DeleteMapping("/{poolIds}")
    public R<Void> remove(@NotEmpty(message = "应急池ID不能为空")
                          @PathVariable Long[] poolIds) {
        return toAjax(emergencyPoolService.deleteWithValidByIds(List.of(poolIds), true));
    }
}
