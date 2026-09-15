package org.dromara.gis.pull.pmc;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * 污染源平台采样时间解析测试。
 *
 * <p>这一层守的是「采集时间用平台采样时间而不是抓取时刻」这个决策：
 * 平台实时数据有 2~3 分钟固有延迟，若用抓取时刻，趋势图整体右移，
 * 也看不出某个站点是在掉数。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPmcSampleTimeSupportTest {

    /**
     * 平台实时视图的格式：月、日、时不补零。
     */
    @Test
    void parsesPlatformRealtimeFormatWithoutZeroPadding() {
        assertThat(GisPmcSampleTimeSupport.parse("2026/9/15 10:54:00"))
            .isEqualTo(LocalDateTime.of(2026, 9, 15, 10, 54, 0));
        assertThat(GisPmcSampleTimeSupport.parse("2026/12/31 0:05:00"))
            .isEqualTo(LocalDateTime.of(2026, 12, 31, 0, 5, 0));
    }

    /**
     * 兼容秒缺失与连字符分隔的写法。
     */
    @Test
    void parsesToleratedVariantFormats() {
        assertThat(GisPmcSampleTimeSupport.parse("2026/9/15 10:54"))
            .isEqualTo(LocalDateTime.of(2026, 9, 15, 10, 54, 0));
        assertThat(GisPmcSampleTimeSupport.parse("2026-9-15 10:54:00"))
            .isEqualTo(LocalDateTime.of(2026, 9, 15, 10, 54, 0));
        assertThat(GisPmcSampleTimeSupport.parse("2026-09-15 10:54:00"))
            .isEqualTo(LocalDateTime.of(2026, 9, 15, 10, 54, 0));
    }

    /**
     * 空值与脏值一律返回 null，既不抛异常也不臆造时间。
     *
     * <p>单个站点的脏值不应该让整轮采集失败，也不该丢掉这条读数：
     * 调用方按「采集时间未提供」处理，由写入层兜底为当前时间。</p>
     */
    @Test
    void returnsNullForDirtyValuesWithoutThrowing() {
        List<String> dirty = List.of(
            "", "   ", "abc", "/", "2026/9/15", "2026/13/45 99:99:99",
            "15/9/2026 10:54:00", "2026年9月15日 10:54:00"
        );
        for (String raw : dirty) {
            assertThatCode(() -> GisPmcSampleTimeSupport.parse(raw))
                .as("脏值不得抛异常：%s", raw)
                .doesNotThrowAnyException();
            assertThat(GisPmcSampleTimeSupport.parse(raw))
                .as("脏值不得臆造时间：%s", raw)
                .isNull();
        }
        assertThat(GisPmcSampleTimeSupport.parse(null)).isNull();
    }

    /**
     * 新鲜度按平台时间而非本机时间计算。
     *
     * <p>平台服务器时钟比本机快约 2 分钟，若拿本机时间做参考，
     * 「数据延迟」会算出负数。这里以响应头 Date 解析出的平台时间作参考。</p>
     */
    @Test
    void computesStalenessAgainstPlatformClock() {
        LocalDateTime sample = LocalDateTime.of(2026, 9, 15, 10, 54, 0);
        LocalDateTime serverNow = LocalDateTime.of(2026, 9, 15, 10, 56, 30);

        assertThat(GisPmcSampleTimeSupport.stalenessSeconds(sample, serverNow)).isEqualTo(150L);
        assertThat(GisPmcSampleTimeSupport.stalenessSeconds(sample, sample)).isZero();
    }

    /**
     * 任一入参缺失时新鲜度不可计算，返回 null 而不是抛异常。
     */
    @Test
    void stalenessIsNullWhenEitherSideMissing() {
        LocalDateTime value = LocalDateTime.of(2026, 9, 15, 10, 54, 0);

        assertThat(GisPmcSampleTimeSupport.stalenessSeconds(null, value)).isNull();
        assertThat(GisPmcSampleTimeSupport.stalenessSeconds(value, null)).isNull();
        assertThat(GisPmcSampleTimeSupport.stalenessSeconds(null, null)).isNull();
    }
}
