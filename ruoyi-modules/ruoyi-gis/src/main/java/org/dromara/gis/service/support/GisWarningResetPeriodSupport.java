package org.dromara.gis.service.support;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 预警重置周期的边界计算。
 *
 * <p>把时间轴按「周期小时数」切成等间隔网格，网格锚定在 {@link #RESET_ANCHOR}（第 0 期起点）。
 * 给定任意时刻都能直接算出它落在第几期、以及它所在期的起点，因此跨越判定是<b>纯函数</b>：
 * 不依赖当前时间、不依赖定时任务，同一批采样点无论何时重放都得到相同结果。</p>
 *
 * <p><b>为什么锚点是代码常量而不是「参数生效日」</b>：若以参数最后保存时间为第 0 期，运维每改一次
 * 参数（哪怕只改备注）重置日就整体平移，历史数据重放也会落到不同的边界上，同一份数据两次评估
 * 会得出不同结论。固定锚点后，48 小时这类跨天周期的重置日全局唯一确定。</p>
 *
 * <p><b>为什么用「周期序号比较」而不是「是否越过某个时刻」</b>：序号比较天然处理「跨过多个周期」
 * （间隔数天）与「恰好落在边界上」（边界归属于新周期）两个边界，不需要额外的修正分支。</p>
 *
 * <p><b>为什么不用 cron</b>：cron 的 {@code *&#47;N} 语义是「每个周期内能被 N 整除的刻度」而非
 * 「每 N 个时间单位」，间隔会在周期边界处退化（{@code 0 0 *&#47;2 * *} 在月边界只有 1 天）；
 * 且 cron 是墙钟调度器，与「历史重放可复现、停机不丢重置」的幂等约束在结构上冲突。</p>
 *
 * @author Liu Hao
 */
public final class GisWarningResetPeriodSupport {

    /**
     * 重置网格的基准时刻（第 0 期起点）。
     */
    public static final LocalDateTime RESET_ANCHOR = LocalDateTime.of(2026, 1, 1, 0, 0);

    private GisWarningResetPeriodSupport() {
    }

    /**
     * 判断两个采样点之间是否跨过了重置边界。
     *
     * @param previous 同一状态行上次评估的采样时刻，可为null
     * @param current 本次评估的采样时刻，可为null
     * @param intervalHours 重置周期（小时）
     * @return true 表示跨过了一次或多次重置
     */
    public static boolean isResetCrossed(LocalDateTime previous, LocalDateTime current, int intervalHours) {
        if (previous == null || current == null || intervalHours <= 0) {
            return false;
        }
        return periodIndex(current, intervalHours) > periodIndex(previous, intervalHours);
    }

    /**
     * 取给定时刻所在重置周期的起点，即「距该时刻最近的一个已到来的重置边界」。
     *
     * @param time 采样时刻
     * @param intervalHours 重置周期（小时）
     * @return 周期起点；入参不合法时返回null
     */
    public static LocalDateTime cutoffBeforeReset(LocalDateTime time, int intervalHours) {
        if (time == null || intervalHours <= 0) {
            return null;
        }
        return RESET_ANCHOR.plusSeconds(periodIndex(time, intervalHours) * intervalHours * 3600L);
    }

    /**
     * 计算给定时刻所属的重置周期序号。
     *
     * <p>用 {@link Duration#getSeconds()} 取精确秒数再做向下取整除法，而不是用 {@code toHours()}：
     * 后者对负时长按「向零截断」处理，基准时刻之前半小时会被算成第 0 期，
     * 导致跨过基准时刻的那一次重置被漏判。</p>
     *
     * @param time 采样时刻
     * @param intervalHours 重置周期（小时）
     * @return 周期序号（可为负）
     */
    private static long periodIndex(LocalDateTime time, int intervalHours) {
        long periodSeconds = intervalHours * 3600L;
        return Math.floorDiv(Duration.between(RESET_ANCHOR, time).getSeconds(), periodSeconds);
    }
}
