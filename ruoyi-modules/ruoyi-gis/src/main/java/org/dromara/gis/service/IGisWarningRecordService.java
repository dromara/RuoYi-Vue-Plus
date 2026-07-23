package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisWarningBatchProcessBo;
import org.dromara.gis.domain.bo.GisWarningRecordBo;
import org.dromara.gis.domain.vo.GisWarningRecordVo;

import java.util.List;

/**
 * GIS预警记录Service接口。
 *
 * @author Liu Hao
 */
public interface IGisWarningRecordService {

    /** 查询预警记录。 */
    GisWarningRecordVo queryById(Long warningId);
    /** 分页查询预警记录。 */
    PageResult<GisWarningRecordVo> queryPageList(GisWarningRecordBo bo, PageQuery pageQuery);
    /** 查询预警记录列表。 */
    List<GisWarningRecordVo> queryList(GisWarningRecordBo bo);
    /** 接收预警。 */
    Boolean accept(Long warningId);
    /** 处置预警。 */
    Boolean process(Long warningId, String processContent, String attachmentIds);
    /** 关闭预警。 */
    Boolean close(Long warningId, String processContent);
    /** 标记误报。 */
    Boolean markFalsePositive(Long warningId, String processContent);
    /** 批量处置预警。 */
    Boolean batchProcess(GisWarningBatchProcessBo bo);
}
