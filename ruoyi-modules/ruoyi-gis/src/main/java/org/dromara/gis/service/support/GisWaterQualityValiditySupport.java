package org.dromara.gis.service.support;

import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.enums.GisWaterQualityMetricEnum;
import org.dromara.gis.enums.GisWaterQualityPointKindEnum;

/**
 * 水质采样点的有效值判定。
 *
 * <p>实现《水质报警规则》§2.2（COD）与 §2.3（电导率）的有效值检查：</p>
 *
 * <table border="1">
 *   <caption>判定表</caption>
 *   <tr><th>指标</th><th>条件</th><th>分类</th></tr>
 *   <tr><td>COD</td><td>{@code x < 0}</td><td>无效，设备异常</td></tr>
 *   <tr><td>COD</td><td>{@code x >= 499}</td><td>超量程，设备异常</td></tr>
 *   <tr><td>COD</td><td>{@code 0 <= x <= 0.1}</td><td>贴底，本点不参与水质报警</td></tr>
 *   <tr><td>COD</td><td>{@code 0.1 < x < 499}</td><td>可参与判定</td></tr>
 *   <tr><td>电导率</td><td>{@code x < 0}</td><td>无效，设备异常</td></tr>
 *   <tr><td>电导率</td><td>{@code x = 0}</td><td>贴底，本点不参与水质报警</td></tr>
 *   <tr><td>电导率</td><td>{@code x > 0}</td><td>可参与判定</td></tr>
 * </table>
 *
 * @author Liu Hao
 */
public final class GisWaterQualityValiditySupport {

    private GisWaterQualityValiditySupport() {
    }

    /**
     * 按指标对采样值分类。
     *
     * @param metricCode 指标编码，只支持 COD 与 CONDUCTIVITY
     * @param value 采样值
     * @param params 算法口径参数
     * @return 分类结果；指标不受支持时返回null
     */
    public static GisWaterQualityPointKindEnum classify(String metricCode, double value,
                                                        GisWaterQualityAlgorithmParams params) {
        GisWaterQualityMetricEnum metric = GisWaterQualityMetricEnum.of(metricCode);
        if (metric == null) {
            return null;
        }
        return switch (metric) {
            case COD -> classifyCod(value, params);
            case CONDUCTIVITY -> classifyConductivity(value, params);
        };
    }

    /**
     * 按指标对采样值分类，容忍数值缺失。
     *
     * @param metricCode 指标编码
     * @param value 采样值，可为null
     * @param params 算法口径参数
     * @return 分类结果；指标不受支持或数值缺失时返回null
     */
    public static GisWaterQualityPointKindEnum classify(String metricCode, Double value,
                                                        GisWaterQualityAlgorithmParams params) {
        return value == null ? null : classify(metricCode, value.doubleValue(), params);
    }

    /**
     * 判断采样值是否判为设备异常（无效或超量程）。
     *
     * @param metricCode 指标编码
     * @param value 采样值
     * @param params 算法口径参数
     * @return true 表示应判为设备异常
     */
    public static boolean isDeviceAbnormal(String metricCode, double value,
                                          GisWaterQualityAlgorithmParams params) {
        GisWaterQualityPointKindEnum kind = classify(metricCode, value, params);
        return kind != null && kind.isDeviceAbnormal();
    }

    /**
     * 判断采样值是否可参与阈值统计与水质窗口判定。
     *
     * @param metricCode 指标编码
     * @param value 采样值
     * @param params 算法口径参数
     * @return true 表示可参与
     */
    public static boolean isParticipable(String metricCode, double value,
                                         GisWaterQualityAlgorithmParams params) {
        GisWaterQualityPointKindEnum kind = classify(metricCode, value, params);
        return kind != null && kind.participable();
    }

    /**
     * 判断采样值是否为贴底值。
     *
     * @param metricCode 指标编码
     * @param value 采样值
     * @param params 算法口径参数
     * @return true 表示贴底
     */
    public static boolean isBottom(String metricCode, double value,
                                   GisWaterQualityAlgorithmParams params) {
        return GisWaterQualityPointKindEnum.BOTTOM == classify(metricCode, value, params);
    }

    /**
     * COD 的有效值判定。
     *
     * @param value 采样值
     * @param params 算法口径参数
     * @return 分类结果
     */
    private static GisWaterQualityPointKindEnum classifyCod(double value,
                                                            GisWaterQualityAlgorithmParams params) {
        String metricCode = GisWaterQualityMetricEnum.COD.getCode();
        if (value < 0D) {
            return GisWaterQualityPointKindEnum.INVALID;
        }
        if (value >= params.overRange(metricCode)) {
            return GisWaterQualityPointKindEnum.OVER_RANGE;
        }
        if (value <= params.bottomUpper(metricCode)) {
            return GisWaterQualityPointKindEnum.BOTTOM;
        }
        return GisWaterQualityPointKindEnum.VALID;
    }

    /**
     * 电导率的有效值判定。
     *
     * @param value 采样值
     * @param params 算法口径参数
     * @return 分类结果
     */
    private static GisWaterQualityPointKindEnum classifyConductivity(double value,
                                                                     GisWaterQualityAlgorithmParams params) {
        String metricCode = GisWaterQualityMetricEnum.CONDUCTIVITY.getCode();
        if (value < 0D) {
            return GisWaterQualityPointKindEnum.INVALID;
        }
        if (value == params.bottomValue(metricCode)) {
            return GisWaterQualityPointKindEnum.BOTTOM;
        }
        return GisWaterQualityPointKindEnum.VALID;
    }
}
