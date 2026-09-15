package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.vo.GisDashboardChartItemVo;

import java.time.LocalDateTime;
import java.util.List;

/**
 * GIS历史监测数据存储抽象。
 *
 * @author Liu Hao
 */
public interface GisMonitorDataHistoryStore {

    /**
     * 按后台查询条件查询历史数据。
     *
     * @param bo 查询条件
     * @param deviceCodes 设备编号列表，为空表示不限制设备
     * @param offset 偏移量
     * @param limit 返回数量，为空表示不分页
     * @return 历史数据
     */
    List<GisMonitorDataHistoryVo> queryHistory(
        GisMonitorDataHistoryBo bo, List<String> deviceCodes, int offset, Integer limit);

    /**
     * 按后台查询条件统计历史数据。
     *
     * @param bo 查询条件
     * @param deviceCodes 设备编号列表，为空表示不限制设备
     * @return 历史数据数量
     */
    long countHistory(GisMonitorDataHistoryBo bo, List<String> deviceCodes);

    /**
     * 查询设备历史数据。
     *
     * @param deviceCode 设备编号
     * @param metricCode 指标编码
     * @param type 时间粒度
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @param pageQuery 分页参数
     * @return 历史数据
     */
    List<GisMonitorDataHistoryVo> queryDeviceHistory(String deviceCode, String metricCode, String type,
                                                      LocalDateTime beginTime, LocalDateTime endTime,
                                                      int offset, int limit);

    /**
     * 查询设备时间聚合历史。
     *
     * @param deviceCode 设备编号
     * @param metricCode 指标编码
     * @param type 时间粒度
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 聚合历史
     */
    List<GisMonitorDataHistoryVo> queryDeviceAverage(String deviceCode, String metricCode, String type,
                                                       LocalDateTime beginTime, LocalDateTime endTime);

    /**
     * 统计设备历史数量。
     *
     * @param deviceCode 设备编号
     * @param metricCode 指标编码
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 数量
     */
    long countDeviceHistory(String deviceCode, String metricCode, LocalDateTime beginTime, LocalDateTime endTime);

    /** 查询看板流量汇总。 */
    Double sumMetricValue(String metricCode, GisDashboardQueryBo query);

    /** 查询今日超标次数。 */
    Long countExceededToday(GisDashboardQueryBo query);

    /** 查询企业流量排行。 */
    List<GisDashboardChartItemVo> selectDrainageRank(GisDashboardQueryBo query);

    /** 查询业务对象历史数据。 */
    List<GisMonitorDataHistoryVo> queryTarget(String targetType, Long targetId);

    /**
     * 查询指定时间桶历史数据。
     *
     * @param deviceCode 设备编号
     * @param metricCode 指标编码
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 历史数据
     */
    List<GisMonitorDataHistoryVo> queryBucket(String deviceCode, String metricCode,
                                               LocalDateTime beginTime, LocalDateTime endTime);
}
