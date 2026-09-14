package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBo;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.bo.GisMonitorDeviceLatestQueryBo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceLatestGroupVo;
import org.dromara.gis.enums.GisExportResultStatusEnum;
import org.dromara.gis.enums.GisMonitorDataSourceTypeEnum;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.gis.service.IGisMonitorDataHistoryService;
import org.dromara.gis.service.IGisMonitorDataLatestService;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * GIS监测数据控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/monitor-data")
public class GisMonitorDataController extends BaseController {

    private final IGisMonitorDataLatestService latestService;
    private final IGisMonitorDataHistoryService historyService;
    private final IGisMonitorDataWriteService writeService;
    private final GisAuditLogService auditLogService;

    /**
     * 查询最新监测数据列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 最新监测数据分页列表
     */
    @SaCheckPermission("gis:monitorData:latest")
    @GetMapping("/latest/list")
    public R<PageResult<GisMonitorDataLatestVo>> latest(GisMonitorDataLatestBo bo, PageQuery pageQuery) {
        return R.ok(latestService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询某台设备最新指标数据。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @param type       时间粒度，可选值：MINUTE（分钟值，默认，返回设备最新原始值）、HOUR（小时值，返回最近小时聚合平均值）、
     *                   DAY（日均值，返回最近日期聚合平均值）；为空或未知值时按 MINUTE 处理
     * @return 最新指标数据列表
     */
    @SaCheckPermission("gis:monitorData:latest")
    @GetMapping("/device/{deviceId}/latest")
    public R<List<GisMonitorDataLatestVo>> deviceLatest(
        @NotNull(message = "设备ID不能为空") @PathVariable Long deviceId,
        @RequestParam(required = false) String metricCode,
        @RequestParam(required = false) String type) {
        return R.ok(latestService.queryDeviceLatest(deviceId, metricCode, type));
    }

    /**
     * 查询多个设备的最新指标数据。
     *
     * @param bo 多设备查询条件
     * @return 按设备分组的最新指标数据
     */
    @SaCheckPermission("gis:monitorData:latest")
    @GetMapping("/devices/latest")
    public R<List<GisMonitorDeviceLatestGroupVo>> devicesLatest(GisMonitorDeviceLatestQueryBo bo) {
        return R.ok(latestService.queryDevicesLatest(bo));
    }

    /**
     * 查询历史监测数据列表。
     *
     * <p>采集时间必填：{@code params.beginTime}/{@code params.endTime} 未指定时按今年整年兜底。</p>
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 历史监测数据分页列表
     */
    @SaCheckPermission("gis:monitorData:history")
    @GetMapping("/history/list")
    public R<PageResult<GisMonitorDataHistoryVo>> history(GisMonitorDataHistoryBo bo, PageQuery pageQuery) {
        return R.ok(historyService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出历史监测数据列表。
     *
     * <p>采集时间必填：{@code params.beginTime}/{@code params.endTime} 未指定时按今年整年兜底。
     * 导出文件名由前端按 {设备名}-{指标名}-历史数据-{时间} 规则生成。</p>
     *
     * @param bo       查询条件（设备、指标、采集时间范围等）
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:monitorData:export")
    @Log(title = "监测数据", businessType = BusinessType.EXPORT)
    @RepeatSubmit
    @PostMapping("/history/export")
    public void exportHistory(GisMonitorDataHistoryBo bo, HttpServletResponse response) {
        List<GisMonitorDataHistoryVo> list = historyService.queryList(bo);
        ExcelBuilder.of(list, GisMonitorDataHistoryVo.class).sheetName("历史监测数据").toResponse(response);
        auditLogService.recordExport("monitorData", bo, list.size(), GisExportResultStatusEnum.SUCCESS.getCode(), "导出历史监测数据");
    }

    /**
     * 查询某台设备历史指标数据。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @param type       时间粒度，可选值：MINUTE（分钟值，默认，返回原始历史数据）、HOUR（小时值，按小时聚合平均值）、
     *                   DAY（日均值，按天聚合平均值）；为空或未知值时按 MINUTE 处理
     * @param beginTime  采集开始时间
     * @param endTime    采集结束时间
     * @param pageQuery  分页参数
     * @return 历史指标数据分页列表
     */
    @SaCheckPermission("gis:monitorData:history")
    @GetMapping("/device/{deviceId}/history")
    public R<PageResult<GisMonitorDataHistoryVo>> deviceHistory(
        @NotNull(message = "设备ID不能为空") @PathVariable Long deviceId,
        @RequestParam(required = false) String metricCode,
        @RequestParam(required = false) String type,
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") @RequestParam(required = false) LocalDateTime beginTime,
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") @RequestParam(required = false) LocalDateTime endTime,
        PageQuery pageQuery) {
        return R.ok(historyService.queryDeviceHistory(deviceId, metricCode, type, beginTime, endTime, pageQuery));
    }

    /**
     * 手工写入监测数据。
     *
     * @param bo 监测数据写入请求
     * @return 历史监测数据
     */
    @SaCheckPermission("gis:monitorData:write")
    @Log(title = "监测数据", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping("/manual")
    public R<GisMonitorDataHistoryVo> manual(@Validated @RequestBody GisMonitorDataWriteBo bo) {
        if (StringUtils.isBlank(bo.getSourceType())) {
            bo.setSourceType(GisMonitorDataSourceTypeEnum.MANUAL.getCode());
        }
        return R.ok(writeService.write(bo));
    }

    /**
     * 模拟写入监测数据。
     *
     * @param bo 监测数据写入请求
     * @return 历史监测数据
     */
    @SaCheckPermission("gis:monitorData:simulate")
    @Log(title = "监测数据", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping("/simulate")
    public R<GisMonitorDataHistoryVo> simulate(@Validated @RequestBody GisMonitorDataWriteBo bo) {
        if (StringUtils.isBlank(bo.getSourceType())) {
            bo.setSourceType(GisMonitorDataSourceTypeEnum.SIMULATE.getCode());
        }
        return R.ok(writeService.write(bo));
    }
}
