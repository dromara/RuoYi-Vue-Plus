package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBo;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;

import java.util.List;

/**
 * GIS最新监测数据Service接口。
 *
 * @author Liu Hao
 */
public interface IGisMonitorDataLatestService {

    /**
     * 分页查询最新监测数据。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 最新监测数据分页列表
     */
    PageResult<GisMonitorDataLatestVo> queryPageList(GisMonitorDataLatestBo bo, PageQuery pageQuery);

    /**
     * 查询最新监测数据列表。
     *
     * @param bo 查询条件
     * @return 最新监测数据列表
     */
    List<GisMonitorDataLatestVo> queryList(GisMonitorDataLatestBo bo);
}
