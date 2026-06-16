package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisExportLogBo;
import org.dromara.gis.domain.vo.GisExportLogVo;

/**
 * GIS导出日志Service接口。
 *
 * @author Liu Hao
 */
public interface IGisExportLogService {

    /**
     * 分页查询导出日志列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 导出日志分页列表
     */
    PageResult<GisExportLogVo> queryPageList(GisExportLogBo bo, PageQuery pageQuery);
}
