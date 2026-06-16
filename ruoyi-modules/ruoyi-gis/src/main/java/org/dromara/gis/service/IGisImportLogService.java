package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisImportLogBo;
import org.dromara.gis.domain.vo.GisImportLogVo;

/**
 * GIS导入日志Service接口。
 *
 * @author Liu Hao
 */
public interface IGisImportLogService {

    /**
     * 分页查询导入日志列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 导入日志分页列表
     */
    PageResult<GisImportLogVo> queryPageList(GisImportLogBo bo, PageQuery pageQuery);
}
