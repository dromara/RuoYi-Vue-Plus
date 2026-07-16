package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisPipelineOperationRecordBo;
import org.dromara.gis.domain.vo.GisPipelineOperationRecordVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS管网运维记录Service接口。
 *
 * @author Liu Hao
 */
public interface IGisPipelineOperationRecordService {

    /**
     * 查询管网运维记录详情。
     *
     * @param recordId 运维记录ID
     * @return 管网运维记录
     */
    GisPipelineOperationRecordVo queryById(Long recordId);

    /**
     * 查询管网运维记录列表。
     *
     * @param pipelineId 管网ID
     * @param bo         查询条件
     * @return 管网运维记录列表
     */
    List<GisPipelineOperationRecordVo> queryListByPipelineId(Long pipelineId, GisPipelineOperationRecordBo bo);

    /**
     * 新增管网运维记录。
     *
     * @param bo 管网运维记录
     * @return 是否新增成功
     */
    Boolean insertByBo(GisPipelineOperationRecordBo bo);

    /**
     * 删除管网运维记录。
     *
     * @param ids     运维记录ID集合
     * @param isValid 是否校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
