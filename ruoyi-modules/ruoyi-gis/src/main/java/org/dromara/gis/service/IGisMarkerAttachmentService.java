package org.dromara.gis.service;

import org.dromara.gis.domain.vo.GisMarkerAttachmentVo;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.List;

/**
 * GIS标注图片Service接口。
 *
 * @author Liu Hao
 */
public interface IGisMarkerAttachmentService {

    /**
     * 查询标注点图片列表。
     *
     * @param markerId 标注点ID
     * @return 标注点图片列表
     */
    List<GisMarkerAttachmentVo> queryListByMarkerId(Long markerId);

    /**
     * 上传标注点图片。
     *
     * @param markerId 标注点ID
     * @param file     上传图片文件
     * @return 标注图片信息
     */
    GisMarkerAttachmentVo upload(Long markerId, MultipartFile file);

    /**
     * 下载标注图片。
     *
     * @param attachmentId 标注图片ID
     * @return 图片文件响应
     */
    ResponseEntity<byte[]> download(Long attachmentId);

    /**
     * 删除标注图片。
     *
     * @param attachmentIds 标注图片ID集合
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> attachmentIds);
}
