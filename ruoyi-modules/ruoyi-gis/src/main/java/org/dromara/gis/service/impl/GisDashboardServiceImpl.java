package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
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
import org.dromara.gis.service.IGisDashboardService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * GIS监测看板Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDashboardServiceImpl implements IGisDashboardService {

    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisWarningRecordMapper warningRecordMapper;
    private final GisMonitorDataHistoryMapper historyMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisDeviceStatusLogMapper statusLogMapper;
    private final GisControlCommandMapper controlCommandMapper;

    /**
     * 查询核心指标。
     *
     * @param bo 查询条件
     * @return 核心指标
     */
    @Override
    public GisDashboardSummaryVo summary(GisDashboardQueryBo bo) {
        GisDashboardSummaryVo summary = new GisDashboardSummaryVo();
        long deviceTotal = value(monitorDeviceMapper.countTotal(bo));
        long deviceOnline = value(monitorDeviceMapper.countByHealthStatus("ONLINE", bo));
        summary.setDeviceTotal(deviceTotal);
        summary.setDeviceOnline(deviceOnline);
        summary.setDeviceOnlineRate(rate(deviceOnline, deviceTotal));
        summary.setDeviceAbnormal(value(monitorDeviceMapper.countAbnormal(bo)));
        summary.setWarningTotal(value(warningRecordMapper.countTotal(bo)));
        summary.setWarningToday(value(warningRecordMapper.countToday(bo)));
        summary.setWarningUnhandled(value(warningRecordMapper.countUnhandled(bo)));
        summary.setTodayDrainageTotal(decimal(historyMapper.sumMetricValue("FLOW", bo)));
        summary.setTodayExceededCount(value(historyMapper.countExceededToday(bo)));
        summary.setEmergencyPoolAvailableCapacity(decimal(emergencyPoolMapper.sumAvailableCapacity(bo)));
        return summary;
    }

    /**
     * 查询预警等级分布。
     *
     * @param bo 查询条件
     * @return 图表项
     */
    @Override
    public List<GisDashboardChartItemVo> warningLevel(GisDashboardQueryBo bo) {
        return warningRecordMapper.selectWarningLevel(bo);
    }

    /**
     * 查询预警趋势。
     *
     * @param bo 查询条件
     * @return 趋势点
     */
    @Override
    public List<GisDashboardTrendPointVo> warningTrend(GisDashboardQueryBo bo) {
        return warningRecordMapper.selectWarningTrend(bo);
    }

    /**
     * 查询设备状态分布。
     *
     * @param bo 查询条件
     * @return 图表项
     */
    @Override
    public List<GisDashboardChartItemVo> deviceStatus(GisDashboardQueryBo bo) {
        return List.of(
            chart("ONLINE", "在线", value(monitorDeviceMapper.countByHealthStatus("ONLINE", bo)), "台"),
            chart("OFFLINE", "离线", value(monitorDeviceMapper.countByHealthStatus("OFFLINE", bo)), "台"),
            chart("FAULT", "故障", value(monitorDeviceMapper.countByHealthStatus("FAULT", bo)), "台")
        );
    }

    /**
     * 查询排水排行。
     *
     * @param bo 查询条件
     * @return 图表项
     */
    @Override
    public List<GisDashboardChartItemVo> drainageRank(GisDashboardQueryBo bo) {
        return historyMapper.selectDrainageRank(bo);
    }

    /**
     * 查询实时动态。
     *
     * @param bo 查询条件
     * @return 实时动态
     */
    @Override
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
    @Override
    public List<GisDashboardChartItemVo> mapStatus(GisDashboardQueryBo bo) {
        GisDashboardSummaryVo summary = summary(bo);
        return List.of(
            chart("DEVICE_TOTAL", "监测设备", summary.getDeviceTotal(), "台"),
            chart("WARNING_UNHANDLED", "未处置预警", summary.getWarningUnhandled(), "条"),
            chart("TODAY_EXCEEDED", "今日超标", summary.getTodayExceededCount(), "次")
        );
    }

    /**
     * 计算百分比。
     *
     * @param numerator 分子
     * @param denominator 分母
     * @return 百分比
     */
    private double rate(long numerator, long denominator) {
        if (denominator == 0L) {
            return 0D;
        }
        return BigDecimal.valueOf(numerator * 100D / denominator)
            .setScale(2, RoundingMode.HALF_UP)
            .doubleValue();
    }

    private long value(Long value) {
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
