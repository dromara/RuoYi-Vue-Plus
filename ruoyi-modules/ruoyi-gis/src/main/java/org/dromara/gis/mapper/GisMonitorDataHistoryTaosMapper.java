package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.tdengine.core.BaseTaosMapper;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaos;
import org.dromara.gis.domain.vo.GisDashboardChartItemVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;

import java.time.LocalDateTime;
import java.util.List;

/**
 * GIS历史监测数据TDengine Mapper。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMonitorDataHistoryTaosMapper extends BaseTaosMapper<GisMonitorDataHistoryTaos> {

    /**
     * 按后台条件查询历史监测数据。
     *
     * @param query 查询条件
     * @param deviceCodes 设备编号列表，为空表示不限制设备
     * @param offset 偏移量
     * @param limit 返回数量
     * @return 历史监测数据
     */
    List<GisMonitorDataHistoryVo> selectHistory(
        @Param("query") GisMonitorDataHistoryBo query,
        @Param("deviceCodes") List<String> deviceCodes,
        @Param("offset") int offset,
        @Param("limit") Integer limit);

    /**
     * 按后台条件统计历史监测数据。
     *
     * @param query 查询条件
     * @param deviceCodes 设备编号列表，为空表示不限制设备
     * @return 历史监测数据数量
     */
    long countHistory(
        @Param("query") GisMonitorDataHistoryBo query,
        @Param("deviceCodes") List<String> deviceCodes);

    /**
     * 查询设备原始历史监测数据。
     *
     * @param deviceCode 设备编号
     * @param metricCode 指标编码
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @param offset 偏移量
     * @param limit 返回数量
     * @return 历史监测数据
     */
    List<GisMonitorDataHistoryVo> selectDeviceHistory(
        @Param("deviceCode") String deviceCode,
        @Param("metricCode") String metricCode,
        @Param("beginTime") LocalDateTime beginTime,
        @Param("endTime") LocalDateTime endTime,
        @Param("offset") int offset,
        @Param("limit") int limit);

    /**
     * 统计设备原始历史监测数据。
     *
     * @param deviceCode 设备编号
     * @param metricCode 指标编码
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 历史监测数据数量
     */
    long countDeviceHistory(
        @Param("deviceCode") String deviceCode,
        @Param("metricCode") String metricCode,
        @Param("beginTime") LocalDateTime beginTime,
        @Param("endTime") LocalDateTime endTime);

    /**
     * 查询指定时间桶内历史监测数据。
     *
     * @param deviceCode 设备编号
     * @param metricCode 指标编码
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 历史监测数据
     */
    List<GisMonitorDataHistoryVo> selectBucket(
        @Param("deviceCode") String deviceCode,
        @Param("metricCode") String metricCode,
        @Param("beginTime") LocalDateTime beginTime,
        @Param("endTime") LocalDateTime endTime);

    /**
     * 查询设备小时或日期平均值。
     *
     * @param deviceCode 设备编号
     * @param metricCode 指标编码
     * @param type 时间粒度
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 聚合历史监测数据
     */
    List<GisMonitorDataHistoryVo> selectDeviceAverage(
        @Param("deviceCode") String deviceCode,
        @Param("metricCode") String metricCode,
        @Param("type") String type,
        @Param("beginTime") LocalDateTime beginTime,
        @Param("endTime") LocalDateTime endTime);

    /**
     * 汇总指定指标数值。
     *
     * @param metricCode 指标编码
     * @param query 看板查询条件
     * @return 指标数值合计
     */
    Double sumMetricValue(
        @Param("metricCode") String metricCode,
        @Param("query") GisDashboardQueryBo query);

    /**
     * 统计指定时间范围内超标数据。
     *
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @param query 看板查询条件
     * @return 超标数据数量
     */
    Long countExceeded(
        @Param("beginTime") LocalDateTime beginTime,
        @Param("endTime") LocalDateTime endTime,
        @Param("query") GisDashboardQueryBo query);

    /**
     * 查询企业排水量排行。
     *
     * @param query 看板查询条件
     * @return 排水量排行
     */
    List<GisDashboardChartItemVo> selectDrainageRank(@Param("query") GisDashboardQueryBo query);

    /**
     * 按业务目标查询历史监测数据。
     *
     * @param targetType 目标类型
     * @param targetId 目标ID
     * @return 历史监测数据
     */
    List<GisMonitorDataHistoryVo> selectTargetHistory(
        @Param("targetType") String targetType,
        @Param("targetId") Long targetId);
}
