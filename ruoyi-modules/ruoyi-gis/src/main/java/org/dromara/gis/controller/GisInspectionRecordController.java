package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisInspectionRecordBo;
import org.dromara.gis.domain.vo.GisInspectionRecordVo;
import org.dromara.gis.enums.GisInspectionBizTypeEnum;
import org.dromara.gis.service.IGisInspectionRecordService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * GIS检测记录控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/inspection-record")
public class GisInspectionRecordController extends BaseController {

    private final IGisInspectionRecordService inspectionRecordService;

    /** 按关联对象查询检测记录。 */
    @SaCheckPermission("gis:inspectionRecord:query")
    @GetMapping("/by-biz")
    public R<GisInspectionRecordVo> queryByBiz(@RequestParam("bizType") GisInspectionBizTypeEnum bizType,
                                                @RequestParam("bizId") Long bizId) {
        return R.ok(inspectionRecordService.queryByBiz(bizType.getCode(), bizId));
    }

    /** 新增检测记录。 */
    @SaCheckPermission("gis:inspectionRecord:add")
    @Log(title = "GIS检测记录", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisInspectionRecordBo bo) {
        return toAjax(inspectionRecordService.insertByBo(bo));
    }

    /** 修改检测记录。 */
    @SaCheckPermission("gis:inspectionRecord:edit")
    @Log(title = "GIS检测记录", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisInspectionRecordBo bo) {
        return toAjax(inspectionRecordService.updateByBo(bo));
    }

    /** 删除检测记录。 */
    @SaCheckPermission("gis:inspectionRecord:remove")
    @Log(title = "GIS检测记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{inspectionIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] inspectionIds) {
        return toAjax(inspectionRecordService.deleteByIds(List.of(inspectionIds)));
    }
}
