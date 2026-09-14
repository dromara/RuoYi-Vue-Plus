package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;

import java.time.LocalDateTime;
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
     * <p>采集时间必须指定，未指定时按今年整年兜底。</p>
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 历史监测数据分页列表
     */
    PageResult<GisMonitorDataHistoryVo> queryPageList(GisMonitorDataHistoryBo bo, PageQuery pageQuery);

    /**
     * 查询历史监测数据列表（导出用）。
     *
     * <p>采集时间必须指定，未指定时按今年整年兜底。</p>
     *
     * @param bo 查询条件
     * @return 历史监测数据列表
     */
    List<GisMonitorDataHistoryVo> queryList(GisMonitorDataHistoryBo bo);

    /**
     * 分页查询某台设备历史指标数据。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @param beginTime  采集开始时间
     * @param endTime    采集结束时间
     * @param pageQuery  分页参数
     * @return 历史指标数据分页列表
     */
    default PageResult<GisMonitorDataHistoryVo> queryDeviceHistory(
        Long deviceId,
        String metricCode,
        LocalDateTime beginTime,
        LocalDateTime endTime,
        PageQuery pageQuery) {
        return queryDeviceHistory(deviceId, metricCode, null, beginTime, endTime, pageQuery);
    }

    /**
     * 分页查询某台设备指定时间粒度的历史指标数据。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @param type       时间粒度，可选值：MINUTE（分钟值，默认，返回原始历史数据）、HOUR（小时值，按小时聚合平均值）、
     *                   DAY（日均值，按天聚合平均值）；为空或未知值时按 MINUTE 处理
     * @param beginTime  采集开始时间
     * @param endTime    采集结束时间
     * @param pageQuery  分页参数
     * @return 历史指标数据分页列表
     */
    PageResult<GisMonitorDataHistoryVo> queryDeviceHistory(
        Long deviceId,
        String metricCode,
        String type,
        LocalDateTime beginTime,
        LocalDateTime endTime,
        PageQuery pageQuery);
}
