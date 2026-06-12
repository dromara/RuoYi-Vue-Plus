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
import org.dromara.gis.domain.bo.GisEnterpriseOutfallBo;
import org.dromara.gis.domain.vo.GisEnterpriseOutfallVo;
import org.dromara.gis.service.IGisEnterpriseOutfallService;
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
 * GIS企业排口
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/outfall")
public class GisEnterpriseOutfallController extends BaseController {

    private final IGisEnterpriseOutfallService outfallService;

    /**
     * 查询企业排口列表。
     */
    @SaCheckPermission("gis:outfall:list")
    @GetMapping("/list")
    public R<PageResult<GisEnterpriseOutfallVo>> list(GisEnterpriseOutfallBo bo, PageQuery pageQuery) {
        return R.ok(outfallService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出企业排口列表。
     */
    @SaCheckPermission("gis:outfall:export")
    @Log(title = "GIS企业排口", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisEnterpriseOutfallBo bo, HttpServletResponse response) {
        List<GisEnterpriseOutfallVo> list = outfallService.queryList(bo);
        ExcelBuilder.of(list, GisEnterpriseOutfallVo.class).sheetName("GIS企业排口").toResponse(response);
    }

    /**
     * 获取企业排口详细信息。
     *
     * @param outfallId 排口ID
     */
    @SaCheckPermission("gis:outfall:query")
    @GetMapping("/{outfallId}")
    public R<GisEnterpriseOutfallVo> getInfo(@NotNull(message = "排口ID不能为空")
                                             @PathVariable Long outfallId) {
        return R.ok(outfallService.queryById(outfallId));
    }

    /**
     * 新增企业排口。
     */
    @SaCheckPermission("gis:outfall:add")
    @Log(title = "GIS企业排口", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisEnterpriseOutfallBo bo) {
        return toAjax(outfallService.insertByBo(bo));
    }

    /**
     * 修改企业排口。
     */
    @SaCheckPermission("gis:outfall:edit")
    @Log(title = "GIS企业排口", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisEnterpriseOutfallBo bo) {
        return toAjax(outfallService.updateByBo(bo));
    }

    /**
     * 删除企业排口。
     *
     * @param outfallIds 排口ID数组
     */
    @SaCheckPermission("gis:outfall:remove")
    @Log(title = "GIS企业排口", businessType = BusinessType.DELETE)
    @DeleteMapping("/{outfallIds}")
    public R<Void> remove(@NotEmpty(message = "排口ID不能为空")
                          @PathVariable Long[] outfallIds) {
        return toAjax(outfallService.deleteWithValidByIds(List.of(outfallIds), true));
    }
}
