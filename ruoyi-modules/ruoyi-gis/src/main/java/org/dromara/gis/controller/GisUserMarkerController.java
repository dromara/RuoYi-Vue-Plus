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
import org.dromara.gis.domain.bo.GisUserMarkerBo;
import org.dromara.gis.domain.vo.GisUserMarkerVo;
import org.dromara.gis.service.IGisUserMarkerService;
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
 * GIS用户标注
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/marker")
public class GisUserMarkerController extends BaseController {

    private final IGisUserMarkerService markerService;

    /**
     * 查询用户标注列表。
     */
    @SaCheckPermission("gis:marker:list")
    @GetMapping("/list")
    public R<PageResult<GisUserMarkerVo>> list(GisUserMarkerBo bo, PageQuery pageQuery) {
        return R.ok(markerService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出用户标注列表。
     */
    @SaCheckPermission("gis:marker:export")
    @Log(title = "GIS用户标注", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisUserMarkerBo bo, HttpServletResponse response) {
        List<GisUserMarkerVo> list = markerService.queryList(bo);
        ExcelBuilder.of(list, GisUserMarkerVo.class).sheetName("GIS用户标注").toResponse(response);
    }

    /**
     * 获取用户标注详细信息。
     *
     * @param markerId 标注ID
     */
    @SaCheckPermission("gis:marker:query")
    @GetMapping("/{markerId}")
    public R<GisUserMarkerVo> getInfo(@NotNull(message = "标注ID不能为空")
                                      @PathVariable Long markerId) {
        return R.ok(markerService.queryById(markerId));
    }

    /**
     * 新增用户标注。
     */
    @SaCheckPermission("gis:marker:add")
    @Log(title = "GIS用户标注", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisUserMarkerBo bo) {
        return toAjax(markerService.insertByBo(bo));
    }

    /**
     * 修改用户标注。
     */
    @SaCheckPermission("gis:marker:edit")
    @Log(title = "GIS用户标注", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisUserMarkerBo bo) {
        return toAjax(markerService.updateByBo(bo));
    }

    /**
     * 删除用户标注。
     *
     * @param markerIds 标注ID数组
     */
    @SaCheckPermission("gis:marker:remove")
    @Log(title = "GIS用户标注", businessType = BusinessType.DELETE)
    @DeleteMapping("/{markerIds}")
    public R<Void> remove(@NotEmpty(message = "标注ID不能为空")
                          @PathVariable Long[] markerIds) {
        return toAjax(markerService.deleteWithValidByIds(List.of(markerIds), true));
    }
}
