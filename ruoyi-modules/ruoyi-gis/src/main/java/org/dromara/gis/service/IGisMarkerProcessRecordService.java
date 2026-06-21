package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisMarkerProcessRecordBo;
import org.dromara.gis.domain.vo.GisMarkerProcessRecordVo;

import java.util.List;

/**
 * GIS标注处理记录Service接口。
 *
 * @author Liu Hao
 */
public interface IGisMarkerProcessRecordService {

    /**
     * 查询标注点处理记录列表。
     *
     * @param markerId 标注点ID
     * @return 标注点处理记录列表
     */
    List<GisMarkerProcessRecordVo> queryListByMarkerId(Long markerId);

    /**
     * 新增标注处理记录。
     *
     * @param bo 标注处理记录
     * @return 是否新增成功
     */
    Boolean insertByBo(GisMarkerProcessRecordBo bo);

    /**
     * 新增标注状态变更处理记录。
     *
     * @param markerId    标注点ID
     * @param afterStatus 处理后状态
     * @return 是否新增成功
     */
    Boolean insertStatusChangeRecord(Long markerId, String afterStatus);
}
