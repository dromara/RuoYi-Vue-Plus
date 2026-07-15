package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisDeviceStatusLogBo;
import org.dromara.gis.domain.vo.GisDeviceStatusLogVo;

import java.util.List;

/**
 * GIS设备状态日志Service接口。
 *
 * @author Liu Hao
 */
public interface IGisDeviceStatusLogService {

    /**
     * 分页查询设备状态日志。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 设备状态日志分页列表
     */
    PageResult<GisDeviceStatusLogVo> queryPageList(GisDeviceStatusLogBo bo, PageQuery pageQuery);

    /**
     * 查询设备状态日志列表。
     *
     * @param bo 查询条件
     * @return 设备状态日志列表
     */
    List<GisDeviceStatusLogVo> queryList(GisDeviceStatusLogBo bo);
}
