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
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.gis.service.IGisPipelineService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * 管网基础信息控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/pipeline")
public class GisPipelineController extends BaseController {

    private final IGisPipelineService pipelineService;
    private final GisExcelImportService excelImportService;

    /**
     * 查询管网基础信息列表。
     */
    @SaCheckPermission("gis:pipeline:list")
    @GetMapping("/list")
    public R<PageResult<GisPipelineVo>> list(GisPipelineBo bo, PageQuery pageQuery) {
        return R.ok(pipelineService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出管网基础信息列表。
     *
     * @param bo       查询条件
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:pipeline:export")
    @Log(title = "管网基础信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisPipelineBo bo, HttpServletResponse response) {
        List<GisPipelineVo> list = pipelineService.queryList(bo);
        ExcelBuilder.of(list, GisPipelineVo.class).sheetName("管网基础信息").toResponse(response);
    }

    /**
     * 下载管网基础信息导入模板。
     *
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:pipeline:import")
    @GetMapping("/template")
    public void template(HttpServletResponse response) {
        ExcelBuilder.of(new ArrayList<>(), GisPipelineBo.class).sheetName("管网基础信息").toResponse(response);
    }

    /**
     * 导入管网基础信息。
     *
     * @param file 导入文件
     */
    @SaCheckPermission("gis:pipeline:import")
    @Log(title = "管网基础信息", businessType = BusinessType.IMPORT)
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Void> importData(@RequestPart("file") MultipartFile file) throws Exception {
        ExcelResult<GisPipelineBo> result = ExcelBuilder.read(file.getInputStream(), GisPipelineBo.class)
            .validate(false)
            .failFast(false)
            .doRead();
        return R.ok(excelImportService.importData(result, pipelineService::insertByBo, GisPipelineBo::getPipelineCode));
    }

    /**
     * 获取管网基础信息详情。
     *
     * @param pipelineId 管网ID
     */
    @SaCheckPermission("gis:pipeline:query")
    @GetMapping("/{pipelineId}")
    public R<GisPipelineVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long pipelineId) {
        return R.ok(pipelineService.queryById(pipelineId));
    }

    /**
     * 新增管网基础信息。
     */
    @SaCheckPermission("gis:pipeline:add")
    @Log(title = "管网基础信息", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisPipelineBo bo) {
        return toAjax(pipelineService.insertByBo(bo));
    }

    /**
     * 修改管网基础信息。
     */
    @SaCheckPermission("gis:pipeline:edit")
    @Log(title = "管网基础信息", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisPipelineBo bo) {
        return toAjax(pipelineService.updateByBo(bo));
    }

    /**
     * 修改管网状态。
     */
    @SaCheckPermission("gis:pipeline:status")
    @Log(title = "管网基础信息", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisPipelineBo bo) {
        return toAjax(pipelineService.updateStatus(bo.getPipelineId(), bo.getStatus()));
    }

    /**
     * 删除管网基础信息。
     *
     * @param pipelineIds 管网ID数组
     */
    @SaCheckPermission("gis:pipeline:remove")
    @Log(title = "管网基础信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{pipelineIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] pipelineIds) {
        return toAjax(pipelineService.deleteWithValidByIds(List.of(pipelineIds), true));
    }
}
