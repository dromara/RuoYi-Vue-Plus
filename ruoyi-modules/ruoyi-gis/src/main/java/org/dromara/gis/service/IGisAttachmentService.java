package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisAttachmentQueryBo;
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
     * @param bo 附件查询条件，全部字段可为空
     * @return 附件列表
     */
    List<GisAttachmentVo> queryList(GisAttachmentQueryBo bo);

    /**
     * 分页查询业务对象附件列表。
     * 仅当关联业务类型和关联业务标识同时非空时才执行业务归属与数据权限校验。
     *
     * @param bo        附件查询条件，全部字段可为空
     * @param pageQuery 分页参数
     * @return 附件分页列表
     */
    PageResult<GisAttachmentVo> queryPageList(GisAttachmentQueryBo bo, PageQuery pageQuery);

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
     * 上传字节数组附件，用于设备TCP线程等无MultipartFile场景。
     *
     * @param bizType        关联业务类型
     * @param bizId          关联业务标识
     * @param attachmentType 附件业务类型
     * @param remark         备注说明
     * @param fileName       文件名
     * @param contentType    内容类型
     * @param data           文件字节
     * @return 附件信息
     */
    GisAttachmentVo uploadBytes(String bizType, String bizId, String attachmentType, String remark,
                                String fileName, String contentType, byte[] data);

    /**
     * 下载附件。
     *
     * @param attachmentId 附件ID
     * @return 文件响应
     */
    ResponseEntity<byte[]> download(Long attachmentId);

    /**
     * 删除附件（物理删除附件记录并同步清理OSS对象）。
     *
     * @param attachmentIds 附件ID集合
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> attachmentIds);
}
