package org.dromara.gis.pull.pmc;

import org.dromara.common.core.utils.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 污染源平台采样时间解析。
 *
 * <p>平台的「采样时间」形如 {@code 2026/9/15 10:54:00}：月与日不补零，
 * 因此不能用 ISO 解析。用它可以得到**平台上报的真实时刻**，
 * 而不是我们抓取的时刻——两者相差 2~3 分钟（平台固有上报延迟），
 * 用抓取时刻会把这个延迟抹平，趋势图整体右移，也看不出站点掉数。</p>
 *
 * <p>平台时间不带时区，按 {@code Asia/Shanghai} 语义直接取本地时间。</p>
 *
 * @author Liu Hao
 */
final class GisPmcSampleTimeSupport {

    /**
     * 平台实时视图使用的格式：月、日、时不补零。
     */
    private static final List<DateTimeFormatter> FORMATTERS = List.of(
        DateTimeFormatter.ofPattern("yyyy/M/d H:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy/M/d H:mm"),
        DateTimeFormatter.ofPattern("yyyy-M-d H:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    );

    private GisPmcSampleTimeSupport() {
    }

    /**
     * 解析采样时间。
     *
     * <p>解析失败返回 null 而不是抛异常：单个站点的脏值不应该让整轮采集失败，
     * 也不该丢掉这条读数。调用方按「采集时间未提供」处理，由写入层兜底为当前时间。</p>
     *
     * @param raw 原始文本
     * @return 采样时间，无法解析时返回 null
     */
    static LocalDateTime parse(String raw) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        String value = raw.trim();
        for (DateTimeFormatter formatter : FORMATTERS) {
            try {
                return LocalDateTime.parse(value, formatter);
            } catch (DateTimeParseException ignored) {
                // 换下一种格式
            }
        }
        return null;
    }

    /**
     * 计算数据新鲜度：平台当前时间与采样时间之差，单位秒。
     *
     * <p>平台服务器时钟本身比本机快约 2 分钟，所以必须用响应头 {@code Date}
     * 而不是本机时间作参考，否则「数据延迟」会算出负数。</p>
     *
     * @param sampleTime 采样时间
     * @param serverTime 平台时间
     * @return 延迟秒数，任一为空时返回 null
     */
    static Long stalenessSeconds(LocalDateTime sampleTime, LocalDateTime serverTime) {
        if (sampleTime == null || serverTime == null) {
            return null;
        }
        return Duration.between(sampleTime, serverTime).getSeconds();
    }
}
