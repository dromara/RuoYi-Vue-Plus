package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;

import java.util.List;

/**
 * GIS历史监测数据Service接口。
 *
 * @author Liu Hao
 */
public interface IGisMonitorDataHistoryService {

    /**
     * 分页查询历史监测数据。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 历史监测数据分页列表
     */
    PageResult<GisMonitorDataHistoryVo> queryPageList(GisMonitorDataHistoryBo bo, PageQuery pageQuery);

    /**
     * 查询历史监测数据列表。
     *
     * @param bo 查询条件
     * @return 历史监测数据列表
     */
    List<GisMonitorDataHistoryVo> queryList(GisMonitorDataHistoryBo bo);
}
