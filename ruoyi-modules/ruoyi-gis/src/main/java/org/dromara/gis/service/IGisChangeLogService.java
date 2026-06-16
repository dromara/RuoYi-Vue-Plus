package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisChangeLogBo;
import org.dromara.gis.domain.vo.GisChangeLogVo;

/**
 * GIS业务变更日志Service接口。
 *
 * @author Liu Hao
 */
public interface IGisChangeLogService {

    /**
     * 分页查询业务变更日志列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 业务变更日志分页列表
     */
    PageResult<GisChangeLogVo> queryPageList(GisChangeLogBo bo, PageQuery pageQuery);

    /**
     * 查询业务变更日志详情。
     *
     * @param changeLogId 变更日志ID
     * @return 业务变更日志
     */
    GisChangeLogVo queryById(Long changeLogId);
}
