package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisAttachmentQueryBo;
import org.dromara.gis.domain.vo.GisAttachmentVo;
import org.dromara.gis.service.IGisAttachmentService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * GIS通用附件控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/attachment")
public class GisAttachmentController extends BaseController {

    private final IGisAttachmentService attachmentService;

    /**
     * 查询业务对象附件列表。
     *
     * @param bo 附件查询条件，支持按关联业务类型、关联业务标识、附件业务类型和创建时间范围过滤
     * @return 附件列表
     */
    @SaCheckPermission("gis:attachment:list")
    @GetMapping("/list")
    public R<List<GisAttachmentVo>> list(GisAttachmentQueryBo bo) {
        return R.ok(attachmentService.queryList(bo));
    }

    /**
     * 分页查询业务对象附件列表。
     *
     * @param bo        附件查询条件，支持按关联业务类型、关联业务标识、附件业务类型和创建时间范围过滤
     * @param pageQuery 分页参数
     * @return 附件分页列表
     */
    @SaCheckPermission("gis:attachment:list")
    @GetMapping("/page")
    public R<PageResult<GisAttachmentVo>> page(GisAttachmentQueryBo bo, PageQuery pageQuery) {
        return R.ok(attachmentService.queryPageList(bo, pageQuery));
    }

    /**
     * 上传业务对象附件。
     *
     * @param bizType        关联业务类型
     * @param bizId          关联业务标识
     * @param attachmentType 附件业务类型
     * @param remark         备注说明
     * @param file           上传文件
     * @return 附件信息
     */
    @SaCheckPermission("gis:attachment:upload")
    @Log(title = "GIS通用附件", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<GisAttachmentVo> upload(
        @NotBlank(message = "业务类型不能为空") @RequestParam String bizType,
        @NotBlank(message = "业务标识不能为空") @RequestParam String bizId,
        @NotBlank(message = "附件类型不能为空") @RequestParam String attachmentType,
        @RequestParam(required = false) String remark,
        @RequestPart("file") MultipartFile file) {
        return R.ok(attachmentService.upload(bizType, bizId, attachmentType, remark, file));
    }

    /**
     * 下载附件。
     *
     * @param attachmentId 附件ID
     * @return 文件响应
     */
    @SaCheckPermission("gis:attachment:download")
    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<byte[]> download(
        @NotNull(message = "附件ID不能为空") @PathVariable Long attachmentId) {
        return attachmentService.download(attachmentId);
    }

    /**
     * 删除附件。
     *
     * @param attachmentIds 附件ID数组
     * @return 操作结果
     */
    @SaCheckPermission("gis:attachment:remove")
    @Log(title = "GIS通用附件", businessType = BusinessType.DELETE)
    @DeleteMapping("/{attachmentIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] attachmentIds) {
        return toAjax(attachmentService.deleteWithValidByIds(List.of(attachmentIds)));
    }
}
