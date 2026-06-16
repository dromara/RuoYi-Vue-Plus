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
import org.dromara.common.excel.core.ExcelResult;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisOutfallBo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.gis.service.IGisOutfallService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * 排口信息控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/outfall")
public class GisOutfallController extends BaseController {

    private final IGisOutfallService outfallService;
    private final GisExcelImportService excelImportService;

    /**
     * 查询排口信息列表。
     */
    @SaCheckPermission("gis:outfall:list")
    @GetMapping("/list")
    public R<PageResult<GisOutfallVo>> list(GisOutfallBo bo, PageQuery pageQuery) {
        return R.ok(outfallService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出排口信息列表。
     *
     * @param bo       查询条件
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:outfall:export")
    @Log(title = "排口信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisOutfallBo bo, HttpServletResponse response) {
        List<GisOutfallVo> list = outfallService.queryList(bo);
        ExcelBuilder.of(list, GisOutfallVo.class).sheetName("排口信息").toResponse(response);
    }

    /**
     * 下载排口信息导入模板。
     *
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:outfall:import")
    @GetMapping("/template")
    public void template(HttpServletResponse response) {
        ExcelBuilder.of(new ArrayList<>(), GisOutfallBo.class).sheetName("排口信息").toResponse(response);
    }

    /**
     * 导入排口信息。
     *
     * @param file 导入文件
     */
    @SaCheckPermission("gis:outfall:import")
    @Log(title = "排口信息", businessType = BusinessType.IMPORT)
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Void> importData(@RequestPart("file") MultipartFile file) throws Exception {
        ExcelResult<GisOutfallBo> result = ExcelBuilder.read(file.getInputStream(), GisOutfallBo.class)
            .validate(false)
            .failFast(false)
            .doRead();
        return R.ok(excelImportService.importData(result, outfallService::insertByBo, GisOutfallBo::getOutfallCode));
    }

    /**
     * 获取排口信息详情。
     *
     * @param outfallId 排口ID
     */
    @SaCheckPermission("gis:outfall:query")
    @GetMapping("/{outfallId}")
    public R<GisOutfallVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long outfallId) {
        return R.ok(outfallService.queryById(outfallId));
    }

    /**
     * 新增排口信息。
     */
    @SaCheckPermission("gis:outfall:add")
    @Log(title = "排口信息", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisOutfallBo bo) {
        return toAjax(outfallService.insertByBo(bo));
    }

    /**
     * 修改排口信息。
     */
    @SaCheckPermission("gis:outfall:edit")
    @Log(title = "排口信息", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisOutfallBo bo) {
        return toAjax(outfallService.updateByBo(bo));
    }

    /**
     * 修改排口状态。
     */
    @SaCheckPermission("gis:outfall:status")
    @Log(title = "排口信息", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisOutfallBo bo) {
        return toAjax(outfallService.updateStatus(bo.getOutfallId(), bo.getStatus()));
    }

    /**
     * 删除排口信息。
     *
     * @param outfallIds 排口ID数组
     */
    @SaCheckPermission("gis:outfall:remove")
    @Log(title = "排口信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{outfallIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] outfallIds) {
        return toAjax(outfallService.deleteWithValidByIds(List.of(outfallIds), true));
    }
}
