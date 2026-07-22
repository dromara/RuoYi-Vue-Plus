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
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.enums.GisChangeBizTypeEnum;
import org.dromara.gis.enums.GisChangeOperationTypeEnum;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisExportResultStatusEnum;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.gis.service.IGisEmergencyPoolService;
import org.dromara.system.api.FormLockService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * 应急池信息控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/emergencyPool")
public class GisEmergencyPoolController extends BaseController {

    private final IGisEmergencyPoolService emergencyPoolService;
    private final GisExcelImportService excelImportService;
    private final GisAuditLogService auditLogService;
    private final FormLockService formLockService;

    /**
     * 查询应急池信息列表。
     */
    @SaCheckPermission("gis:emergencyPool:list")
    @GetMapping("/list")
    public R<PageResult<GisEmergencyPoolVo>> list(GisEmergencyPoolBo bo, PageQuery pageQuery) {
        return R.ok(emergencyPoolService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询应急池信息列表（不分页）。
     *
     * @param bo 查询条件
     */
    @GetMapping("/listAll")
    public R<List<GisEmergencyPoolVo>> listAll(GisEmergencyPoolBo bo) {
        return R.ok(emergencyPoolService.queryList(bo));
    }

    /**
     * 导出应急池信息列表。
     *
     * @param bo       查询条件
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:emergencyPool:export")
    @Log(title = "应急池信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisEmergencyPoolBo bo, HttpServletResponse response) {
        List<GisEmergencyPoolVo> list = emergencyPoolService.queryList(bo);
        ExcelBuilder.of(list, GisEmergencyPoolVo.class).sheetName("应急池信息").toResponse(response);
        auditLogService.recordExport("emergencyPool", bo, list.size(), GisExportResultStatusEnum.SUCCESS.getCode(), "导出应急池信息");
    }

    /**
     * 下载应急池信息导入模板。
     *
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:emergencyPool:import")
    @GetMapping("/template")
    public void template(HttpServletResponse response) {
        ExcelBuilder.of(new ArrayList<>(), GisEmergencyPoolBo.class).sheetName("应急池信息").toResponse(response);
    }

    /**
     * 导入应急池信息。
     *
     * @param file 导入文件
     */
    @SaCheckPermission("gis:emergencyPool:import")
    @Log(title = "应急池信息", businessType = BusinessType.IMPORT)
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Void> importData(@RequestPart("file") MultipartFile file) throws Exception {
        ExcelResult<GisEmergencyPoolBo> result = ExcelBuilder.read(file.getInputStream(), GisEmergencyPoolBo.class)
            .validate(false)
            .failFast(false)
            .doRead();
        return R.ok(excelImportService.importData("emergencyPool", file.getOriginalFilename(), result, emergencyPoolService::insertByBo, GisEmergencyPoolBo::getPoolCode));
    }

    /**
     * 获取应急池信息详情。
     *
     * @param poolId 应急池ID
     */
    @SaCheckPermission("gis:emergencyPool:query")
    @GetMapping("/{poolId}")
    public R<GisEmergencyPoolVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long poolId) {
        return R.ok(emergencyPoolService.queryById(poolId));
    }

    /**
     * 新增应急池信息。
     */
    @SaCheckPermission("gis:emergencyPool:add")
    @Log(title = "应急池信息", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisEmergencyPoolBo bo) {
        Boolean result = emergencyPoolService.insertByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.EMERGENCY_POOL, bo.getPoolId(), GisChangeOperationTypeEnum.INSERT,
                null, emergencyPoolService.queryById(bo.getPoolId()), "新增应急池信息");
        }
        return toAjax(result);
    }

    /**
     * 修改应急池信息。
     */
    @SaCheckPermission("gis:emergencyPool:edit")
    @Log(title = "应急池信息", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisEmergencyPoolBo bo) {
        formLockService.checkOwned("gis:emergency-pool", String.valueOf(bo.getPoolId()));
        GisEmergencyPoolVo before = emergencyPoolService.queryById(bo.getPoolId());
        Boolean result = emergencyPoolService.updateByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.EMERGENCY_POOL, bo.getPoolId(), GisChangeOperationTypeEnum.UPDATE,
                before, emergencyPoolService.queryById(bo.getPoolId()), "修改应急池信息");
        }
        return toAjax(result);
    }

    /**
     * 修改应急池状态。
     */
    @SaCheckPermission("gis:emergencyPool:status")
    @Log(title = "应急池信息", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisEmergencyPoolBo bo) {
        GisEmergencyPoolVo before = emergencyPoolService.queryById(bo.getPoolId());
        Boolean result = emergencyPoolService.updateStatus(bo.getPoolId(), bo.getStatus());
        if (Boolean.TRUE.equals(result)) {
            GisChangeOperationTypeEnum operationType = GisCommonStatusEnum.ENABLED.getCode().equals(bo.getStatus())
                ? GisChangeOperationTypeEnum.ENABLE : GisChangeOperationTypeEnum.DISABLE;
            auditLogService.recordChange(GisChangeBizTypeEnum.EMERGENCY_POOL, bo.getPoolId(), operationType,
                before, emergencyPoolService.queryById(bo.getPoolId()), "修改应急池状态");
        }
        return toAjax(result);
    }

    /**
     * 删除应急池信息。
     *
     * @param poolIds 应急池ID数组
     */
    @SaCheckPermission("gis:emergencyPool:remove")
    @Log(title = "应急池信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{poolIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] poolIds) {
        List<GisEmergencyPoolVo> beforeList = List.of(poolIds).stream().map(emergencyPoolService::queryById).toList();
        Boolean result = emergencyPoolService.deleteWithValidByIds(List.of(poolIds), true);
        if (Boolean.TRUE.equals(result)) {
            for (GisEmergencyPoolVo before : beforeList) {
                if (before != null) {
                    auditLogService.recordChange(GisChangeBizTypeEnum.EMERGENCY_POOL, before.getPoolId(), GisChangeOperationTypeEnum.DELETE,
                        before, null, "删除应急池信息");
                }
            }
        }
        return toAjax(result);
    }
}
