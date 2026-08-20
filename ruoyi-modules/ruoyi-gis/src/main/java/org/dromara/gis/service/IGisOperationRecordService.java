package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisOperationRecordBo;
import org.dromara.gis.domain.vo.GisOperationRecordVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS要素运维记录Service接口。
 *
 * @author Liu Hao
 */
public interface IGisOperationRecordService {

    /**
     * 查询运维记录详情。
     *
     * @param recordId 运维记录ID
     * @return 运维记录
     */
    GisOperationRecordVo queryById(Long recordId);

    /**
     * 查询GIS要素运维记录列表。
     *
     * @param bo 查询条件
     * @return 运维记录列表
     */
    List<GisOperationRecordVo> queryList(GisOperationRecordBo bo);

    /**
     * 新增GIS要素运维记录。
     *
     * @param bo 运维记录
     * @return 是否新增成功
     */
    Boolean insertByBo(GisOperationRecordBo bo);

    /**
     * 删除运维记录。
     *
     * @param ids     运维记录ID集合
     * @param isValid 是否校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
