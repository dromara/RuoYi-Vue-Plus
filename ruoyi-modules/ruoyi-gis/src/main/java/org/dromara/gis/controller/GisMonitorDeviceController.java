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
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisEnterpriseBriefVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisChangeBizTypeEnum;
import org.dromara.gis.enums.GisChangeOperationTypeEnum;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisExportResultStatusEnum;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.gis.service.IGisDeviceBindService;
import org.dromara.gis.service.IGisMonitorDeviceService;
import org.dromara.system.api.FormLockService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * 监测设备控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/monitor-device")
public class GisMonitorDeviceController extends BaseController {

    private final IGisMonitorDeviceService monitorDeviceService;
    private final IGisDeviceBindService deviceBindService;
    private final GisExcelImportService excelImportService;
    private final GisAuditLogService auditLogService;
    private final FormLockService formLockService;

    /**
     * 查询监测设备列表。
     */
    @SaCheckPermission("gis:monitorDevice:list")
    @GetMapping("/list")
    public R<PageResult<GisMonitorDeviceVo>> list(GisMonitorDeviceBo bo, PageQuery pageQuery) {
        return R.ok(monitorDeviceService.queryPageList(bo, pageQuery));
    }

    /**
     * 分页查询监控设备列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 监控设备分页列表
     */
    @SaCheckPermission("gis:monitorDevice:list")
    @GetMapping("/monitor/list")
    public R<PageResult<GisMonitorDeviceVo>> monitorList(GisMonitorDeviceBo bo, PageQuery pageQuery) {
        return R.ok(monitorDeviceService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出监测设备列表。
     *
     * @param bo       查询条件
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:monitorDevice:export")
    @Log(title = "监测设备", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisMonitorDeviceBo bo, HttpServletResponse response) {
        List<GisMonitorDeviceVo> list = monitorDeviceService.queryList(bo);
        ExcelBuilder.of(list, GisMonitorDeviceVo.class).sheetName("监测设备").toResponse(response);
        auditLogService.recordExport("monitor-device", bo, list.size(), GisExportResultStatusEnum.SUCCESS.getCode(), "导出监测设备");
    }

    /**
     * 下载监测设备导入模板。
     *
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:monitorDevice:import")
    @GetMapping("/template")
    public void template(HttpServletResponse response) {
        ExcelBuilder.of(new ArrayList<>(), GisMonitorDeviceBo.class).sheetName("监测设备").toResponse(response);
    }

    /**
     * 导入监测设备。
     *
     * @param file 导入文件
     */
    @SaCheckPermission("gis:monitorDevice:import")
    @Log(title = "监测设备", businessType = BusinessType.IMPORT)
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Void> importData(@RequestPart("file") MultipartFile file) throws Exception {
        ExcelResult<GisMonitorDeviceBo> result = ExcelBuilder.read(file.getInputStream(), GisMonitorDeviceBo.class)
            .validate(false)
            .failFast(false)
            .doRead();
        return R.ok(excelImportService.importData("monitor-device", file.getOriginalFilename(), result, monitorDeviceService::insertByBo, GisMonitorDeviceBo::getDeviceCode));
    }

    /**
     * 获取监测设备详情。
     *
     * @param deviceId 设备ID
     */
    @SaCheckPermission("gis:monitorDevice:query")
    @GetMapping("/{deviceId}")
    public R<GisMonitorDeviceVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long deviceId) {
        return R.ok(monitorDeviceService.queryById(deviceId));
    }

    /**
     * 新增监测设备。
     */
    @SaCheckPermission("gis:monitorDevice:add")
    @Log(title = "监测设备", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisMonitorDeviceBo bo) {
        Boolean result = monitorDeviceService.insertByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.MONITOR_DEVICE, bo.getDeviceId(), GisChangeOperationTypeEnum.INSERT,
                null, monitorDeviceService.queryById(bo.getDeviceId()), "新增监测设备");
        }
        return toAjax(result);
    }

    /**
     * 修改监测设备。
     */
    @SaCheckPermission("gis:monitorDevice:edit")
    @Log(title = "监测设备", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisMonitorDeviceBo bo) {
        formLockService.checkOwned("gis:monitor-device", String.valueOf(bo.getDeviceId()));
        GisMonitorDeviceVo before = monitorDeviceService.queryById(bo.getDeviceId());
        Boolean result = monitorDeviceService.updateByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange(GisChangeBizTypeEnum.MONITOR_DEVICE, bo.getDeviceId(), GisChangeOperationTypeEnum.UPDATE,
                before, monitorDeviceService.queryById(bo.getDeviceId()), "修改监测设备");
        }
        return toAjax(result);
    }

    /**
     * 修改监测设备状态。
     */
    @SaCheckPermission("gis:monitorDevice:status")
    @Log(title = "监测设备", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisMonitorDeviceBo bo) {
        GisMonitorDeviceVo before = monitorDeviceService.queryById(bo.getDeviceId());
        Boolean result = monitorDeviceService.updateStatus(bo.getDeviceId(), bo.getStatus());
        if (Boolean.TRUE.equals(result)) {
            GisChangeOperationTypeEnum operationType = GisCommonStatusEnum.ENABLED.getCode().equals(bo.getStatus())
                ? GisChangeOperationTypeEnum.ENABLE : GisChangeOperationTypeEnum.DISABLE;
            auditLogService.recordChange(GisChangeBizTypeEnum.MONITOR_DEVICE, bo.getDeviceId(), operationType,
                before, monitorDeviceService.queryById(bo.getDeviceId()), "修改监测设备状态");
        }
        return toAjax(result);
    }

    /**
     * 删除监测设备。
     *
     * @param deviceIds 设备ID数组
     */
    @SaCheckPermission("gis:monitorDevice:remove")
    @Log(title = "监测设备", businessType = BusinessType.DELETE)
    @DeleteMapping("/{deviceIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] deviceIds) {
        List<GisMonitorDeviceVo> beforeList = List.of(deviceIds).stream().map(monitorDeviceService::queryById).toList();
        Boolean result = monitorDeviceService.deleteWithValidByIds(List.of(deviceIds), true);
        if (Boolean.TRUE.equals(result)) {
            for (GisMonitorDeviceVo before : beforeList) {
                if (before != null) {
                    auditLogService.recordChange(GisChangeBizTypeEnum.MONITOR_DEVICE, before.getDeviceId(), GisChangeOperationTypeEnum.DELETE,
                        before, null, "删除监测设备");
                }
            }
        }
        return toAjax(result);
    }

    /**
     * 查询设备绑定点位。
     *
     * @param deviceId 设备ID
     */
    @SaCheckPermission("gis:deviceBind:list")
    @GetMapping("/{deviceId}/binds")
    public R<List<GisDeviceBindVo>> binds(@NotNull(message = "设备ID不能为空") @PathVariable Long deviceId) {
        return R.ok(deviceBindService.queryByDeviceId(deviceId));
    }

    /**
     * 查询设备关联的排水户（相关企业）。
     *
     * @param deviceId 设备ID
     */
    @SaCheckPermission("gis:monitorDevice:query")
    @GetMapping("/{deviceId}/relatedEnterprises")
    public R<List<GisEnterpriseBriefVo>> relatedEnterprises(
            @NotNull(message = "设备ID不能为空") @PathVariable Long deviceId) {
        return R.ok(monitorDeviceService.queryRelatedEnterprises(deviceId));
    }
}
