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
import org.dromara.gis.domain.bo.GisOutfallTopologyResultBo;
import org.dromara.gis.domain.vo.GisOutfallDrainageUserAnalysisVo;
import org.dromara.gis.domain.vo.GisOutfallTopologyResultVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.enums.GisChangeBizTypeEnum;
import org.dromara.gis.enums.GisChangeOperationTypeEnum;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisExportResultStatusEnum;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.gis.service.IGisOutfallService;
import org.dromara.gis.service.impl.GisOutfallTopologyAnalysisService;
import org.dromara.system.api.FormLockService;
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
    private final GisAuditLogService auditLogService;
    private final FormLockService formLockService;
    private final GisOutfallTopologyAnalysisService topologyAnalysisService;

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
        auditLogService.recordExport("outfall", bo, list.size(), GisExportResultStatusEnum.SUCCESS.getCode(), "导出排口信息");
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
        return R.ok(excelImportService.importData("outfall", file.getOriginalFilename(), result, outfallService::importByBo, GisOutfallBo::getOutfallCode));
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
        Boolean result = outfallService.insertByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.OUTFALL, bo.getOutfallId(), GisChangeOperationTypeEnum.INSERT,
                null, outfallService.queryById(bo.getOutfallId()), "新增排口信息");
        }
        return toAjax(result);
    }

    /**
     * 修改排口信息。
     */
    @SaCheckPermission("gis:outfall:edit")
    @Log(title = "排口信息", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisOutfallBo bo) {
        formLockService.checkOwned("gis:outfall", String.valueOf(bo.getOutfallId()));
        GisOutfallVo before = outfallService.queryById(bo.getOutfallId());
        Boolean result = outfallService.updateByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.OUTFALL, bo.getOutfallId(), GisChangeOperationTypeEnum.UPDATE,
                before, outfallService.queryById(bo.getOutfallId()), "修改排口信息");
        }
        return toAjax(result);
    }

    /**
     * 修改排口状态。
     */
    @SaCheckPermission("gis:outfall:status")
    @Log(title = "排口信息", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisOutfallBo bo) {
        GisOutfallVo before = outfallService.queryById(bo.getOutfallId());
        Boolean result = outfallService.updateStatus(bo.getOutfallId(), bo.getStatus());
        if (Boolean.TRUE.equals(result)) {
            GisChangeOperationTypeEnum operationType = GisCommonStatusEnum.ENABLED.getCode().equals(bo.getStatus())
                ? GisChangeOperationTypeEnum.ENABLE : GisChangeOperationTypeEnum.DISABLE;
            auditLogService.recordChange(GisChangeBizTypeEnum.OUTFALL, bo.getOutfallId(), operationType,
                before, outfallService.queryById(bo.getOutfallId()), "修改排口状态");
        }
        return toAjax(result);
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
        List<GisOutfallVo> beforeList = List.of(outfallIds).stream().map(outfallService::queryById).toList();
        Boolean result = outfallService.deleteWithValidByIds(List.of(outfallIds), true);
        if (Boolean.TRUE.equals(result)) {
            for (GisOutfallVo before : beforeList) {
                if (before != null) {
                    auditLogService.recordChange(GisChangeBizTypeEnum.OUTFALL, before.getOutfallId(), GisChangeOperationTypeEnum.DELETE,
                        before, null, "删除排口信息");
                }
            }
        }
        return toAjax(result);
    }

    /**
     * 查询排口上游排水户拓扑分析结果。
     *
     * @param outfallId   排口ID
     * @param outfallCode 排口编号
     * @return 排口上游排水户拓扑分析结果
     */
    @SaCheckPermission("gis:topology:query")
    @GetMapping("/topology/drainage-users")
    public R<GisOutfallDrainageUserAnalysisVo> drainageUsers(
        @RequestParam(required = false) Long outfallId,
        @RequestParam(required = false) String outfallCode) {
        return R.ok(outfallService.analyzeDrainageUsers(outfallId, outfallCode));
    }

    /**
     * 分页查询排口拓扑分析结果列表，未分析的排口状态为空。
     *
     * @param bo        查询条件（排口ID、编号/名称关键词、分析状态）
     * @param pageQuery 分页参数
     * @return 排口拓扑分析结果分页列表
     */
    @SaCheckPermission("gis:topology:query")
    @GetMapping("/topology/result/list")
    public R<PageResult<GisOutfallTopologyResultVo>> topologyResultList(GisOutfallTopologyResultBo bo,
                                                                        PageQuery pageQuery) {
        return R.ok(topologyAnalysisService.queryResultPage(bo, pageQuery));
    }

    /**
     * 查询指定排口的固化拓扑分析结果详情，不触发计算。
     *
     * @param outfallId 排口ID
     * @return 排口上游排水户拓扑分析结果
     */
    @SaCheckPermission("gis:topology:query")
    @GetMapping("/topology/result/{outfallId}")
    public R<GisOutfallDrainageUserAnalysisVo> topologyResultDetail(
        @NotNull(message = "排口ID不能为空") @PathVariable Long outfallId) {
        return R.ok(topologyAnalysisService.queryResultDetail(outfallId));
    }

    /**
     * 触发全量排口拓扑重算，后台异步执行，接口立即返回。
     *
     * @param force 是否对已分析成功的排口重新分析：true 全部重算，false 跳过已成功的排口
     */
    @SaCheckPermission("gis:topology:recompute")
    @Log(title = "排口拓扑分析", businessType = BusinessType.OTHER)
    @RepeatSubmit
    @PostMapping("/topology/recompute")
    public R<Void> recomputeAll(
        @RequestParam(required = false, defaultValue = "false") Boolean force) {
        topologyAnalysisService.triggerRecomputeAll(Boolean.TRUE.equals(force));
        return R.ok("全量排口拓扑重算已开始，后台执行中", null);
    }

    /**
     * 触发单排口拓扑重算，后台异步执行，接口立即返回。
     *
     * @param outfallId 排口ID
     */
    @SaCheckPermission("gis:topology:recompute")
    @Log(title = "排口拓扑分析", businessType = BusinessType.OTHER)
    @RepeatSubmit
    @PostMapping("/topology/recompute/{outfallId}")
    public R<Void> recomputeOne(@NotNull(message = "排口ID不能为空") @PathVariable Long outfallId) {
        topologyAnalysisService.triggerRecomputeOne(outfallId);
        return R.ok("排口拓扑重算已开始，后台执行中", null);
    }

    /**
     * 查询排水户直接关联的排口列表。
     *
     * @param enterpriseId 排水户ID
     * @return 排口列表
     */
    @SaCheckPermission("gis:outfall:list")
    @GetMapping("/drainage-user/{enterpriseId}")
    public R<List<GisOutfallVo>> listByDrainageUser(
        @NotNull(message = "排水户ID不能为空") @PathVariable Long enterpriseId) {
        return R.ok(outfallService.listByDrainageUser(enterpriseId));
    }
}
