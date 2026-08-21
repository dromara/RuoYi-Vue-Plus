package org.dromara.gis.service.cache;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.constant.GisCacheNames;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.vo.GisDashboardChartItemVo;
import org.dromara.gis.domain.vo.GisDashboardRealtimeEventVo;
import org.dromara.gis.domain.vo.GisDashboardSummaryVo;
import org.dromara.gis.domain.vo.GisDashboardTrendPointVo;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisDeviceStatusLogMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisMonitorDataHistoryMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.service.impl.GisTdengineMonitorDataHistoryStore;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * GIS监测看板短时缓存服务。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDashboardCacheService {

    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisWarningRecordMapper warningRecordMapper;
    private final GisMonitorDataHistoryMapper historyMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisDeviceStatusLogMapper statusLogMapper;
    private final GisControlCommandMapper controlCommandMapper;

    /** TDengine历史数据存储。 */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private GisTdengineMonitorDataHistoryStore tdengineStore;

    /**
     * 查询核心指标。
     *
     * @param bo 查询条件
     * @return 核心指标
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_DASHBOARD_SHORT,
        key = "T(org.dromara.gis.service.cache.GisDashboardCacheService).cacheKey('summary', #bo)")
    public GisDashboardSummaryVo summary(GisDashboardQueryBo bo) {
        return buildSummary(bo);
    }

    /**
     * 查询预警等级分布。
     *
     * @param bo 查询条件
     * @return 图表项
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_DASHBOARD_SHORT,
        key = "T(org.dromara.gis.service.cache.GisDashboardCacheService).cacheKey('warningLevel', #bo)")
    public GisCacheListValue<GisDashboardChartItemVo> warningLevel(GisDashboardQueryBo bo) {
        return GisCacheListValue.of(warningRecordMapper.selectWarningLevel(bo));
    }

    /**
     * 查询预警趋势。
     *
     * @param bo 查询条件
     * @return 趋势点
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_DASHBOARD_SHORT,
        key = "T(org.dromara.gis.service.cache.GisDashboardCacheService).cacheKey('warningTrend', #bo)")
    public GisCacheListValue<GisDashboardTrendPointVo> warningTrend(GisDashboardQueryBo bo) {
        return GisCacheListValue.of(warningRecordMapper.selectWarningTrend(bo));
    }

    /**
     * 查询设备状态分布。
     *
     * @param bo 查询条件
     * @return 图表项
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_DASHBOARD_SHORT,
        key = "T(org.dromara.gis.service.cache.GisDashboardCacheService).cacheKey('deviceStatus', #bo)")
    public GisCacheListValue<GisDashboardChartItemVo> deviceStatus(GisDashboardQueryBo bo) {
        return GisCacheListValue.of(List.of(
            chart("ONLINE", "在线", countValue(monitorDeviceMapper.countByHealthStatus("ONLINE", bo)), "台"),
            chart("OFFLINE", "离线", countValue(monitorDeviceMapper.countByHealthStatus("OFFLINE", bo)), "台"),
            chart("FAULT", "故障", countValue(monitorDeviceMapper.countByHealthStatus("FAULT", bo)), "台")
        ));
    }

    /**
     * 查询排水排行。
     *
     * @param bo 查询条件
     * @return 图表项
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_DASHBOARD_SHORT,
        key = "T(org.dromara.gis.service.cache.GisDashboardCacheService).cacheKey('drainageRank', #bo)")
    public GisCacheListValue<GisDashboardChartItemVo> drainageRank(GisDashboardQueryBo bo) {
        return GisCacheListValue.of(tdengineStore != null && tdengineStore.readEnabled()
            ? tdengineStore.selectDrainageRank(bo) : historyMapper.selectDrainageRank(bo));
    }

    /**
     * 查询实时动态。
     *
     * @param bo 查询条件
     * @return 实时动态
     */
    public List<GisDashboardRealtimeEventVo> realtimeEvents(GisDashboardQueryBo bo) {
        return Stream.of(
                warningRecordMapper.selectRecentEvents(bo),
                statusLogMapper.selectRecentEvents(bo),
                controlCommandMapper.selectRecentEvents(bo)
            )
            .flatMap(List::stream)
            .sorted(Comparator.comparing(GisDashboardRealtimeEventVo::getEventTime,
                Comparator.nullsLast(Comparator.reverseOrder())))
            .limit(20)
            .toList();
    }

    /**
     * 查询地图态势。
     *
     * @param bo 查询条件
     * @return 图表项
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_DASHBOARD_SHORT,
        key = "T(org.dromara.gis.service.cache.GisDashboardCacheService).cacheKey('mapStatus', #bo)")
    public GisCacheListValue<GisDashboardChartItemVo> mapStatus(GisDashboardQueryBo bo) {
        GisDashboardSummaryVo summary = buildSummary(bo);
        return GisCacheListValue.of(List.of(
            chart("DEVICE_TOTAL", "监测设备", summary.getDeviceTotal(), "台"),
            chart("WARNING_UNHANDLED", "未处置预警", summary.getWarningUnhandled(), "条"),
            chart("TODAY_EXCEEDED", "今日超标", summary.getTodayExceededCount(), "次")
        ));
    }

    /**
     * 构建看板缓存键。
     *
     * @param method 看板方法名
     * @param bo     查询条件
     * @return 缓存键
     */
    public static String cacheKey(String method, GisDashboardQueryBo bo) {
        GisDashboardQueryBo query = bo == null ? new GisDashboardQueryBo() : bo;
        return method
            + ":dept=" + keyValue(query.getDeptId())
            + ":enterprise=" + keyValue(query.getEnterpriseId())
            + ":warningLevel=" + keyValue(query.getWarningLevel())
            + ":deviceType=" + keyValue(query.getDeviceType())
            + ":begin=" + keyValue(query.getBeginTime())
            + ":end=" + keyValue(query.getEndTime());
    }

    /**
     * 查询核心指标。
     *
     * @param bo 查询条件
     * @return 核心指标
     */
    private GisDashboardSummaryVo buildSummary(GisDashboardQueryBo bo) {
        GisDashboardSummaryVo summary = new GisDashboardSummaryVo();
        long deviceTotal = countValue(monitorDeviceMapper.countTotal(bo));
        long deviceOnline = countValue(monitorDeviceMapper.countByHealthStatus("ONLINE", bo));
        summary.setDeviceTotal(deviceTotal);
        summary.setDeviceOnline(deviceOnline);
        summary.setDeviceOnlineRate(rate(deviceOnline, deviceTotal));
        summary.setDeviceAbnormal(countValue(monitorDeviceMapper.countAbnormal(bo)));
        summary.setWarningTotal(countValue(warningRecordMapper.countTotal(bo)));
        summary.setWarningToday(countValue(warningRecordMapper.countToday(bo)));
        summary.setWarningUnhandled(countValue(warningRecordMapper.countUnhandled(bo)));
        summary.setTodayDrainageTotal(decimal(tdengineStore != null && tdengineStore.readEnabled()
            ? tdengineStore.sumMetricValue("FLOW", bo) : historyMapper.sumMetricValue("FLOW", bo)));
        summary.setTodayExceededCount(countValue(tdengineStore != null && tdengineStore.readEnabled()
            ? tdengineStore.countExceededToday(bo) : historyMapper.countExceededToday(bo)));
        summary.setEmergencyPoolAvailableCapacity(decimal(emergencyPoolMapper.sumAvailableCapacity(bo)));
        return summary;
    }

    /**
     * 计算百分比。
     *
     * @param numerator   分子
     * @param denominator 分母
     * @return 百分比
     */
    private double rate(long numerator, long denominator) {
        if (denominator == 0L) {
            return 0D;
        }
        return Math.round(numerator * 10000D / denominator) / 100D;
    }

    private static String keyValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private long countValue(Long value) {
        return value == null ? 0L : value;
    }

    private double decimal(Double value) {
        return value == null ? 0D : value;
    }

    private GisDashboardChartItemVo chart(String code, String name, Number value, String unit) {
        GisDashboardChartItemVo item = new GisDashboardChartItemVo();
        item.setCode(code);
        item.setName(name);
        item.setValue(value == null ? 0D : value.doubleValue());
        item.setUnit(unit);
        return item;
    }

}
