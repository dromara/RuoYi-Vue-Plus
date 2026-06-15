package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisMarkerAttachmentBo;
import org.dromara.gis.domain.vo.GisMarkerAttachmentVo;
import org.dromara.gis.service.IGisMarkerAttachmentService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS标注附件
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/marker-attachment")
public class GisMarkerAttachmentController extends BaseController {

    private final IGisMarkerAttachmentService attachmentService;

    /**
     * 查询标注附件列表。
     */
    @SaCheckPermission("gis:markerAttachment:list")
    @GetMapping("/list")
    public R<List<GisMarkerAttachmentVo>> list(GisMarkerAttachmentBo bo) {
        return R.ok(attachmentService.queryList(bo));
    }

    /**
     * 获取标注附件详细信息。
     *
     * @param attachmentId 附件ID
     */
    @SaCheckPermission("gis:markerAttachment:query")
    @GetMapping("/{attachmentId}")
    public R<GisMarkerAttachmentVo> getInfo(@NotNull(message = "附件ID不能为空")
                                            @PathVariable Long attachmentId) {
        return R.ok(attachmentService.queryById(attachmentId));
    }

    /**
     * 新增标注附件。
     */
    @SaCheckPermission("gis:markerAttachment:add")
    @Log(title = "GIS标注附件", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisMarkerAttachmentBo bo) {
        return toAjax(attachmentService.insertByBo(bo));
    }

    /**
     * 修改标注附件。
     */
    @SaCheckPermission("gis:markerAttachment:edit")
    @Log(title = "GIS标注附件", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisMarkerAttachmentBo bo) {
        return toAjax(attachmentService.updateByBo(bo));
    }

    /**
     * 删除标注附件。
     *
     * @param attachmentIds 附件ID数组
     */
    @SaCheckPermission("gis:markerAttachment:remove")
    @Log(title = "GIS标注附件", businessType = BusinessType.DELETE)
    @DeleteMapping("/{attachmentIds}")
    public R<Void> remove(@NotEmpty(message = "附件ID不能为空")
                          @PathVariable Long[] attachmentIds) {
        return toAjax(attachmentService.deleteWithValidByIds(List.of(attachmentIds), true));
    }
}
