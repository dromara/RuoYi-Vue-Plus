package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisWarningBatchProcessBo;
import org.dromara.gis.domain.bo.GisWarningRecordBo;
import org.dromara.gis.domain.vo.GisWarningRecordVo;
import org.dromara.gis.service.IGisWarningRecordService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * GIS预警记录控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/warning-record")
public class GisWarningRecordController extends BaseController {

    private final IGisWarningRecordService warningRecordService;

    /** 查询预警记录列表。 */
    @SaCheckPermission("gis:warningRecord:list")
    @GetMapping("/list")
    public R<PageResult<GisWarningRecordVo>> list(GisWarningRecordBo bo, PageQuery pageQuery) {
        return R.ok(warningRecordService.queryPageList(bo, pageQuery));
    }

    /** 查询预警记录详情。 */
    @SaCheckPermission("gis:warningRecord:query")
    @GetMapping("/{warningId}")
    public R<GisWarningRecordVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long warningId) {
        return R.ok(warningRecordService.queryById(warningId));
    }

    /** 接收预警。 */
    @SaCheckPermission("gis:warningRecord:process")
    @Log(title = "预警记录", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/{warningId}/accept")
    public R<Boolean> accept(@PathVariable Long warningId) {
        return R.ok(warningRecordService.accept(warningId));
    }

    /** 处置预警。 */
    @SaCheckPermission("gis:warningRecord:process")
    @Log(title = "预警记录", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/{warningId}/process")
    public R<Boolean> process(@PathVariable Long warningId, @RequestBody GisWarningRecordBo bo) {
        return R.ok(warningRecordService.process(warningId, bo.getProcessContent(), bo.getAttachmentIds()));
    }

    /** 关闭预警。 */
    @SaCheckPermission("gis:warningRecord:process")
    @Log(title = "预警记录", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/{warningId}/close")
    public R<Boolean> close(@PathVariable Long warningId, @RequestBody GisWarningRecordBo bo) {
        return R.ok(warningRecordService.close(warningId, bo.getProcessContent()));
    }

    /** 标记误报。 */
    @SaCheckPermission("gis:warningRecord:process")
    @Log(title = "预警记录", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/{warningId}/false-positive")
    public R<Boolean> falsePositive(@PathVariable Long warningId, @RequestBody GisWarningRecordBo bo) {
        return R.ok(warningRecordService.markFalsePositive(warningId, bo.getProcessContent()));
    }

    /** 批量处置预警。 */
    @SaCheckPermission("gis:warningRecord:process")
    @Log(title = "预警记录", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/batch-process")
    public R<Boolean> batchProcess(@Validated @RequestBody GisWarningBatchProcessBo bo) {
        return R.ok(warningRecordService.batchProcess(bo));
    }
}
