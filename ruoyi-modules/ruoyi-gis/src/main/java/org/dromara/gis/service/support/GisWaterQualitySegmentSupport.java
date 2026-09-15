package org.dromara.gis.service.support;

import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 水质采样点的时间连续性判定。
 *
 * <p>实现《水质报警规则》§2.1：相邻采样点间隔落在 {@code 5 <= Δt <= 25} 分钟（含端点）时
 * 视为同一连续段；不满足则记为「空窗」并断开连续段，跨段的点不参与同一次窗口判定。</p>
 *
 * <p>用 {@link Duration} 直接比较而非把间隔取整为分钟：取整会让 25 分 30 秒被算作 25 分钟
 * 从而错误地留在段内。</p>
 *
 * <p>上下界取自算法口径参数，因此「采集间隔改成 15 分钟」这类调整只需改参数表，
 * 不必改代码。</p>
 *
 * @author Liu Hao
 */
public final class GisWaterQualitySegmentSupport {

    private GisWaterQualitySegmentSupport() {
    }

    /**
     * 判定相邻两点是否连续。
     *
     * @param previous 前一个采样时刻
     * @param current 当前采样时刻
     * @param params 算法口径参数
     * @return true 表示同一连续段
     */
    public static boolean isContinuous(LocalDateTime previous, LocalDateTime current,
                                       GisWaterQualityAlgorithmParams params) {
        return isContinuous(previous, current, params.continuityMinMinutes(), params.continuityMaxMinutes());
    }

    /**
     * 按指定窗口判定相邻两点是否连续。
     *
     * @param previous 前一个采样时刻
     * @param current 当前采样时刻
     * @param minMinutes 下界（分钟，含）
     * @param maxMinutes 上界（分钟，含）
     * @return true 表示同一连续段
     */
    public static boolean isContinuous(LocalDateTime previous, LocalDateTime current, int minMinutes, int maxMinutes) {
        if (previous == null || current == null) {
            return false;
        }
        Duration gap = Duration.between(previous, current);
        return gap.compareTo(Duration.ofMinutes(minMinutes)) >= 0
            && gap.compareTo(Duration.ofMinutes(maxMinutes)) <= 0;
    }

    /**
     * 判定是否构成空窗（断段）。
     *
     * @param previous 前一个采样时刻
     * @param current 当前采样时刻
     * @param params 算法口径参数
     * @return true 表示应断开连续段
     */
    public static boolean breaksSegment(LocalDateTime previous, LocalDateTime current,
                                        GisWaterQualityAlgorithmParams params) {
        return !isContinuous(previous, current, params);
    }

    /**
     * 计算两点间隔的分钟数，便于排查与告警内容渲染。
     *
     * @param previous 前一个采样时刻
     * @param current 当前采样时刻
     * @return 间隔分钟数；任一时刻为空或当前不在前一个之后时返回null
     */
    public static Long gapMinutes(LocalDateTime previous, LocalDateTime current) {
        if (previous == null || current == null) {
            return null;
        }
        Duration gap = Duration.between(previous, current);
        return gap.isNegative() ? null : gap.toMinutes();
    }
}
