package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.vo.GisDashboardChartItemVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * GIS历史监测数据Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMonitorDataHistoryMapper extends GisDeptDataPermissionMapper<GisMonitorDataHistory, GisMonitorDataHistoryVo> {

    /**
     * 按主键更新历史监测数据并应用部门数据权限。
     *
     * @param entity 历史监测数据
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisMonitorDataHistory entity);

    /**
     * 判断监测数据是否重复。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @param collectTime 采集时间
     * @param sourceType 数据来源
     * @return true 表示重复
     */
    default boolean existsDuplicate(Long deviceId, String metricCode, LocalDateTime collectTime, String sourceType) {
        return exists(Wrappers.lambdaQuery(GisMonitorDataHistory.class)
            .eq(GisMonitorDataHistory::getDeviceId, deviceId)
            .eq(GisMonitorDataHistory::getMetricCode, metricCode)
            .eq(GisMonitorDataHistory::getCollectTime, collectTime)
            .eq(GisMonitorDataHistory::getSourceType, sourceType));
    }

    /**
     * 汇总指定指标数值。
     *
     * @param metricCode 指标编码
     * @param bo 查询条件
     * @return 指标汇总值
     */
    default Double sumMetricValue(String metricCode, GisDashboardQueryBo bo) {
        return selectList(buildDashboardWrapper(bo)
                .eq(StringUtils.isNotBlank(metricCode), GisMonitorDataHistory::getMetricCode, metricCode))
            .stream()
            .mapToDouble(record -> parseDouble(record.getMetricValue()))
            .sum();
    }

    /**
     * 统计今日超标次数。
     *
     * @param bo 查询条件
     * @return 超标次数
     */
    default Long countExceededToday(GisDashboardQueryBo bo) {
        LocalDate today = LocalDate.now();
        return selectCount(buildDashboardWrapper(bo)
            .eq(GisMonitorDataHistory::getDataStatus, "EXCEEDED")
            .ge(GisMonitorDataHistory::getCollectTime, today.atStartOfDay())
            .lt(GisMonitorDataHistory::getCollectTime, today.plusDays(1).atStartOfDay()));
    }

    /**
     * 查询排水排行。
     *
     * @param bo 查询条件
     * @return 图表项
     */
    default java.util.List<GisDashboardChartItemVo> selectDrainageRank(GisDashboardQueryBo bo) {
        Map<String, Double> group = selectList(buildDashboardWrapper(bo)
                .eq(GisMonitorDataHistory::getMetricCode, "FLOW"))
            .stream()
            .collect(Collectors.groupingBy(record -> record.getEnterpriseId() == null ? "未知企业" : String.valueOf(record.getEnterpriseId()),
                Collectors.summingDouble(record -> parseDouble(record.getMetricValue()))));
        return group.entrySet().stream()
            .map(entry -> chart(entry.getKey(), entry.getKey(), entry.getValue(), "m3"))
            .sorted(Comparator.comparing(GisDashboardChartItemVo::getValue).reversed())
            .limit(10)
            .toList();
    }

    /**
     * 构建看板历史数据查询条件。
     *
     * @param bo 查询条件
     * @return 查询条件
     */
    default LambdaQueryWrapper<GisMonitorDataHistory> buildDashboardWrapper(GisDashboardQueryBo bo) {
        GisDashboardQueryBo query = bo == null ? new GisDashboardQueryBo() : bo;
        return Wrappers.lambdaQuery(GisMonitorDataHistory.class)
            .eq(query.getDeptId() != null, GisMonitorDataHistory::getDeptId, query.getDeptId())
            .eq(query.getEnterpriseId() != null, GisMonitorDataHistory::getEnterpriseId, query.getEnterpriseId())
            .ge(query.getBeginTime() != null, GisMonitorDataHistory::getCollectTime, query.getBeginTime())
            .le(query.getEndTime() != null, GisMonitorDataHistory::getCollectTime, query.getEndTime());
    }

    /**
     * 解析指标数值。
     *
     * @param value 指标原始值
     * @return 数值
     */
    default double parseDouble(String value) {
        if (StringUtils.isBlank(value)) {
            return 0D;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return 0D;
        }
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
}
