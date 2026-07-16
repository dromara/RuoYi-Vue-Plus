package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisPipelineOperationRecordBo;
import org.dromara.gis.domain.vo.GisPipelineOperationRecordVo;
import org.dromara.gis.service.IGisPipelineOperationRecordService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS管网运维记录控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/pipeline")
public class GisPipelineOperationRecordController extends BaseController {

    private final IGisPipelineOperationRecordService operationRecordService;

    /**
     * 查询管网运维记录列表。
     *
     * @param pipelineId 管网ID
     * @param bo         查询条件
     * @return 管网运维记录列表
     */
    @SaCheckPermission("gis:pipeline:operationRecord:list")
    @GetMapping("/{pipelineId}/operation-records")
    public R<List<GisPipelineOperationRecordVo>> list(
        @NotNull(message = "管网ID不能为空") @PathVariable Long pipelineId,
        GisPipelineOperationRecordBo bo) {
        return R.ok(operationRecordService.queryListByPipelineId(pipelineId, bo));
    }

    /**
     * 新增管网运维记录。
     *
     * @param pipelineId 管网ID
     * @param bo         管网运维记录
     * @return 操作结果
     */
    @SaCheckPermission("gis:pipeline:operationRecord:add")
    @Log(title = "GIS管网运维记录", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping("/{pipelineId}/operation-record")
    public R<Void> add(@NotNull(message = "管网ID不能为空") @PathVariable Long pipelineId,
                       @Validated @RequestBody GisPipelineOperationRecordBo bo) {
        bo.setPipelineId(pipelineId);
        return toAjax(operationRecordService.insertByBo(bo));
    }

    /**
     * 删除管网运维记录。
     *
     * @param recordIds 运维记录ID集合
     * @return 操作结果
     */
    @SaCheckPermission("gis:pipeline:operationRecord:remove")
    @Log(title = "GIS管网运维记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/operation-record/{recordIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空")
                          @PathVariable Long[] recordIds) {
        return toAjax(operationRecordService.deleteWithValidByIds(List.of(recordIds), true));
    }
}
