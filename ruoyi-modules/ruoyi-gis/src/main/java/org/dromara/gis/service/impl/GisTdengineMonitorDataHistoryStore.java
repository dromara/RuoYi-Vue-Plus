package org.dromara.gis.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaos;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaosTable;
import org.dromara.gis.domain.vo.GisDashboardChartItemVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.service.GisMonitorDataHistoryStore;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * TDengine历史监测数据存储实现。
 *
 * @author Liu Hao
 */
@Service
@DS("tdengine")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class GisTdengineMonitorDataHistoryStore implements GisMonitorDataHistoryStore, ApplicationRunner {

    private static final Pattern IDENTIFIER_PATTERN = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final String DATABASE_NAME = "gis";
    private static final String STABLE_NAME = "gis_monitor_history";

    private final JdbcTemplate jdbcTemplate;
    private final GisMonitorDataHistoryTaosService taosService;
    private volatile boolean stableReady;

    /**
     * 创建TDengine历史数据存储。
     *
     * @param jdbcTemplate TDengine专用JDBC模板
     * @param taosService TDengine通用历史数据服务
     */
    public GisTdengineMonitorDataHistoryStore(
        JdbcTemplate jdbcTemplate,
        GisMonitorDataHistoryTaosService taosService) {
        this.jdbcTemplate = jdbcTemplate;
        this.taosService = taosService;
    }

    /**
     * 按TDengine实体携带的子表名称分组批量写入。
     *
     * @param rows TDengine历史数据实体
     */
    public void insertBatch(List<GisMonitorDataHistoryTaos> rows) {
        taosService.insertBatch(rows);
    }

    @Override
    public List<GisMonitorDataHistoryVo> queryHistory(
        GisMonitorDataHistoryBo bo, String deviceCode, int offset, Integer limit) {
        StringBuilder sql = new StringBuilder("select collect_time, history_id, device_id, metric_value_raw, metric_name, metric_unit, "
            + "data_status, source_type, raw_data_id, target_type, target_id, enterprise_id, dept_id, metric_code from ")
            .append(qualified(STABLE_NAME)).append(" where 1 = 1");
        List<Object> args = new java.util.ArrayList<>();
        appendHistoryWhere(sql, args, bo, deviceCode);
        sql.append(" order by collect_time desc, history_id desc");
        if (limit != null) {
            sql.append(" limit ? offset ?");
            args.add(limit);
            args.add(offset);
        }
        return jdbcTemplate.query(sql.toString(), this::mapRow, args.toArray());
    }

    @Override
    public long countHistory(GisMonitorDataHistoryBo bo, String deviceCode) {
        StringBuilder sql = new StringBuilder("select count(*) from ")
            .append(qualified(STABLE_NAME)).append(" where 1 = 1");
        List<Object> args = new java.util.ArrayList<>();
        appendHistoryWhere(sql, args, bo, deviceCode);
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
        return count == null ? 0L : count;
    }

    @Override
    public List<GisMonitorDataHistoryVo> queryDeviceHistory(String deviceCode, String metricCode, String type,
                                                             LocalDateTime beginTime, LocalDateTime endTime,
                                                             int offset, int limit) {
        if (deviceCode == null || deviceCode.isBlank()) {
            return List.of();
        }
        StringBuilder sql = new StringBuilder("select collect_time, history_id, device_id, metric_value_raw, metric_name, metric_unit, "
            + "data_status, source_type, raw_data_id, target_type, target_id, enterprise_id, dept_id, metric_code "
            + "from ").append(qualified(STABLE_NAME))
            .append(" where device_code = ?");
        if (metricCode != null && !metricCode.isBlank()) {
            sql.append(" and metric_code = ?");
        }
        if (beginTime != null) {
            sql.append(" and collect_time >= ?");
        }
        if (endTime != null) {
            sql.append(" and collect_time <= ?");
        }
        sql.append(" order by collect_time desc, history_id desc limit ? offset ?");
        List<Object> args = new java.util.ArrayList<>();
        args.add(deviceCode);
        if (metricCode != null && !metricCode.isBlank()) args.add(metricCode);
        if (beginTime != null) args.add(beginTime);
        if (endTime != null) args.add(endTime);
        args.add(limit);
        args.add(offset);
        return jdbcTemplate.query(sql.toString(), this::mapRow, args.toArray());
    }

    @Override
    public List<GisMonitorDataHistoryVo> queryBucket(String deviceCode, String metricCode,
                                                       LocalDateTime beginTime, LocalDateTime endTime) {
        if (deviceCode == null || deviceCode.isBlank() || metricCode == null || metricCode.isBlank()) {
            return List.of();
        }
        return jdbcTemplate.query("select collect_time, history_id, device_id, metric_value_raw, metric_name, metric_unit, "
                + "data_status, source_type, raw_data_id, target_type, target_id, enterprise_id, dept_id, metric_code "
                + "from " + qualified(STABLE_NAME)
                + " where device_code = ? and metric_code = ? and collect_time >= ? and collect_time < ? "
                + "order by collect_time desc, history_id desc",
            this::mapRow, deviceCode, metricCode, beginTime, endTime);
    }

    @Override
    public List<GisMonitorDataHistoryVo> queryDeviceAverage(String deviceCode, String metricCode, String type,
                                                              LocalDateTime beginTime, LocalDateTime endTime) {
        if (deviceCode == null || deviceCode.isBlank()) return List.of();
        String interval = "DAY".equalsIgnoreCase(type) ? "1d" : "1h";
        StringBuilder sql = new StringBuilder("select _wstart as collect_time, avg(metric_value_num) as metric_value_num, "
            + "last(device_id) as device_id, last(metric_name) as metric_name, last(metric_unit) as metric_unit, "
            + "last(data_status) as data_status, last(source_type) as source_type, last(target_type) as target_type, "
            + "last(target_id) as target_id, last(enterprise_id) as enterprise_id, last(dept_id) as dept_id, "
            + "metric_code from ").append(qualified(STABLE_NAME))
            .append(" where device_code = ? and metric_value_num is not null");
        if (metricCode != null && !metricCode.isBlank()) sql.append(" and metric_code = ?");
        if (beginTime != null) sql.append(" and collect_time >= ?");
        if (endTime != null) sql.append(" and collect_time <= ?");
        sql.append(" partition by metric_code interval(").append(interval)
            .append(") order by _wstart desc, metric_code");
        List<Object> args = new java.util.ArrayList<>();
        args.add(deviceCode);
        if (metricCode != null && !metricCode.isBlank()) args.add(metricCode);
        if (beginTime != null) args.add(beginTime);
        if (endTime != null) args.add(endTime);
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            GisMonitorDataHistoryVo vo = new GisMonitorDataHistoryVo();
            vo.setCollectTime(rs.getObject("collect_time", LocalDateTime.class));
            vo.setDeviceId(nullableLong(rs, "device_id"));
            double value = rs.getDouble("metric_value_num");
            vo.setMetricValue(rs.wasNull() ? null : Double.toString(value));
            vo.setMetricName(rs.getString("metric_name"));
            vo.setMetricUnit(rs.getString("metric_unit"));
            vo.setDataStatus(rs.getString("data_status"));
            vo.setSourceType(rs.getString("source_type"));
            vo.setTargetType(rs.getString("target_type"));
            vo.setTargetId(nullableLong(rs, "target_id"));
            vo.setEnterpriseId(nullableLong(rs, "enterprise_id"));
            vo.setDeptId(nullableLong(rs, "dept_id"));
            vo.setMetricCode(rs.getString("metric_code"));
            return vo;
        }, args.toArray());
    }

    @Override
    public long countDeviceHistory(String deviceCode, String metricCode, LocalDateTime beginTime, LocalDateTime endTime) {
        if (deviceCode == null || deviceCode.isBlank()) return 0L;
        StringBuilder sql = new StringBuilder("select count(*) from ").append(qualified(STABLE_NAME))
            .append(" where device_code = ?");
        if (metricCode != null && !metricCode.isBlank()) sql.append(" and metric_code = ?");
        if (beginTime != null) sql.append(" and collect_time >= ?");
        if (endTime != null) sql.append(" and collect_time <= ?");
        List<Object> args = new java.util.ArrayList<>();
        args.add(deviceCode);
        if (metricCode != null && !metricCode.isBlank()) args.add(metricCode);
        if (beginTime != null) args.add(beginTime);
        if (endTime != null) args.add(endTime);
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
        return count == null ? 0L : count;
    }

    @Override
    public Double sumMetricValue(String metricCode, GisDashboardQueryBo query) {
        StringBuilder sql = new StringBuilder("select sum(metric_value_num) from ")
            .append(qualified(STABLE_NAME)).append(" where metric_code = ? and metric_value_num is not null");
        List<Object> args = new java.util.ArrayList<>();
        args.add(metricCode);
        appendDashboardWhere(sql, args, query);
        return jdbcTemplate.queryForObject(sql.toString(), Double.class, args.toArray());
    }

    @Override
    public Long countExceededToday(GisDashboardQueryBo query) {
        StringBuilder sql = new StringBuilder("select count(*) from ").append(qualified(STABLE_NAME))
            .append(" where data_status = 'EXCEEDED' and collect_time >= ? and collect_time < ?");
        LocalDateTime today = LocalDateTime.now().toLocalDate().atStartOfDay();
        List<Object> args = new java.util.ArrayList<>(List.of(today, today.plusDays(1)));
        appendDashboardWhere(sql, args, query);
        return jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    }

    @Override
    public List<GisDashboardChartItemVo> selectDrainageRank(GisDashboardQueryBo query) {
        StringBuilder sql = new StringBuilder("select enterprise_id, sum(metric_value_num) as total from ")
            .append(qualified(STABLE_NAME)).append(" where metric_code = 'FLOW' and metric_value_num is not null");
        List<Object> args = new java.util.ArrayList<>();
        appendDashboardWhere(sql, args, query);
        sql.append(" group by enterprise_id order by total desc limit 10");
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            GisDashboardChartItemVo item = new GisDashboardChartItemVo();
            Long enterpriseId = nullableLong(rs, "enterprise_id");
            item.setCode(enterpriseId == null ? "未知企业" : String.valueOf(enterpriseId));
            item.setName(item.getCode());
            item.setValue(rs.getDouble("total"));
            item.setUnit("m3");
            return item;
        }, args.toArray());
    }

    @Override
    public List<GisMonitorDataHistoryVo> queryTarget(String targetType, Long targetId) {
        return jdbcTemplate.query("select collect_time, history_id, device_id, metric_value_raw, metric_name, metric_unit, "
                + "data_status, source_type, raw_data_id, target_type, target_id, enterprise_id, dept_id, metric_code "
                + "from " + qualified(STABLE_NAME)
                + " where target_type = ? and target_id = ? order by collect_time desc, history_id desc",
            this::mapRow, targetType, targetId);
    }

    private void appendDashboardWhere(StringBuilder sql, List<Object> args, GisDashboardQueryBo query) {
        if (query == null) return;
        if (query.getDeptId() != null) {
            sql.append(" and dept_id = ?");
            args.add(query.getDeptId());
        }
        if (query.getEnterpriseId() != null) {
            sql.append(" and enterprise_id = ?");
            args.add(query.getEnterpriseId());
        }
        if (query.getBeginTime() != null) {
            sql.append(" and collect_time >= ?");
            args.add(query.getBeginTime());
        }
        if (query.getEndTime() != null) {
            sql.append(" and collect_time <= ?");
            args.add(query.getEndTime());
        }
    }

    /** 追加后台历史查询条件。 */
    private void appendHistoryWhere(
        StringBuilder sql, List<Object> args, GisMonitorDataHistoryBo bo, String deviceCode) {
        GisMonitorDataHistoryBo query = bo == null ? new GisMonitorDataHistoryBo() : bo;
        if (deviceCode != null && !deviceCode.isBlank()) {
            sql.append(" and device_code = ?");
            args.add(deviceCode);
        }
        if (query.getDeptId() != null) {
            sql.append(" and dept_id = ?");
            args.add(query.getDeptId());
        }
        if (query.getEnterpriseId() != null) {
            sql.append(" and enterprise_id = ?");
            args.add(query.getEnterpriseId());
        }
        if (query.getTargetType() != null && !query.getTargetType().isBlank()) {
            sql.append(" and target_type = ?");
            args.add(query.getTargetType());
        }
        if (query.getTargetId() != null) {
            sql.append(" and target_id = ?");
            args.add(query.getTargetId());
        }
        if (query.getMetricCode() != null && !query.getMetricCode().isBlank()) {
            sql.append(" and metric_code = ?");
            args.add(query.getMetricCode());
        }
        if (query.getDataStatus() != null && !query.getDataStatus().isBlank()) {
            sql.append(" and data_status = ?");
            args.add(query.getDataStatus());
        }
        if (query.getSourceType() != null && !query.getSourceType().isBlank()) {
            sql.append(" and source_type = ?");
            args.add(query.getSourceType());
        }
        Object beginTime = query.getParams() == null ? null : query.getParams().get("beginTime");
        Object endTime = query.getParams() == null ? null : query.getParams().get("endTime");
        if (beginTime != null) {
            sql.append(" and collect_time >= ?");
            args.add(beginTime);
        }
        if (endTime != null) {
            sql.append(" and collect_time <= ?");
            args.add(endTime);
        }
    }

    @Override
    public void run(ApplicationArguments args) {
        initializeTaosService();
    }

    /** 委托通用Taos服务初始化数据库和超级表。 */
    private synchronized void initializeTaosService() {
        if (stableReady) return;
        taosService.initialize();
        stableReady = true;
    }

    /** 生成安全的子表名称。 */
    public static String childTable(String deviceCode, String metricCode) {
        return GisMonitorDataHistoryTaosTable.childTable(deviceCode, metricCode);
    }

    private String qualified(String identifier) {
        return validIdentifier(DATABASE_NAME, "TDengine数据库名称") + "."
            + validIdentifier(identifier, "TDengine表名称");
    }

    /** 校验TDengine标识符。 */
    private static String validIdentifier(String identifier, String label) {
        if (identifier == null || !IDENTIFIER_PATTERN.matcher(identifier).matches()) {
            throw new IllegalArgumentException(label + "不合法");
        }
        return identifier;
    }

    private GisMonitorDataHistoryVo mapRow(ResultSet rs, int rowNum) throws SQLException {
        GisMonitorDataHistoryVo vo = new GisMonitorDataHistoryVo();
        vo.setCollectTime(rs.getObject("collect_time", LocalDateTime.class));
        vo.setHistoryId(rs.getLong("history_id"));
        vo.setDeviceId(rs.getLong("device_id"));
        vo.setMetricValue(rs.getString("metric_value_raw"));
        vo.setMetricName(rs.getString("metric_name"));
        vo.setMetricUnit(rs.getString("metric_unit"));
        vo.setDataStatus(rs.getString("data_status"));
        vo.setSourceType(rs.getString("source_type"));
        vo.setRawDataId(nullableLong(rs, "raw_data_id"));
        vo.setTargetType(rs.getString("target_type"));
        vo.setTargetId(nullableLong(rs, "target_id"));
        vo.setEnterpriseId(nullableLong(rs, "enterprise_id"));
        vo.setDeptId(nullableLong(rs, "dept_id"));
        vo.setMetricCode(rs.getString("metric_code"));
        return vo;
    }

    private Long nullableLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }
}
