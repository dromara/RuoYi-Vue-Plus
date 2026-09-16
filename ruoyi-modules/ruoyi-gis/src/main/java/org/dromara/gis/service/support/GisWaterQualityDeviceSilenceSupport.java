package org.dromara.gis.service.support;

import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.param.GisWaterQualitySamplePoint;
import org.dromara.gis.enums.GisWaterQualityPointKindEnum;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 设备异常之后的「静默窗口」推导。
 *
 * <p>《水质报警规则》原有的设备异常处置只作用于<b>点位级</b>：被判为设备异常的那一刻，
 * 该指标的阈值驱动规则不参与（见 {@link GisWaterQualityGateSupport#blockedByDeviceAbnormal}）。
 * 但现场的实际形态是「设备坏了以后连续若干个采样周期都在报脏数」，只挡单点会让紧随其后的
 * 三级、二级破阈、超阈值等一系列报警在设备尚未修好的情况下接连冒出，运维无法分辨
 * 「水质真的恶化了」还是「仪表还没好」。因此本类把处置从「一点」扩展为「一段」：
 * <b>判为设备异常的时刻起算，窗口内的数据一律视为因设备异常而无效，不参与该指标的其余报警判定。</b></p>
 *
 * <h2>四项口径（改动前必须逐条确认）</h2>
 * <ol>
 *   <li><b>触发认定按逐点判定</b>：只要设备异常判据（见
 *       {@link GisWaterQualityDeviceAbnormalSupport}）成立即进入静默，
 *       不要求 {@code DEVICE_VALUE_ABNORMAL} 这条规则处于启用状态、也不要求已经开出预警记录。
 *       否则规则一旦被停用，「坏数据照样去触发三级报警」这条漏洞会同时被打开。</li>
 *   <li><b>窗口含触发点本身</b>，长度为参数
 *       {@link GisWaterQualityAlgorithmParams#KEY_DEVICE_ABNORMAL_SILENCE_MINUTES}（默认为 30 分钟）。</li>
 *   <li><b>窗口不续期</b>：窗口生效期间即使后续的点又被判为设备异常，也<b>不</b>把锚点往后挪；
 *       但窗口到期时若该点仍被判为设备异常，则视为一次新的触发、从该点再开一个窗口。
 *       后果是「设备一直异常」仍表现为持续静默——这正是想要的；而到期时若已不满足设备异常判据
 *       （例如读数停在 {@code U_normal} 与 {@code U_abnormal} 之间），数据立刻恢复参与水质报警。</li>
 *   <li><b>提前解除</b>：窗口内出现「数值合格、未被判为设备异常、且不超过日常上界 {@code U_normal}」
 *       的点，即刻解除静默，<b>该点自身</b>及其后的数据正常参与预警。
 *       贴底、无效、超量程点不算「恢复正常」——它们的值可能天然不大于 {@code U_normal}
 *       （如 COD 贴底值 0），若按数值判定会让干涸的传感器把静默关掉，正是要防的场景。</li>
 * </ol>
 *
 * <p><b>无法取得 {@code U_normal} 时不提前解除</b>（冷启动期尚无派生阈值）：解除判据的语义是
 * 「恢复到日常上界」，没有上界就无从判定，此时静默按窗口自然到期结束，宁可保守。</p>
 *
 * <p><b>只作用于同指标</b>：设备异常判据本身是逐指标求值的（COD 坏不等于电导率也坏），
 * 因此调用方按指标分别推导。水位异常是跨指标的独立判定，不在静默范围内。</p>
 *
 * <p><b>为什么做成「先把整段序列的静默时刻算出来」而不是在逐点推进时维护一个可变窗口</b>：
 * 评估是增量的（每轮只评估游标之后的点），若状态从评估起点才开始累积，上一轮里已经发生、
 * 窗口尚未结束的设备异常就会被漏掉。一次性扫过全部已加载点可以从任意位置得到正确的窗口状态，
 * 且天然幂等——重复评估同一批点得到同一结果，不会因为重跑而多报或漏报。
 * 前提是加载范围（{@code EVALUATION_CONTEXT_MINUTES}）大于静默窗口，见
 * {@code GisWaterQualityWarningParamServiceImpl#validateCrossField} 与参数策略测试的双重守卫。</p>
 *
 * @author Liu Hao
 */
public final class GisWaterQualityDeviceSilenceSupport {

    private GisWaterQualityDeviceSilenceSupport() {
    }

    /**
     * 推导某设备某指标下「因设备异常而无效」的采样时刻集合。
     *
     * @param metricCode 指标编码
     * @param points 已去重并按采样时刻升序排列的采样点（应包含评估游标之前的上下文点）
     * @param upperAbnormal 该指标的异常上界 {@code U_abnormal}；尚无阈值时传null
     * @param upperNormal 该指标的日常上界 {@code U_normal}；尚无阈值时传null
     * @param params 算法口径参数
     * @return 静默时刻集合；窗口关闭或入参不足时为空集
     */
    public static Set<LocalDateTime> silencedTimes(String metricCode,
                                                   List<GisWaterQualitySamplePoint> points,
                                                   Double upperAbnormal,
                                                   Double upperNormal,
                                                   GisWaterQualityAlgorithmParams params) {
        if (points == null || points.isEmpty() || params == null) {
            return Set.of();
        }
        int windowMinutes = params.deviceAbnormalSilenceMinutes();
        if (windowMinutes <= 0) {
            // 参数置 0 是运维侧的逃生开关：只保留点位级的设备异常门
            return Set.of();
        }
        Set<LocalDateTime> silenced = new HashSet<>();
        LocalDateTime windowEnd = null;
        for (int index = 0; index < points.size(); index++) {
            GisWaterQualitySamplePoint point = points.get(index);
            LocalDateTime time = point.collectTime();
            if (time == null) {
                continue;
            }
            if (windowEnd != null && !time.isBefore(windowEnd)) {
                // 节点到期：先关窗口，再由下面的设备异常判据决定是否开启新窗口
                windowEnd = null;
            }
            GisWaterQualityDeviceAbnormalSupport.Result abnormal =
                GisWaterQualityDeviceAbnormalSupport.check(metricCode, points, index, upperAbnormal, params);
            if (windowEnd != null
                && isNormalReading(metricCode, point, abnormal.abnormal(), upperNormal, params)) {
                // 提前解除：本点按正常值处理，不进入静默集合
                windowEnd = null;
            }
            if (windowEnd != null) {
                silenced.add(time);
                continue;
            }
            if (abnormal.abnormal()) {
                windowEnd = time.plusMinutes(windowMinutes);
                silenced.add(time);
            }
        }
        return silenced;
    }

    /**
     * 判断某点是否构成「已恢复正常」的证据。
     *
     * <p>三个条件同时成立才算：数值合格（非贴底、非无效、非超量程）、未被判为设备异常、
     * 且数值不超过日常上界 {@code U_normal}。</p>
     *
     * @param metricCode 指标编码
     * @param point 采样点
     * @param deviceAbnormal 该点是否已被判为设备异常
     * @param upperNormal 日常上界；为null时无法判定，直接返回false
     * @param params 算法口径参数
     * @return true 表示该点证明设备读数已恢复正常
     */
    private static boolean isNormalReading(String metricCode, GisWaterQualitySamplePoint point,
                                           boolean deviceAbnormal, Double upperNormal,
                                           GisWaterQualityAlgorithmParams params) {
        if (upperNormal == null || deviceAbnormal || !point.hasValue()) {
            return false;
        }
        if (GisWaterQualityValiditySupport.classify(metricCode, point.value(), params)
            != GisWaterQualityPointKindEnum.VALID) {
            return false;
        }
        return point.value() <= upperNormal;
    }
}
