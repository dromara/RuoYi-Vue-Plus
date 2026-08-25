package org.dromara.gis.mybatis;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;

/**
 * TDengine {@link LocalDateTime} 类型处理器。
 *
 * <p>TDengine JDBC 驱动不支持按目标类型读取时间列，因此统一通过
 * {@link ResultSet#getTimestamp(String)} 获取后转换。</p>
 *
 * <p>TDengine 历史数据以 UTC 时间戳存储，字符串时间字面量也按服务器时区（UTC）解析；
 * 而业务侧（MySQL latest、请求参数）使用 GMT+8 本地时间。
 * 写入查询参数前需先把业务本地时间转换为 UTC，否则小时/日桶边界会整体偏移 8 小时。</p>
 *
 * @author Liu Hao
 */
public class GisTdengineLocalDateTimeTypeHandler extends BaseTypeHandler<LocalDateTime> {

    /**
     * TDengine 服务器时区，字符串时间字面量按该时区解析。
     */
    private static final ZoneId TDENGINE_ZONE = ZoneId.of("UTC");

    private static final DateTimeFormatter TDENGINE_DATE_TIME_FORMATTER = new DateTimeFormatterBuilder()
        .appendPattern("yyyy-MM-dd HH:mm:ss")
        .optionalStart()
        .appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true)
        .optionalEnd()
        .toFormatter();

    /**
     * 业务本地时区，默认取应用 JVM 时区（部署为 GMT+8）。
     */
    private final ZoneId appZone;

    /**
     * 默认构造器，供 MyBatis 反射创建，业务时区取 JVM 默认时区。
     */
    public GisTdengineLocalDateTimeTypeHandler() {
        this(ZoneId.systemDefault());
    }

    /**
     * 指定业务时区构造器，便于测试固定时区语义。
     *
     * @param appZone 业务本地时区
     */
    GisTdengineLocalDateTimeTypeHandler(ZoneId appZone) {
        this.appZone = appZone;
    }

    /**
     * 将本地日期时间作为 TDengine 日期字符串写入。
     *
     * @param ps 预编译语句
     * @param index 参数序号
     * @param parameter 本地日期时间
     * @param jdbcType JDBC 类型
     * @throws SQLException JDBC 操作失败时抛出
     */
    @Override
    public void setNonNullParameter(PreparedStatement ps, int index, LocalDateTime parameter, JdbcType jdbcType)
        throws SQLException {
        LocalDateTime utcTime = parameter
            .atZone(appZone)
            .withZoneSameInstant(TDENGINE_ZONE)
            .toLocalDateTime();
        ps.setString(index, utcTime.format(TDENGINE_DATE_TIME_FORMATTER));
    }

    /**
     * 按列名读取 JDBC 时间戳。
     *
     * @param rs 结果集
     * @param columnName 列名
     * @return 本地日期时间
     * @throws SQLException JDBC 操作失败时抛出
     */
    @Override
    public LocalDateTime getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return toLocalDateTime(rs.getTimestamp(columnName));
    }

    /**
     * 按列序号读取 JDBC 时间戳。
     *
     * @param rs 结果集
     * @param columnIndex 列序号
     * @return 本地日期时间
     * @throws SQLException JDBC 操作失败时抛出
     */
    @Override
    public LocalDateTime getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return toLocalDateTime(rs.getTimestamp(columnIndex));
    }

    /**
     * 从存储过程结果读取 JDBC 时间戳。
     *
     * @param cs 存储过程语句
     * @param columnIndex 列序号
     * @return 本地日期时间
     * @throws SQLException JDBC 操作失败时抛出
     */
    @Override
    public LocalDateTime getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return toLocalDateTime(cs.getTimestamp(columnIndex));
    }

    /**
     * 将 JDBC 时间戳转换为本地日期时间。
     *
     * @param timestamp JDBC 时间戳
     * @return 本地日期时间，时间戳为空时返回 {@code null}
     */
    private LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}
