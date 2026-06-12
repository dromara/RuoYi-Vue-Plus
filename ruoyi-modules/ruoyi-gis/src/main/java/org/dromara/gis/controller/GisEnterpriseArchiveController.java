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
import org.dromara.gis.domain.bo.GisEnterpriseArchiveBo;
import org.dromara.gis.domain.vo.GisEnterpriseArchiveVo;
import org.dromara.gis.service.IGisEnterpriseArchiveService;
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
 * GIS企业资料归档
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/archive")
public class GisEnterpriseArchiveController extends BaseController {

    private final IGisEnterpriseArchiveService archiveService;

    /**
     * 查询企业资料归档列表。
     */
    @SaCheckPermission("gis:archive:list")
    @GetMapping("/list")
    public R<PageResult<GisEnterpriseArchiveVo>> list(GisEnterpriseArchiveBo bo, PageQuery pageQuery) {
        return R.ok(archiveService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出企业资料归档列表。
     */
    @SaCheckPermission("gis:archive:export")
    @Log(title = "GIS企业资料归档", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisEnterpriseArchiveBo bo, HttpServletResponse response) {
        List<GisEnterpriseArchiveVo> list = archiveService.queryList(bo);
        ExcelBuilder.of(list, GisEnterpriseArchiveVo.class).sheetName("GIS企业资料归档").toResponse(response);
    }

    /**
     * 获取企业资料归档详细信息。
     *
     * @param archiveId 归档ID
     */
    @SaCheckPermission("gis:archive:query")
    @GetMapping("/{archiveId}")
    public R<GisEnterpriseArchiveVo> getInfo(@NotNull(message = "归档ID不能为空")
                                             @PathVariable Long archiveId) {
        return R.ok(archiveService.queryById(archiveId));
    }

    /**
     * 新增企业资料归档。
     */
    @SaCheckPermission("gis:archive:add")
    @Log(title = "GIS企业资料归档", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisEnterpriseArchiveBo bo) {
        return toAjax(archiveService.insertByBo(bo));
    }

    /**
     * 修改企业资料归档。
     */
    @SaCheckPermission("gis:archive:edit")
    @Log(title = "GIS企业资料归档", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisEnterpriseArchiveBo bo) {
        return toAjax(archiveService.updateByBo(bo));
    }

    /**
     * 删除企业资料归档。
     *
     * @param archiveIds 归档ID数组
     */
    @SaCheckPermission("gis:archive:remove")
    @Log(title = "GIS企业资料归档", businessType = BusinessType.DELETE)
    @DeleteMapping("/{archiveIds}")
    public R<Void> remove(@NotEmpty(message = "归档ID不能为空")
                          @PathVariable Long[] archiveIds) {
        return toAjax(archiveService.deleteWithValidByIds(List.of(archiveIds), true));
    }
}
