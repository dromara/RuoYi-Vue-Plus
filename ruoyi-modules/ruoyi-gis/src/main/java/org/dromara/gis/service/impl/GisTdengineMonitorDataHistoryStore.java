package org.dromara.gis.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.gis.config.GisTdengineProperties;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    private static final DateTimeFormatter TDENGINE_TIMESTAMP_FORMATTER =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private final JdbcTemplate jdbcTemplate;
    private final GisTdengineProperties properties;
    private volatile boolean stableReady;

    /**
     * 创建TDengine历史数据存储。
     *
     * @param jdbcTemplate TDengine专用JDBC模板
     * @param properties TDengine配置
     */
    public GisTdengineMonitorDataHistoryStore(
        JdbcTemplate jdbcTemplate,
        GisTdengineProperties properties) {
        this.jdbcTemplate = jdbcTemplate;
        this.properties = properties;
    }

    /**
     * 按TDengine实体携带的子表名称分组批量写入。
     *
     * @param rows TDengine历史数据实体
     */
    public void insertBatch(List<GisMonitorDataHistoryTaos> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Map<String, List<GisMonitorDataHistoryTaos>> grouped = new LinkedHashMap<>();
        for (GisMonitorDataHistoryTaos row : rows) {
            if (row == null || row.getTableName() == null || row.getTableName().isBlank()
                || row.getDeviceCode() == null || row.getDeviceCode().isBlank()
                || row.getMetricCode() == null || row.getMetricCode().isBlank()) {
                continue;
            }
            grouped.computeIfAbsent(row.getTableName(), ignored -> new ArrayList<>()).add(row);
        }
        grouped.forEach(this::writeChildTableBatch);
    }

    /**
     * 将单个子表的数据按1000行拆分写入。
     *
     * @param table 子表名称
     * @param rows 子表历史数据实体
     */
    private void writeChildTableBatch(String table, List<GisMonitorDataHistoryTaos> rows) {
        GisMonitorDataHistoryTaos first = rows.get(0);
        String prefix = "insert into " + qualified(table) + " using " + qualified(properties.getStableName())
            + " (device_code, metric_code) tags (" + sqlValue(first.getDeviceCode()) + ", "
            + sqlValue(first.getMetricCode()) + ") "
            + "(collect_time, history_id, device_id, metric_value_num, metric_value_raw, metric_name, metric_unit, "
            + "data_status, source_type, raw_data_id, target_type, target_id, enterprise_id, dept_id, remark) values ";
        for (int offset = 0; offset < rows.size(); offset += 1000) {
            List<GisMonitorDataHistoryTaos> batch = rows.subList(offset, Math.min(offset + 1000, rows.size()));
            StringBuilder sql = new StringBuilder(prefix);
            for (int index = 0; index < batch.size(); index++) {
                if (index > 0) sql.append(", ");
                GisMonitorDataHistoryTaos row = batch.get(index);
                sql.append('(')
                    .append(sqlValue(row.getCollectTime())).append(", ")
                    .append(sqlValue(row.getHistoryId())).append(", ")
                    .append(sqlValue(row.getDeviceId())).append(", ")
                    .append(sqlValue(row.getMetricValueNum())).append(", ")
                    .append(sqlValue(row.getMetricValueRaw())).append(", ")
                    .append(sqlValue(row.getMetricName())).append(", ")
                    .append(sqlValue(row.getMetricUnit())).append(", ")
                    .append(sqlValue(row.getDataStatus())).append(", ")
                    .append(sqlValue(row.getSourceType())).append(", ")
                    .append(sqlValue(row.getRawDataId())).append(", ")
                    .append(sqlValue(row.getTargetType())).append(", ")
                    .append(sqlValue(row.getTargetId())).append(", ")
                    .append(sqlValue(row.getEnterpriseId())).append(", ")
                    .append(sqlValue(row.getDeptId())).append(", ")
                    .append(sqlValue(row.getRemark())).append(')');
            }
            jdbcTemplate.update(sql.toString());
        }
    }

    /**
     * 将实体字段转换为TDengine原生批量SQL值。
     *
     * @param value 字段值
     * @return SQL值
     */
    private static String sqlValue(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof LocalDateTime dateTime) {
            return "'" + TDENGINE_TIMESTAMP_FORMATTER.format(dateTime) + "'";
        }
        return "'" + quote(value.toString()) + "'";
    }

    @Override
    public List<GisMonitorDataHistoryVo> queryHistory(
        GisMonitorDataHistoryBo bo, String deviceCode, int offset, Integer limit) {
        StringBuilder sql = new StringBuilder("select collect_time, history_id, device_id, metric_value_raw, metric_name, metric_unit, "
            + "data_status, source_type, raw_data_id, target_type, target_id, enterprise_id, dept_id, metric_code from ")
            .append(qualified(properties.getStableName())).append(" where 1 = 1");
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
            .append(qualified(properties.getStableName())).append(" where 1 = 1");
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
            + "from ").append(qualified(properties.getStableName()))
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
                + "from " + qualified(properties.getStableName())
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
            + "metric_code from ").append(qualified(properties.getStableName()))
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
        StringBuilder sql = new StringBuilder("select count(*) from ").append(qualified(properties.getStableName()))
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
            .append(qualified(properties.getStableName())).append(" where metric_code = ? and metric_value_num is not null");
        List<Object> args = new java.util.ArrayList<>();
        args.add(metricCode);
        appendDashboardWhere(sql, args, query);
        return jdbcTemplate.queryForObject(sql.toString(), Double.class, args.toArray());
    }

    @Override
    public Long countExceededToday(GisDashboardQueryBo query) {
        StringBuilder sql = new StringBuilder("select count(*) from ").append(qualified(properties.getStableName()))
            .append(" where data_status = 'EXCEEDED' and collect_time >= ? and collect_time < ?");
        LocalDateTime today = LocalDateTime.now().toLocalDate().atStartOfDay();
        List<Object> args = new java.util.ArrayList<>(List.of(today, today.plusDays(1)));
        appendDashboardWhere(sql, args, query);
        return jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    }

    @Override
    public List<GisDashboardChartItemVo> selectDrainageRank(GisDashboardQueryBo query) {
        StringBuilder sql = new StringBuilder("select enterprise_id, sum(metric_value_num) as total from ")
            .append(qualified(properties.getStableName())).append(" where metric_code = 'FLOW' and metric_value_num is not null");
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
                + "from " + qualified(properties.getStableName())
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

    /**
     * 判断是否从TDengine读取。
     *
     * @return true读取TDengine
     */
    public boolean readEnabled() {
        return properties.isReadEnabled();
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureStable();
    }

    /** 确保超级表存在。 */
    private synchronized void ensureStable() {
        if (stableReady) return;
        jdbcTemplate.execute("create database if not exists "
            + validIdentifier(properties.getDatabase(), "TDengine数据库名称"));
        jdbcTemplate.execute("create stable if not exists " + qualified(properties.getStableName()) + " ("
            + "collect_time timestamp, history_id bigint composite key, device_id bigint, metric_value_num double, "
            + "metric_value_raw varchar(128), metric_name varchar(128), metric_unit varchar(32), data_status varchar(32), "
            + "source_type varchar(32), raw_data_id bigint, target_type varchar(32), target_id bigint, enterprise_id bigint, "
            + "dept_id bigint, remark varchar(500)) tags (device_code varchar(64), metric_code varchar(64))");
        stableReady = true;
    }

    /** 生成安全的子表名称。 */
    public static String childTable(String deviceCode, String metricCode) {
        return GisMonitorDataHistoryTaosTable.childTable(deviceCode, metricCode);
    }

    private String qualified(String identifier) {
        return validIdentifier(properties.getDatabase(), "TDengine数据库名称") + "."
            + validIdentifier(identifier, "TDengine表名称");
    }

    /** 校验TDengine标识符。 */
    private static String validIdentifier(String identifier, String label) {
        if (identifier == null || !IDENTIFIER_PATTERN.matcher(identifier).matches()) {
            throw new IllegalArgumentException(label + "不合法");
        }
        return identifier;
    }

    private static String quote(String value) {
        return value.replace("'", "''");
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
