package org.dromara.gis.service.support;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

/**
 * 历史监测数据采集时间范围辅助类。
 *
 * <p>历史监测数据列表与导出要求必须带采集时间；未指定时按「今年整年」兜底，
 * 避免无条件查询全量历史数据。</p>
 *
 * @author Liu Hao
 */
public final class GisMonitorHistoryTimeRangeSupport {

    /**
     * 查询参数-采集开始时间。
     */
    public static final String BEGIN_TIME = "beginTime";

    /**
     * 查询参数-采集结束时间。
     */
    public static final String END_TIME = "endTime";

    /**
     * 支持的字符串时间格式，按精度从高到低尝试。
     */
    private static final List<DateTimeFormatter> TIME_FORMATTERS = List.of(
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd"));

    private GisMonitorHistoryTimeRangeSupport() {
    }

    /**
     * 按今年整年兜底采集时间范围。
     *
     * @param bo 查询条件，空安全
     */
    public static void applyDefaultYearRange(GisMonitorDataHistoryBo bo) {
        applyDefaultYearRange(bo, LocalDate.now());
    }

    /**
     * 按基准日期所在年份兜底采集时间范围。
     *
     * <p>只填补缺失的一端：两端都缺失时取基准日期的整年；仅缺失开始时间时取结束时间所在年份的年首；
     * 仅缺失结束时间时取开始时间所在年份的年尾。已给出的时间条件保持不变。</p>
     *
     * @param bo   查询条件，空安全
     * @param base 基准日期，为空时不处理
     */
    public static void applyDefaultYearRange(GisMonitorDataHistoryBo bo, LocalDate base) {
        if (bo == null || base == null || bo.getParams() == null) {
            return;
        }
        Map<String, Object> params = bo.getParams();
        LocalDate beginDate = resolveDate(params.get(BEGIN_TIME));
        LocalDate endDate = resolveDate(params.get(END_TIME));
        if (beginDate == null && endDate == null) {
            params.put(BEGIN_TIME, startOfYear(base));
            params.put(END_TIME, endOfYear(base));
            return;
        }
        if (beginDate == null) {
            params.put(BEGIN_TIME, startOfYear(endDate));
            return;
        }
        if (endDate == null) {
            params.put(END_TIME, endOfYear(beginDate));
        }
    }

    /**
     * 取一年起始时刻。
     *
     * @param date 日期
     * @return 当年1月1日00:00:00
     */
    private static LocalDateTime startOfYear(LocalDate date) {
        return date.withDayOfYear(1).atStartOfDay();
    }

    /**
     * 取一年结束时刻（含当年最后一秒）。
     *
     * @param date 日期
     * @return 当年12月31日23:59:59
     */
    private static LocalDateTime endOfYear(LocalDate date) {
        return LocalDateTime.of(date.withDayOfYear(date.lengthOfYear()), LocalTime.MAX.withNano(0));
    }

    /**
     * 解析查询参数中的采集时间，无法识别时视为未指定。
     *
     * @param value 查询参数值
     * @return 日期，未指定或无法识别时返回null
     */
    private static LocalDate resolveDate(Object value) {
        if (value instanceof LocalDateTime dateTime) {
            return dateTime.toLocalDate();
        }
        if (value instanceof LocalDate date) {
            return date;
        }
        if (value instanceof CharSequence text) {
            String trimmed = text.toString().trim();
            if (StringUtils.isBlank(trimmed)) {
                return null;
            }
            for (DateTimeFormatter formatter : TIME_FORMATTERS) {
                try {
                    return LocalDate.parse(trimmed, formatter);
                } catch (DateTimeParseException ignored) {
                    // 继续尝试下一种格式
                }
            }
        }
        return null;
    }
}
