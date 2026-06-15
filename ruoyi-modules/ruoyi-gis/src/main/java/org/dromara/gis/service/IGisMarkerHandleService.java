package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisMarkerHandleBo;
import org.dromara.gis.domain.vo.GisMarkerHandleVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS标注处理记录 服务层
 *
 * @author Liu Hao
 */
public interface IGisMarkerHandleService {

    /**
     * 查询标注处理记录。
     *
     * @param handleId 处理记录ID
     * @return 标注处理记录
     */
    GisMarkerHandleVo queryById(Long handleId);

    /**
     * 查询标注处理记录列表。
     *
     * @param bo 查询条件
     * @return 标注处理记录列表
     */
    List<GisMarkerHandleVo> queryList(GisMarkerHandleBo bo);

    /**
     * 新增标注处理记录。
     *
     * @param bo 标注处理记录
     * @return true 新增成功，false 新增失败
     */
    Boolean insertByBo(GisMarkerHandleBo bo);

    /**
     * 校验并批量删除标注处理记录。
     *
     * @param ids 待删除的处理记录ID集合
     * @param isValid 是否进行有效性校验
     * @return true 删除成功，false 删除失败
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    /**
     * 按标注ID批量删除处理记录。
     *
     * @param markerIds 标注ID集合
     * @return true 删除成功，false 删除失败
     */
    Boolean deleteByMarkerIds(Collection<Long> markerIds);
}
