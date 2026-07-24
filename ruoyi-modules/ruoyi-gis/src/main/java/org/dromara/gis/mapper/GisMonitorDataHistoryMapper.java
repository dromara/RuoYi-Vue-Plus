package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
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
import java.util.List;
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
     * 分页查询设备小时或日均监测数据。
     *
     * @param page       分页参数
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @param type       聚合粒度，可选值：HOUR（小时值，按小时聚合平均值）、DAY（日均值，按天聚合平均值）
     * @param beginTime  采集开始时间
     * @param endTime    采集结束时间
     * @return 聚合监测数据分页列表
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "h.dept_id")
    })
    @Select("""
        <script>
        select
            min(h.history_id) as history_id,
            h.device_id as device_id,
            max(h.dept_id) as dept_id,
            max(h.enterprise_id) as enterprise_id,
            max(h.target_type) as target_type,
            max(h.target_id) as target_id,
            h.metric_code as metric_code,
            max(h.metric_name) as metric_name,
            cast(round(avg(h.metric_value + 0), 6) as char) as metric_value,
            max(h.metric_unit) as metric_unit,
            <choose>
                <when test="type == 'HOUR'">
                    str_to_date(date_format(h.collect_time, '%Y-%m-%d %H:00:00'), '%Y-%m-%d %H:%i:%s')
                </when>
                <otherwise>
                    str_to_date(date_format(h.collect_time, '%Y-%m-%d 00:00:00'), '%Y-%m-%d %H:%i:%s')
                </otherwise>
            </choose> as collect_time,
            max(h.data_status) as data_status,
            max(h.source_type) as source_type,
            null as raw_data_id,
            max(h.remark) as remark
        from gis_monitor_data_history h
        where h.del_flag = '0'
            and h.device_id = #{deviceId}
            <if test="metricCode != null and metricCode != ''">
                and h.metric_code = #{metricCode}
            </if>
            <if test="beginTime != null">
                and h.collect_time &gt;= #{beginTime}
            </if>
            <if test="endTime != null">
                and h.collect_time &lt;= #{endTime}
            </if>
            and h.metric_value regexp '^-?[0-9]+([.][0-9]+)?$'
        group by h.device_id, h.metric_code,
            <choose>
                <when test="type == 'HOUR'">
                    str_to_date(date_format(h.collect_time, '%Y-%m-%d %H:00:00'), '%Y-%m-%d %H:%i:%s')
                </when>
                <otherwise>
                    str_to_date(date_format(h.collect_time, '%Y-%m-%d 00:00:00'), '%Y-%m-%d %H:%i:%s')
                </otherwise>
            </choose>
        order by collect_time desc, h.metric_code asc
        </script>
        """)
    IPage<GisMonitorDataHistoryVo> selectDeviceAveragePage(
        IPage<GisMonitorDataHistory> page,
        @Param("deviceId") Long deviceId,
        @Param("metricCode") String metricCode,
        @Param("type") String type,
        @Param("beginTime") LocalDateTime beginTime,
        @Param("endTime") LocalDateTime endTime);

    /**
     * 查询设备最近小时或日均监测数据。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @param type       聚合粒度，可选值：HOUR（小时值，返回最近小时聚合平均值）、DAY（日均值，返回最近日期聚合平均值）
     * @return 聚合监测数据列表
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "h.dept_id")
    })
    @Select("""
        <script>
        select
            min(h.history_id) as history_id,
            h.device_id as device_id,
            max(h.dept_id) as dept_id,
            max(h.enterprise_id) as enterprise_id,
            max(h.target_type) as target_type,
            max(h.target_id) as target_id,
            h.metric_code as metric_code,
            max(h.metric_name) as metric_name,
            cast(round(avg(h.metric_value + 0), 6) as char) as metric_value,
            max(h.metric_unit) as metric_unit,
            <choose>
                <when test="type == 'HOUR'">
                    str_to_date(date_format(h.collect_time, '%Y-%m-%d %H:00:00'), '%Y-%m-%d %H:%i:%s')
                </when>
                <otherwise>
                    str_to_date(date_format(h.collect_time, '%Y-%m-%d 00:00:00'), '%Y-%m-%d %H:%i:%s')
                </otherwise>
            </choose> as collect_time,
            max(h.data_status) as data_status,
            max(h.source_type) as source_type,
            null as raw_data_id,
            max(h.remark) as remark
        from gis_monitor_data_history h
        inner join (
            select
                latest.metric_code as metric_code,
                max(
                    <choose>
                        <when test="type == 'HOUR'">
                            str_to_date(date_format(latest.collect_time, '%Y-%m-%d %H:00:00'), '%Y-%m-%d %H:%i:%s')
                        </when>
                        <otherwise>
                            str_to_date(date_format(latest.collect_time, '%Y-%m-%d 00:00:00'), '%Y-%m-%d %H:%i:%s')
                        </otherwise>
                    </choose>
                ) as collect_time
            from gis_monitor_data_history latest
            where latest.del_flag = '0'
                and latest.device_id = #{deviceId}
                <if test="metricCode != null and metricCode != ''">
                    and latest.metric_code = #{metricCode}
                </if>
                and latest.metric_value regexp '^-?[0-9]+([.][0-9]+)?$'
            group by latest.metric_code
        ) latest_period on latest_period.metric_code = h.metric_code
            and latest_period.collect_time =
                <choose>
                    <when test="type == 'HOUR'">
                        str_to_date(date_format(h.collect_time, '%Y-%m-%d %H:00:00'), '%Y-%m-%d %H:%i:%s')
                    </when>
                    <otherwise>
                        str_to_date(date_format(h.collect_time, '%Y-%m-%d 00:00:00'), '%Y-%m-%d %H:%i:%s')
                    </otherwise>
                </choose>
        where h.del_flag = '0'
            and h.device_id = #{deviceId}
            <if test="metricCode != null and metricCode != ''">
                and h.metric_code = #{metricCode}
            </if>
            and h.metric_value regexp '^-?[0-9]+([.][0-9]+)?$'
        group by h.device_id, h.metric_code,
            <choose>
                <when test="type == 'HOUR'">
                    str_to_date(date_format(h.collect_time, '%Y-%m-%d %H:00:00'), '%Y-%m-%d %H:%i:%s')
                </when>
                <otherwise>
                    str_to_date(date_format(h.collect_time, '%Y-%m-%d 00:00:00'), '%Y-%m-%d %H:%i:%s')
                </otherwise>
            </choose>
        order by h.metric_code asc
        </script>
        """)
    List<GisMonitorDataHistoryVo> selectDeviceLatestAverage(
        @Param("deviceId") Long deviceId,
        @Param("metricCode") String metricCode,
        @Param("type") String type);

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
