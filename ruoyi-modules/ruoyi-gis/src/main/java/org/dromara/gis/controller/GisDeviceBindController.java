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
import org.dromara.gis.domain.bo.GisDeviceBindBo;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.enums.GisChangeBizTypeEnum;
import org.dromara.gis.enums.GisChangeOperationTypeEnum;
import org.dromara.gis.enums.GisExportResultStatusEnum;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.gis.service.IGisDeviceBindService;
import org.dromara.system.api.FormLockService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * 设备点位绑定关系控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/device-bind")
public class GisDeviceBindController extends BaseController {

    private final IGisDeviceBindService deviceBindService;
    private final GisExcelImportService excelImportService;
    private final GisAuditLogService auditLogService;
    private final FormLockService formLockService;

    /**
     * 查询设备点位绑定关系列表。
     */
    @SaCheckPermission("gis:deviceBind:list")
    @GetMapping("/list")
    public R<PageResult<GisDeviceBindVo>> list(GisDeviceBindBo bo, PageQuery pageQuery) {
        return R.ok(deviceBindService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出设备点位绑定关系列表。
     *
     * @param bo       查询条件
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:deviceBind:export")
    @Log(title = "设备点位绑定关系", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisDeviceBindBo bo, HttpServletResponse response) {
        List<GisDeviceBindVo> list = deviceBindService.queryList(bo);
        ExcelBuilder.of(list, GisDeviceBindVo.class).sheetName("设备点位绑定关系").toResponse(response);
        auditLogService.recordExport("device-bind", bo, list.size(), GisExportResultStatusEnum.SUCCESS.getCode(), "导出设备点位绑定关系");
    }

    /**
     * 下载设备点位绑定关系导入模板。
     *
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:deviceBind:import")
    @GetMapping("/template")
    public void template(HttpServletResponse response) {
        ExcelBuilder.of(new ArrayList<>(), GisDeviceBindBo.class).sheetName("设备点位绑定关系").toResponse(response);
    }

    /**
     * 导入设备点位绑定关系。
     *
     * @param file 导入文件
     */
    @SaCheckPermission("gis:deviceBind:import")
    @Log(title = "设备点位绑定关系", businessType = BusinessType.IMPORT)
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Void> importData(@RequestPart("file") MultipartFile file) throws Exception {
        ExcelResult<GisDeviceBindBo> result = ExcelBuilder.read(file.getInputStream(), GisDeviceBindBo.class)
            .validate(false)
            .failFast(false)
            .doRead();
        return R.ok(excelImportService.importData("device-bind", file.getOriginalFilename(), result, deviceBindService::insertByBo, this::deviceBindLabel));
    }

    /**
     * 获取设备点位绑定关系详情。
     *
     * @param bindId 绑定ID
     */
    @SaCheckPermission("gis:deviceBind:query")
    @GetMapping("/{bindId}")
    public R<GisDeviceBindVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long bindId) {
        return R.ok(deviceBindService.queryById(bindId));
    }

    /**
     * 新增设备点位绑定关系。
     */
    @SaCheckPermission("gis:deviceBind:add")
    @Log(title = "设备点位绑定关系", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisDeviceBindBo bo) {
        Boolean result = deviceBindService.insertByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.DEVICE_BIND, bo.getBindId(), GisChangeOperationTypeEnum.INSERT,
                null, deviceBindService.queryById(bo.getBindId()), "新增设备点位绑定关系");
        }
        return toAjax(result);
    }

    /**
     * 删除设备点位绑定关系。
     *
     * @param bindIds 绑定ID数组
     */
    @SaCheckPermission("gis:deviceBind:remove")
    @Log(title = "设备点位绑定关系", businessType = BusinessType.DELETE)
    @DeleteMapping("/{bindIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] bindIds) {
        List<GisDeviceBindVo> beforeList = List.of(bindIds).stream().map(deviceBindService::queryById).toList();
        Boolean result = deviceBindService.deleteWithValidByIds(List.of(bindIds));
        if (Boolean.TRUE.equals(result)) {
            for (GisDeviceBindVo before : beforeList) {
                if (before != null) {
                    auditLogService.recordChange(GisChangeBizTypeEnum.DEVICE_BIND, before.getBindId(), GisChangeOperationTypeEnum.DELETE,
                        before, null, "删除设备点位绑定关系");
                }
            }
        }
        return toAjax(result);
    }

    /**
     * 修改设备点位绑定关系。
     */
    @SaCheckPermission("gis:deviceBind:edit")
    @Log(title = "设备点位绑定关系", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisDeviceBindBo bo) {
        formLockService.checkOwned("gis:device-bind", String.valueOf(bo.getBindId()));
        GisDeviceBindVo before = deviceBindService.queryById(bo.getBindId());
        Boolean result = deviceBindService.updateByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.DEVICE_BIND, bo.getBindId(), GisChangeOperationTypeEnum.UPDATE,
                before, deviceBindService.queryById(bo.getBindId()), "修改设备点位绑定关系");
        }
        return toAjax(result);
    }

    /**
     * 修改设备点位绑定状态。
     */
    @SaCheckPermission("gis:deviceBind:status")
    @Log(title = "设备点位绑定关系", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisDeviceBindBo bo) {
        GisDeviceBindVo before = deviceBindService.queryById(bo.getBindId());
        Boolean result = deviceBindService.updateStatus(bo.getBindId(), bo.getBindStatus());
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.DEVICE_BIND, bo.getBindId(), GisChangeOperationTypeEnum.UPDATE,
                before, deviceBindService.queryById(bo.getBindId()), "修改设备点位绑定状态");
        }
        return toAjax(result);
    }

    /**
     * 按设备查询绑定点位。
     *
     * @param deviceId 设备ID
     */
    @SaCheckPermission("gis:deviceBind:list")
    @GetMapping("/by-device/{deviceId}")
    public R<List<GisDeviceBindVo>> byDevice(@NotNull(message = "设备ID不能为空") @PathVariable Long deviceId) {
        return R.ok(deviceBindService.queryByDeviceId(deviceId));
    }

    /**
     * 按业务点位查询绑定设备。
     *
     * @param targetType 绑定对象类型
     * @param targetId   绑定对象ID
     */
    @SaCheckPermission("gis:deviceBind:list")
    @GetMapping("/by-target")
    public R<List<GisDeviceBindVo>> byTarget(
        @NotNull(message = "绑定对象类型不能为空") String targetType,
        @NotNull(message = "绑定对象ID不能为空") Long targetId
    ) {
        return R.ok(deviceBindService.queryByTarget(targetType, targetId));
    }

    /**
     * 构建设备绑定导入行标识。
     *
     * @param bo 绑定导入行
     * @return 行标识
     */
    private String deviceBindLabel(GisDeviceBindBo bo) {
        return bo.getDeviceId() + "-" + bo.getTargetType() + "-" + bo.getTargetId();
    }
}
