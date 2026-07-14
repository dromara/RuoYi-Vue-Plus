package org.dromara.gis.service;

import org.dromara.gis.domain.vo.GisAttachmentVo;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.List;

/**
 * GIS通用附件Service接口。
 *
 * @author Liu Hao
 */
public interface IGisAttachmentService {

    /**
     * 查询业务对象附件列表。
     *
     * @param bizType        关联业务类型
     * @param bizId          关联业务标识
     * @param attachmentType 附件业务类型，可为空
     * @return 附件列表
     */
    List<GisAttachmentVo> queryList(String bizType, String bizId, String attachmentType);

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
    GisAttachmentVo upload(String bizType, String bizId, String attachmentType, String remark, MultipartFile file);

    /**
     * 下载附件。
     *
     * @param attachmentId 附件ID
     * @return 文件响应
     */
    ResponseEntity<byte[]> download(Long attachmentId);

    /**
     * 删除附件。
     *
     * @param attachmentIds 附件ID集合
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> attachmentIds);
}
