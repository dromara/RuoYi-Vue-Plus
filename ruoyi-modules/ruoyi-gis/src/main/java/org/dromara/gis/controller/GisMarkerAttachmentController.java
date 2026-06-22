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
import org.dromara.gis.domain.vo.GisMarkerAttachmentVo;
import org.dromara.gis.service.IGisMarkerAttachmentService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * GIS标注图片控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/marker")
public class GisMarkerAttachmentController extends BaseController {

    private final IGisMarkerAttachmentService attachmentService;

    /**
     * 查询标注点图片列表。
     *
     * @param markerId 标注点ID
     * @return 标注点图片列表
     */
    @SaCheckPermission("gis:marker:attachment:list")
    @GetMapping("/{markerId}/attachments")
    public R<List<GisMarkerAttachmentVo>> list(@NotNull(message = "标注点ID不能为空") @PathVariable Long markerId) {
        return R.ok(attachmentService.queryListByMarkerId(markerId));
    }

    /**
     * 上传标注点图片。
     *
     * @param markerId 标注点ID
     * @param file     上传图片文件
     * @return 标注图片信息
     */
    @SaCheckPermission("gis:marker:attachment:upload")
    @Log(title = "GIS标注图片", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping(value = "/{markerId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<GisMarkerAttachmentVo> upload(@NotNull(message = "标注点ID不能为空") @PathVariable Long markerId,
                                           @RequestPart("file") MultipartFile file) {
        return R.ok(attachmentService.upload(markerId, file));
    }

    /**
     * 下载标注图片。
     *
     * @param attachmentId 标注图片ID
     * @return 图片文件响应
     */
    @SaCheckPermission("gis:marker:attachment:download")
    @GetMapping("/attachments/{attachmentId}/download")
    public ResponseEntity<byte[]> download(@NotNull(message = "标注图片ID不能为空") @PathVariable Long attachmentId) {
        return attachmentService.download(attachmentId);
    }

    /**
     * 删除标注图片。
     *
     * @param attachmentIds 标注图片ID数组
     * @return 操作结果
     */
    @SaCheckPermission("gis:marker:attachment:remove")
    @Log(title = "GIS标注图片", businessType = BusinessType.DELETE)
    @DeleteMapping("/attachments/{attachmentIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] attachmentIds) {
        return toAjax(attachmentService.deleteWithValidByIds(List.of(attachmentIds)));
    }
}
