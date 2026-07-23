package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.vo.GisDashboardChartItemVo;
import org.dromara.gis.domain.vo.GisDashboardRealtimeEventVo;
import org.dromara.gis.domain.vo.GisDashboardTrendPointVo;
import org.dromara.gis.domain.vo.GisWarningRecordVo;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * GIS预警记录Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisWarningRecordMapper extends BaseMapperPlus<GisWarningRecord, GisWarningRecordVo> {

    /**
     * 查询同规则、设备和指标下未终结的预警记录。
     *
     * @param ruleId 规则ID
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @param targetType 业务对象类型
     * @param targetId 业务对象ID
     * @return 预警记录
     */
    default GisWarningRecord selectOpenByRuleAndDeviceMetric(Long ruleId, Long deviceId, String metricCode, String targetType, Long targetId) {
        return selectOne(Wrappers.lambdaQuery(GisWarningRecord.class)
            .eq(GisWarningRecord::getRuleId, ruleId)
            .eq(GisWarningRecord::getDeviceId, deviceId)
            .eq(GisWarningRecord::getMetricCode, metricCode)
            .eq(targetType != null, GisWarningRecord::getTargetType, targetType)
            .eq(targetId != null, GisWarningRecord::getTargetId, targetId)
            .in(GisWarningRecord::getWarningStatus, List.of("PENDING", "PROCESSING", "PROCESSED"))
            .last("limit 1"));
    }

    /**
     * 查询同规则、设备和状态类型下未终结的设备状态预警。
     *
     * @param ruleId 规则ID
     * @param deviceId 设备ID
     * @param warningType 预警类型
     * @param targetType 业务对象类型
     * @param targetId 业务对象ID
     * @return 预警记录
     */
    default GisWarningRecord selectOpenDeviceStatusWarning(Long ruleId, Long deviceId, String warningType, String targetType, Long targetId) {
        return selectOne(Wrappers.lambdaQuery(GisWarningRecord.class)
            .eq(GisWarningRecord::getRuleId, ruleId)
            .eq(GisWarningRecord::getDeviceId, deviceId)
            .eq(GisWarningRecord::getWarningType, warningType)
            .eq(targetType != null, GisWarningRecord::getTargetType, targetType)
            .eq(targetId != null, GisWarningRecord::getTargetId, targetId)
            .in(GisWarningRecord::getWarningStatus, List.of("PENDING", "PROCESSING", "PROCESSED"))
            .last("limit 1"));
    }

    /**
     * 查询设备未闭环离线预警。
     *
     * @param deviceId 设备ID
     * @return 预警记录列表
     */
    default List<GisWarningRecord> selectOpenOfflineWarningsByDeviceId(Long deviceId) {
        return selectList(Wrappers.lambdaQuery(GisWarningRecord.class)
            .eq(GisWarningRecord::getDeviceId, deviceId)
            .eq(GisWarningRecord::getWarningType, "DEVICE_OFFLINE")
            .in(GisWarningRecord::getWarningStatus, List.of("PENDING", "PROCESSING", "PROCESSED")));
    }

    /**
     * 按看板条件统计预警总数。
     *
     * @param bo 查询条件
     * @return 预警总数
     */
    default Long countTotal(GisDashboardQueryBo bo) {
        return selectCount(buildDashboardWrapper(bo));
    }

    /**
     * 按看板条件统计今日预警数。
     *
     * @param bo 查询条件
     * @return 今日预警数
     */
    default Long countToday(GisDashboardQueryBo bo) {
        LocalDate today = LocalDate.now();
        return selectCount(buildDashboardWrapper(bo)
            .ge(GisWarningRecord::getTriggerTime, today.atStartOfDay())
            .lt(GisWarningRecord::getTriggerTime, today.plusDays(1).atStartOfDay()));
    }

    /**
     * 按看板条件统计未闭环预警数。
     *
     * @param bo 查询条件
     * @return 未闭环预警数
     */
    default Long countUnhandled(GisDashboardQueryBo bo) {
        return selectCount(buildDashboardWrapper(bo)
            .in(GisWarningRecord::getWarningStatus, "PENDING", "PROCESSING"));
    }

    /**
     * 查询预警等级分布。
     *
     * @param bo 查询条件
     * @return 图表项
     */
    default List<GisDashboardChartItemVo> selectWarningLevel(GisDashboardQueryBo bo) {
        Map<String, Long> group = selectList(buildDashboardWrapper(bo)).stream()
            .collect(Collectors.groupingBy(record -> StringUtils.blankToDefault(record.getWarningLevel(), "UNKNOWN"), Collectors.counting()));
        return group.entrySet().stream()
            .map(entry -> chart(entry.getKey(), entry.getKey(), entry.getValue(), "条"))
            .sorted(Comparator.comparing(GisDashboardChartItemVo::getCode))
            .toList();
    }

    /**
     * 查询预警趋势。
     *
     * @param bo 查询条件
     * @return 趋势点
     */
    default List<GisDashboardTrendPointVo> selectWarningTrend(GisDashboardQueryBo bo) {
        Map<String, Long> group = selectList(buildDashboardWrapper(bo)).stream()
            .filter(record -> record.getTriggerTime() != null)
            .collect(Collectors.groupingBy(record -> record.getTriggerTime().toLocalDate().toString(), Collectors.counting()));
        return group.entrySet().stream()
            .map(entry -> trend(entry.getKey(), "预警数量", entry.getValue(), "条"))
            .sorted(Comparator.comparing(GisDashboardTrendPointVo::getTime))
            .toList();
    }

    /**
     * 查询预警实时动态。
     *
     * @param bo 查询条件
     * @return 实时动态
     */
    default List<GisDashboardRealtimeEventVo> selectRecentEvents(GisDashboardQueryBo bo) {
        return selectList(buildDashboardWrapper(bo)
                .orderByDesc(GisWarningRecord::getTriggerTime)
                .last("limit 10"))
            .stream()
            .map(record -> event("WARNING", record.getWarningTitle(), StringUtils.blankToDefault(record.getWarningContent(), record.getThresholdDesc()),
                record.getWarningLevel(), record.getTriggerTime(), record.getWarningId()))
            .toList();
    }

    /**
     * 构建看板预警查询条件。
     *
     * @param bo 查询条件
     * @return 查询条件
     */
    default LambdaQueryWrapper<GisWarningRecord> buildDashboardWrapper(GisDashboardQueryBo bo) {
        GisDashboardQueryBo query = bo == null ? new GisDashboardQueryBo() : bo;
        return Wrappers.lambdaQuery(GisWarningRecord.class)
            .eq(query.getDeptId() != null, GisWarningRecord::getDeptId, query.getDeptId())
            .eq(query.getEnterpriseId() != null, GisWarningRecord::getEnterpriseId, query.getEnterpriseId())
            .eq(StringUtils.isNotBlank(query.getWarningLevel()), GisWarningRecord::getWarningLevel, query.getWarningLevel())
            .ge(query.getBeginTime() != null, GisWarningRecord::getTriggerTime, query.getBeginTime())
            .le(query.getEndTime() != null, GisWarningRecord::getTriggerTime, query.getEndTime());
    }

    /**
     * 构建图表项。
     *
     * @param code 编码
     * @param name 名称
     * @param value 数值
     * @param unit 单位
     * @return 图表项
     */
    default GisDashboardChartItemVo chart(String code, String name, Number value, String unit) {
        GisDashboardChartItemVo item = new GisDashboardChartItemVo();
        item.setCode(code);
        item.setName(name);
        item.setValue(value == null ? 0D : value.doubleValue());
        item.setUnit(unit);
        return item;
    }

    /**
     * 构建趋势点。
     *
     * @param time 时间
     * @param name 名称
     * @param value 数值
     * @param unit 单位
     * @return 趋势点
     */
    default GisDashboardTrendPointVo trend(String time, String name, Number value, String unit) {
        GisDashboardTrendPointVo point = new GisDashboardTrendPointVo();
        point.setTime(time);
        point.setName(name);
        point.setValue(value == null ? 0D : value.doubleValue());
        point.setUnit(unit);
        return point;
    }

    /**
     * 构建实时动态。
     *
     * @param eventType 事件类型
     * @param title 标题
     * @param content 内容
     * @param level 等级
     * @param eventTime 时间
     * @param bizId 业务ID
     * @return 实时动态
     */
    default GisDashboardRealtimeEventVo event(String eventType, String title, String content, String level,
                                              java.time.LocalDateTime eventTime, Long bizId) {
        GisDashboardRealtimeEventVo event = new GisDashboardRealtimeEventVo();
        event.setEventType(eventType);
        event.setEventTitle(title);
        event.setEventContent(content);
        event.setEventLevel(level);
        event.setEventTime(eventTime);
        event.setBizId(bizId);
        return event;
    }
}
