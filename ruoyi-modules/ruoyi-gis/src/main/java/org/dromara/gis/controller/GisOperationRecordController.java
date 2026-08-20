package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisOperationRecordBo;
import org.dromara.gis.domain.vo.GisOperationRecordVo;
import org.dromara.gis.service.IGisOperationRecordService;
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
 * GIS要素运维记录控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/operation-record")
public class GisOperationRecordController extends BaseController {

    private final IGisOperationRecordService operationRecordService;

    /**
     * 查询GIS要素运维记录列表。
     *
     * @param bo 查询条件
     * @return 运维记录列表
     */
    @SaCheckPermission("gis:operationRecord:list")
    @GetMapping("/list")
    public R<List<GisOperationRecordVo>> list(GisOperationRecordBo bo) {
        return R.ok(operationRecordService.queryList(bo));
    }

    /**
     * 新增GIS要素运维记录。
     *
     * @param bo 运维记录
     * @return 操作结果
     */
    @SaCheckPermission("gis:operationRecord:add")
    @Log(title = "GIS要素运维记录", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated @RequestBody GisOperationRecordBo bo) {
        return toAjax(operationRecordService.insertByBo(bo));
    }

    /**
     * 删除GIS要素运维记录。
     *
     * @param recordIds 运维记录ID集合
     * @return 操作结果
     */
    @SaCheckPermission("gis:operationRecord:remove")
    @Log(title = "GIS要素运维记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{recordIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空")
                          @PathVariable Long[] recordIds) {
        return toAjax(operationRecordService.deleteWithValidByIds(List.of(recordIds), true));
    }
}
