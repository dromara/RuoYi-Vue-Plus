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
import org.dromara.gis.domain.bo.GisPipelineNodeBo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.gis.service.IGisPipelineNodeService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * 排水节点控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/pipelineNode")
public class GisPipelineNodeController extends BaseController {

    private final IGisPipelineNodeService pipelineNodeService;
    private final GisExcelImportService excelImportService;

    /**
     * 查询排水节点列表。
     */
    @SaCheckPermission("gis:pipelineNode:list")
    @GetMapping("/list")
    public R<PageResult<GisPipelineNodeVo>> list(GisPipelineNodeBo bo, PageQuery pageQuery) {
        return R.ok(pipelineNodeService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出排水节点列表。
     *
     * @param bo       查询条件
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:pipelineNode:export")
    @Log(title = "排水节点", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisPipelineNodeBo bo, HttpServletResponse response) {
        List<GisPipelineNodeVo> list = pipelineNodeService.queryList(bo);
        ExcelBuilder.of(list, GisPipelineNodeVo.class).sheetName("排水节点").toResponse(response);
    }

    /**
     * 下载排水节点导入模板。
     *
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:pipelineNode:import")
    @GetMapping("/template")
    public void template(HttpServletResponse response) {
        ExcelBuilder.of(new ArrayList<>(), GisPipelineNodeBo.class).sheetName("排水节点").toResponse(response);
    }

    /**
     * 导入排水节点。
     *
     * @param file 导入文件
     */
    @SaCheckPermission("gis:pipelineNode:import")
    @Log(title = "排水节点", businessType = BusinessType.IMPORT)
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Void> importData(@RequestPart("file") MultipartFile file) throws Exception {
        ExcelResult<GisPipelineNodeBo> result = ExcelBuilder.read(file.getInputStream(), GisPipelineNodeBo.class)
            .validate(false)
            .failFast(false)
            .doRead();
        return R.ok(excelImportService.importData(result, pipelineNodeService::insertByBo, GisPipelineNodeBo::getNodeCode));
    }

    /**
     * 获取排水节点详情。
     *
     * @param nodeId 排水节点ID
     */
    @SaCheckPermission("gis:pipelineNode:query")
    @GetMapping("/{nodeId}")
    public R<GisPipelineNodeVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long nodeId) {
        return R.ok(pipelineNodeService.queryById(nodeId));
    }

    /**
     * 新增排水节点。
     */
    @SaCheckPermission("gis:pipelineNode:add")
    @Log(title = "排水节点", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisPipelineNodeBo bo) {
        return toAjax(pipelineNodeService.insertByBo(bo));
    }

    /**
     * 修改排水节点。
     */
    @SaCheckPermission("gis:pipelineNode:edit")
    @Log(title = "排水节点", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisPipelineNodeBo bo) {
        return toAjax(pipelineNodeService.updateByBo(bo));
    }

    /**
     * 修改排水节点状态。
     */
    @SaCheckPermission("gis:pipelineNode:status")
    @Log(title = "排水节点", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisPipelineNodeBo bo) {
        return toAjax(pipelineNodeService.updateStatus(bo.getNodeId(), bo.getStatus()));
    }

    /**
     * 删除排水节点。
     *
     * @param nodeIds 排水节点ID数组
     */
    @SaCheckPermission("gis:pipelineNode:remove")
    @Log(title = "排水节点", businessType = BusinessType.DELETE)
    @DeleteMapping("/{nodeIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] nodeIds) {
        return toAjax(pipelineNodeService.deleteWithValidByIds(List.of(nodeIds), true));
    }
}
