package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisMarkerAttachmentBo;
import org.dromara.gis.domain.vo.GisMarkerAttachmentVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS标注附件 服务层
 *
 * @author Liu Hao
 */
public interface IGisMarkerAttachmentService {

    /**
     * 查询标注附件。
     *
     * @param attachmentId 附件ID
     * @return 标注附件
     */
    GisMarkerAttachmentVo queryById(Long attachmentId);

    /**
     * 查询标注附件列表。
     *
     * @param bo 查询条件
     * @return 标注附件列表
     */
    List<GisMarkerAttachmentVo> queryList(GisMarkerAttachmentBo bo);

    /**
     * 新增标注附件。
     *
     * @param bo 标注附件
     * @return true 新增成功，false 新增失败
     */
    Boolean insertByBo(GisMarkerAttachmentBo bo);

    /**
     * 修改标注附件。
     *
     * @param bo 标注附件
     * @return true 修改成功，false 修改失败
     */
    Boolean updateByBo(GisMarkerAttachmentBo bo);

    /**
     * 校验并批量删除标注附件。
     *
     * @param ids 待删除的附件ID集合
     * @param isValid 是否进行有效性校验
     * @return true 删除成功，false 删除失败
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    /**
     * 按标注ID批量删除附件。
     *
     * @param markerIds 标注ID集合
     * @return true 删除成功，false 删除失败
     */
    Boolean deleteByMarkerIds(Collection<Long> markerIds);
}
