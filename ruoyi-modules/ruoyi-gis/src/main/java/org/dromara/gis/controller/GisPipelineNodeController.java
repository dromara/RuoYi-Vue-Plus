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
import org.dromara.gis.domain.bo.PipelineNodeExcelBo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.enums.GisChangeBizTypeEnum;
import org.dromara.gis.enums.GisChangeOperationTypeEnum;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisExportResultStatusEnum;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.gis.service.IGisLayerService;
import org.dromara.gis.service.IGisPipelineNodeService;
import org.dromara.system.api.FormLockService;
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
    private final GisAuditLogService auditLogService;
    private final FormLockService formLockService;
    private final IGisLayerService layerService;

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
    @Log(title = "节点", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisPipelineNodeBo bo, HttpServletResponse response) {
        List<GisPipelineNodeVo> list = pipelineNodeService.queryList(bo);
        ExcelBuilder.of(list, GisPipelineNodeVo.class).sheetName("节点").toResponse(response);
        auditLogService.recordExport("pipelineNode", bo, list.size(), GisExportResultStatusEnum.SUCCESS.getCode(), "导出节点");
    }

    /**
     * 下载排水节点导入模板。
     *
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:pipelineNode:import")
    @GetMapping("/template")
    public void template(HttpServletResponse response) {
        ExcelBuilder.of(new ArrayList<>(), PipelineNodeExcelBo.class).sheetName("节点").toResponse(response);
    }

    /**
     * 导入排水节点。
     *
     * @param file      导入文件
     * @param layerName 图层名称
     * @param workspace 工作空间
     * @param regionName 区域名称
     */
    @SaCheckPermission("gis:pipelineNode:import")
    @Log(title = "节点", businessType = BusinessType.IMPORT)
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Void> importData(@RequestParam("file") MultipartFile file,
                              @RequestParam("workspace") String workspace,
                              @RequestParam("layerName") String layerName,
                              @RequestParam("regionName") String regionName) throws Exception {
        ExcelResult<PipelineNodeExcelBo> result = ExcelBuilder.read(file.getInputStream(), PipelineNodeExcelBo.class)
            .validate(false)
            .failFast(false)
            .doRead();
        excelImportService.importBatchData("pipelineNodeExcel", file.getOriginalFilename(), result,
            pipelineNodeService::importExcelRows, PipelineNodeExcelBo::getPointNo, 500);
        layerService.parseCoordinatesUpdateLonLat(layerName.replace(",",""), workspace, regionName);
        return R.ok();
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
    @Log(title = "节点", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisPipelineNodeBo bo) {
        Boolean result = pipelineNodeService.insertByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.PIPELINE_NODE, bo.getNodeId(), GisChangeOperationTypeEnum.INSERT,
                null, pipelineNodeService.queryById(bo.getNodeId()), "新增节点");
        }
        return toAjax(result);
    }

    /**
     * 修改排水节点。
     */
    @SaCheckPermission("gis:pipelineNode:edit")
    @Log(title = "节点", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisPipelineNodeBo bo) {
        formLockService.checkOwned("gis:pipeline-node", String.valueOf(bo.getNodeId()));
        GisPipelineNodeVo before = pipelineNodeService.queryById(bo.getNodeId());
        Boolean result = pipelineNodeService.updateByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.PIPELINE_NODE, bo.getNodeId(), GisChangeOperationTypeEnum.UPDATE,
                before, pipelineNodeService.queryById(bo.getNodeId()), "修改节点");
        }
        return toAjax(result);
    }

    /**
     * 修改排水节点状态。
     */
    @SaCheckPermission("gis:pipelineNode:status")
    @Log(title = "节点", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisPipelineNodeBo bo) {
        GisPipelineNodeVo before = pipelineNodeService.queryById(bo.getNodeId());
        Boolean result = pipelineNodeService.updateStatus(bo.getNodeId(), bo.getStatus());
        if (Boolean.TRUE.equals(result)) {
            GisChangeOperationTypeEnum operationType = GisCommonStatusEnum.ENABLED.getCode().equals(bo.getStatus())
                ? GisChangeOperationTypeEnum.ENABLE : GisChangeOperationTypeEnum.DISABLE;
            auditLogService.recordChange(GisChangeBizTypeEnum.PIPELINE_NODE, bo.getNodeId(), operationType,
                before, pipelineNodeService.queryById(bo.getNodeId()), "修改节点状态");
        }
        return toAjax(result);
    }

    /**
     * 删除排水节点。
     *
     * @param nodeIds 排水节点ID数组
     */
    @SaCheckPermission("gis:pipelineNode:remove")
    @Log(title = "节点", businessType = BusinessType.DELETE)
    @DeleteMapping("/{nodeIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] nodeIds) {
        List<GisPipelineNodeVo> beforeList = List.of(nodeIds).stream().map(pipelineNodeService::queryById).toList();
        Boolean result = pipelineNodeService.deleteWithValidByIds(List.of(nodeIds), true);
        if (Boolean.TRUE.equals(result)) {
            for (GisPipelineNodeVo before : beforeList) {
                if (before != null) {
                    auditLogService.recordChange(GisChangeBizTypeEnum.PIPELINE_NODE, before.getNodeId(), GisChangeOperationTypeEnum.DELETE,
                        before, null, "删除节点");
                }
            }
        }
        return toAjax(result);
    }

}
