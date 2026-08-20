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
import org.dromara.gis.domain.bo.GisHydraulicFacilityBo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityDetailVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.enums.GisChangeBizTypeEnum;
import org.dromara.gis.enums.GisChangeOperationTypeEnum;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisExportResultStatusEnum;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.gis.service.IGisHydraulicFacilityService;
import org.dromara.gis.service.impl.GisHydraulicFacilityDetailService;
import org.dromara.system.api.FormLockService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * 河道水利设施控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/hydraulicFacility")
public class GisHydraulicFacilityController extends BaseController {

    private final IGisHydraulicFacilityService hydraulicFacilityService;
    private final GisHydraulicFacilityDetailService hydraulicFacilityDetailService;
    private final GisExcelImportService excelImportService;
    private final GisAuditLogService auditLogService;
    private final FormLockService formLockService;

    /**
     * 查询河道水利设施列表。
     */
    @SaCheckPermission("gis:hydraulicFacility:list")
    @GetMapping("/list")
    public R<PageResult<GisHydraulicFacilityVo>> list(GisHydraulicFacilityBo bo, PageQuery pageQuery) {
        return R.ok(hydraulicFacilityService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出河道水利设施列表。
     *
     * @param bo       查询条件
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:hydraulicFacility:export")
    @Log(title = "河道水利设施", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisHydraulicFacilityBo bo, HttpServletResponse response) {
        List<GisHydraulicFacilityVo> list = hydraulicFacilityService.queryList(bo);
        ExcelBuilder.of(list, GisHydraulicFacilityVo.class).sheetName("河道水利设施").toResponse(response);
        auditLogService.recordExport("hydraulicFacility", bo, list.size(), GisExportResultStatusEnum.SUCCESS.getCode(), "导出河道水利设施");
    }

    /**
     * 下载河道水利设施导入模板。
     *
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:hydraulicFacility:import")
    @GetMapping("/template")
    public void template(HttpServletResponse response) {
        ExcelBuilder.of(new ArrayList<>(), GisHydraulicFacilityBo.class).sheetName("河道水利设施").toResponse(response);
    }

    /**
     * 导入河道水利设施。
     *
     * @param file 导入文件
     */
    @SaCheckPermission("gis:hydraulicFacility:import")
    @Log(title = "河道水利设施", businessType = BusinessType.IMPORT)
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Void> importData(@RequestPart("file") MultipartFile file) throws Exception {
        ExcelResult<GisHydraulicFacilityBo> result = ExcelBuilder.read(file.getInputStream(), GisHydraulicFacilityBo.class)
            .validate(false)
            .failFast(false)
            .doRead();
        return R.ok(excelImportService.importData("hydraulicFacility", file.getOriginalFilename(), result, hydraulicFacilityService::insertByBo, GisHydraulicFacilityBo::getFacilityCode));
    }

    /**
     * 获取河道水利设施详情。
     *
     * @param facilityId 水利设施ID
     */
    @SaCheckPermission("gis:hydraulicFacility:query")
    @GetMapping("/{facilityId}")
    public R<GisHydraulicFacilityVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long facilityId) {
        return R.ok(hydraulicFacilityService.queryById(facilityId));
    }

    /**
     * 获取水利设施及关联设备详情。
     *
     * @param facilityId 水利设施ID
     * @return 水利设施及关联设备详情
     */
    @SaCheckPermission("gis:hydraulicFacility:query")
    @GetMapping("/{facilityId}/detail")
    public R<GisHydraulicFacilityDetailVo> detail(@NotNull(message = "主键不能为空") @PathVariable Long facilityId) {
        return R.ok(hydraulicFacilityDetailService.queryDetail(facilityId));
    }

    /**
     * 新增河道水利设施。
     */
    @SaCheckPermission("gis:hydraulicFacility:add")
    @Log(title = "河道水利设施", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisHydraulicFacilityBo bo) {
        Boolean result = hydraulicFacilityService.insertByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.HYDRAULIC_FACILITY, bo.getFacilityId(), GisChangeOperationTypeEnum.INSERT,
                null, hydraulicFacilityService.queryById(bo.getFacilityId()), "新增河道水利设施");
        }
        return toAjax(result);
    }

    /**
     * 修改河道水利设施。
     */
    @SaCheckPermission("gis:hydraulicFacility:edit")
    @Log(title = "河道水利设施", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisHydraulicFacilityBo bo) {
        formLockService.checkOwned("gis:hydraulic-facility", String.valueOf(bo.getFacilityId()));
        GisHydraulicFacilityVo before = hydraulicFacilityService.queryById(bo.getFacilityId());
        Boolean result = hydraulicFacilityService.updateByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.HYDRAULIC_FACILITY, bo.getFacilityId(), GisChangeOperationTypeEnum.UPDATE,
                before, hydraulicFacilityService.queryById(bo.getFacilityId()), "修改河道水利设施");
        }
        return toAjax(result);
    }

    /**
     * 修改河道水利设施状态。
     */
    @SaCheckPermission("gis:hydraulicFacility:status")
    @Log(title = "河道水利设施", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisHydraulicFacilityBo bo) {
        GisHydraulicFacilityVo before = hydraulicFacilityService.queryById(bo.getFacilityId());
        Boolean result = hydraulicFacilityService.updateStatus(bo.getFacilityId(), bo.getStatus());
        if (Boolean.TRUE.equals(result)) {
            GisChangeOperationTypeEnum operationType = GisCommonStatusEnum.ENABLED.getCode().equals(bo.getStatus())
                ? GisChangeOperationTypeEnum.ENABLE : GisChangeOperationTypeEnum.DISABLE;
            auditLogService.recordChange(GisChangeBizTypeEnum.HYDRAULIC_FACILITY, bo.getFacilityId(), operationType,
                before, hydraulicFacilityService.queryById(bo.getFacilityId()), "修改河道水利设施状态");
        }
        return toAjax(result);
    }

    /**
     * 删除河道水利设施。
     *
     * @param facilityIds 水利设施ID数组
     */
    @SaCheckPermission("gis:hydraulicFacility:remove")
    @Log(title = "河道水利设施", businessType = BusinessType.DELETE)
    @DeleteMapping("/{facilityIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] facilityIds) {
        List<GisHydraulicFacilityVo> beforeList = List.of(facilityIds).stream().map(hydraulicFacilityService::queryById).toList();
        Boolean result = hydraulicFacilityService.deleteWithValidByIds(List.of(facilityIds), true);
        if (Boolean.TRUE.equals(result)) {
            for (GisHydraulicFacilityVo before : beforeList) {
                if (before != null) {
                    auditLogService.recordChange(GisChangeBizTypeEnum.HYDRAULIC_FACILITY, before.getFacilityId(), GisChangeOperationTypeEnum.DELETE,
                        before, null, "删除河道水利设施");
                }
            }
        }
        return toAjax(result);
    }
}
