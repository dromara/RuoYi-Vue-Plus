package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisMarkerProcessRecordBo;
import org.dromara.gis.domain.vo.GisMarkerProcessRecordVo;
import org.dromara.gis.service.IGisMarkerProcessRecordService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS标注处理记录控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/marker")
public class GisMarkerProcessRecordController extends BaseController {

    private final IGisMarkerProcessRecordService processRecordService;

    /**
     * 查询标注点处理记录列表。
     *
     * @param markerId 标注点ID
     * @return 标注点处理记录列表
     */
    @SaCheckPermission("gis:marker:processRecord:list")
    @GetMapping("/{markerId}/process-records")
    public R<List<GisMarkerProcessRecordVo>> list(@NotNull(message = "标注点ID不能为空") @PathVariable Long markerId) {
        return R.ok(processRecordService.queryListByMarkerId(markerId));
    }

    /**
     * 新增标注点处理记录。
     *
     * @param markerId 标注点ID
     * @param bo       标注点处理记录
     * @return 操作结果
     */
    @SaCheckPermission("gis:marker:processRecord:add")
    @Log(title = "GIS标注处理记录", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping("/{markerId}/process-record")
    public R<Void> add(@NotNull(message = "标注点ID不能为空") @PathVariable Long markerId,
                       @Validated @RequestBody GisMarkerProcessRecordBo bo) {
        bo.setMarkerId(markerId);
        return toAjax(processRecordService.insertByBo(bo));
    }
}
