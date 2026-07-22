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
import org.dromara.gis.domain.bo.GisRiverBo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.enums.GisChangeBizTypeEnum;
import org.dromara.gis.enums.GisChangeOperationTypeEnum;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisExportResultStatusEnum;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.gis.service.IGisRiverService;
import org.dromara.system.api.FormLockService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * 河道基础信息控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/river")
public class GisRiverController extends BaseController {

    private final IGisRiverService riverService;
    private final GisExcelImportService excelImportService;
    private final GisAuditLogService auditLogService;
    private final FormLockService formLockService;

    /**
     * 查询河道基础信息列表。
     */
    @SaCheckPermission("gis:river:list")
    @GetMapping("/list")
    public R<PageResult<GisRiverVo>> list(GisRiverBo bo, PageQuery pageQuery) {
        return R.ok(riverService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出河道基础信息列表。
     *
     * @param bo       查询条件
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:river:export")
    @Log(title = "河道基础信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisRiverBo bo, HttpServletResponse response) {
        List<GisRiverVo> list = riverService.queryList(bo);
        ExcelBuilder.of(list, GisRiverVo.class).sheetName("河道基础信息").toResponse(response);
        auditLogService.recordExport("river", bo, list.size(), GisExportResultStatusEnum.SUCCESS.getCode(), "导出河道基础信息");
    }

    /**
     * 下载河道基础信息导入模板。
     *
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:river:import")
    @GetMapping("/template")
    public void template(HttpServletResponse response) {
        ExcelBuilder.of(new ArrayList<>(), GisRiverBo.class).sheetName("河道基础信息").toResponse(response);
    }

    /**
     * 导入河道基础信息。
     *
     * @param file 导入文件
     */
    @SaCheckPermission("gis:river:import")
    @Log(title = "河道基础信息", businessType = BusinessType.IMPORT)
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Void> importData(@RequestPart("file") MultipartFile file) throws Exception {
        ExcelResult<GisRiverBo> result = ExcelBuilder.read(file.getInputStream(), GisRiverBo.class)
            .validate(false)
            .failFast(false)
            .doRead();
        return R.ok(excelImportService.importData("river", file.getOriginalFilename(), result, riverService::insertByBo, GisRiverBo::getRiverCode));
    }

    /**
     * 获取河道基础信息详情。
     *
     * @param riverId 河道ID
     */
    @SaCheckPermission("gis:river:query")
    @GetMapping("/{riverId}")
    public R<GisRiverVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long riverId) {
        return R.ok(riverService.queryById(riverId));
    }

    /**
     * 新增河道基础信息。
     */
    @SaCheckPermission("gis:river:add")
    @Log(title = "河道基础信息", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisRiverBo bo) {
        Boolean result = riverService.insertByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.RIVER, bo.getRiverId(), GisChangeOperationTypeEnum.INSERT,
                null, riverService.queryById(bo.getRiverId()), "新增河道基础信息");
        }
        return toAjax(result);
    }

    /**
     * 修改河道基础信息。
     */
    @SaCheckPermission("gis:river:edit")
    @Log(title = "河道基础信息", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisRiverBo bo) {
        formLockService.checkOwned("gis:river", String.valueOf(bo.getRiverId()));
        GisRiverVo before = riverService.queryById(bo.getRiverId());
        Boolean result = riverService.updateByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.RIVER, bo.getRiverId(), GisChangeOperationTypeEnum.UPDATE,
                before, riverService.queryById(bo.getRiverId()), "修改河道基础信息");
        }
        return toAjax(result);
    }

    /**
     * 修改河道状态。
     */
    @SaCheckPermission("gis:river:status")
    @Log(title = "河道基础信息", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisRiverBo bo) {
        GisRiverVo before = riverService.queryById(bo.getRiverId());
        Boolean result = riverService.updateStatus(bo.getRiverId(), bo.getStatus());
        if (Boolean.TRUE.equals(result)) {
            GisChangeOperationTypeEnum operationType = GisCommonStatusEnum.ENABLED.getCode().equals(bo.getStatus())
                ? GisChangeOperationTypeEnum.ENABLE : GisChangeOperationTypeEnum.DISABLE;
            auditLogService.recordChange(GisChangeBizTypeEnum.RIVER, bo.getRiverId(), operationType,
                before, riverService.queryById(bo.getRiverId()), "修改河道状态");
        }
        return toAjax(result);
    }

    /**
     * 删除河道基础信息。
     *
     * @param riverIds 河道ID数组
     */
    @SaCheckPermission("gis:river:remove")
    @Log(title = "河道基础信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{riverIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] riverIds) {
        List<GisRiverVo> beforeList = List.of(riverIds).stream().map(riverService::queryById).toList();
        Boolean result = riverService.deleteWithValidByIds(List.of(riverIds), true);
        if (Boolean.TRUE.equals(result)) {
            for (GisRiverVo before : beforeList) {
                if (before != null) {
                    auditLogService.recordChange(GisChangeBizTypeEnum.RIVER, before.getRiverId(), GisChangeOperationTypeEnum.DELETE,
                        before, null, "删除河道基础信息");
                }
            }
        }
        return toAjax(result);
    }
}
