package org.dromara.gis.mybatis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * TDengine 时间结果映射处理器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisTdengineLocalDateTimeTypeHandlerTest {

    @Test
    void readsTimestampAndConvertsToLocalDateTimeWithoutTypedGetObject() throws Exception {
        ResultSet resultSet = mock(ResultSet.class);
        Timestamp timestamp = Timestamp.valueOf(LocalDateTime.of(2026, 8, 21, 10, 20, 30));
        when(resultSet.getTimestamp("collect_time")).thenReturn(timestamp);

        LocalDateTime value = new GisTdengineLocalDateTimeTypeHandler()
            .getNullableResult(resultSet, "collect_time");

        assertThat(value).isEqualTo(timestamp.toLocalDateTime());
        verify(resultSet).getTimestamp("collect_time");
        verify(resultSet, never()).getObject(anyString(), eq(LocalDateTime.class));
    }

    @Test
    void returnsNullWhenTimestampIsNull() throws Exception {
        ResultSet resultSet = mock(ResultSet.class);
        when(resultSet.getTimestamp("collect_time")).thenReturn(null);

        LocalDateTime value = new GisTdengineLocalDateTimeTypeHandler()
            .getNullableResult(resultSet, "collect_time");

        assertThat(value).isNull();
        verify(resultSet).getTimestamp("collect_time");
    }

    @Test
    void readsTimestampByColumnIndex() throws Exception {
        ResultSet resultSet = mock(ResultSet.class);
        Timestamp timestamp = Timestamp.valueOf(LocalDateTime.of(2026, 8, 21, 11, 30));
        when(resultSet.getTimestamp(1)).thenReturn(timestamp);

        LocalDateTime value = new GisTdengineLocalDateTimeTypeHandler().getNullableResult(resultSet, 1);

        assertThat(value).isEqualTo(timestamp.toLocalDateTime());
        verify(resultSet).getTimestamp(1);
    }

    @Test
    void readsTimestampFromCallableStatement() throws Exception {
        CallableStatement statement = mock(CallableStatement.class);
        Timestamp timestamp = Timestamp.valueOf(LocalDateTime.of(2026, 8, 21, 12, 40));
        when(statement.getTimestamp(1)).thenReturn(timestamp);

        LocalDateTime value = new GisTdengineLocalDateTimeTypeHandler().getNullableResult(statement, 1);

        assertThat(value).isEqualTo(timestamp.toLocalDateTime());
        verify(statement).getTimestamp(1);
    }

    @Test
    void writesLocalDateTimeAsUtcQuotedStringInServerTimezone() throws Exception {
        PreparedStatement statement = mock(PreparedStatement.class);
        LocalDateTime secondValue = LocalDateTime.of(2026, 8, 21, 13, 50);
        LocalDateTime fractionalValue = LocalDateTime.of(2026, 8, 21, 13, 50, 0, 123_000_000);

        GisTdengineLocalDateTimeTypeHandler handler =
            new GisTdengineLocalDateTimeTypeHandler(ZoneId.of("Asia/Shanghai"));
        handler.setNonNullParameter(statement, 1, secondValue, null);
        handler.setNonNullParameter(statement, 2, fractionalValue, null);

        verify(statement).setString(1, "2026-08-21 05:50:00");
        verify(statement).setString(2, "2026-08-21 05:50:00.123");
        verify(statement, never()).setTimestamp(1, Timestamp.valueOf(secondValue));
        verify(statement, never()).setTimestamp(2, Timestamp.valueOf(fractionalValue));
    }

    @Test
    void keepsSameInstantAcrossBusinessAndTdengineZones() throws Exception {
        PreparedStatement statement = mock(PreparedStatement.class);
        GisTdengineLocalDateTimeTypeHandler handler =
            new GisTdengineLocalDateTimeTypeHandler(ZoneId.of("Asia/Shanghai"));

        handler.setNonNullParameter(statement, 1, LocalDateTime.of(2026, 8, 25, 0, 30), null);
        handler.setNonNullParameter(statement, 2, LocalDateTime.of(2026, 8, 25, 23, 59), null);

        verify(statement).setString(1, "2026-08-24 16:30:00");
        verify(statement).setString(2, "2026-08-25 15:59:00");
    }
}
