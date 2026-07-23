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

    /**
     * 查询某台设备最新指标数据。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @return 最新指标数据列表
     */
    default List<GisMonitorDataLatestVo> queryDeviceLatest(Long deviceId, String metricCode) {
        return queryDeviceLatest(deviceId, metricCode, null);
    }

    /**
     * 查询某台设备指定时间粒度的指标数据。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @param type       时间粒度
     * @return 指标数据列表
     */
    List<GisMonitorDataLatestVo> queryDeviceLatest(Long deviceId, String metricCode, String type);
}
