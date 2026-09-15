package org.dromara.gis.service.support;

import org.dromara.gis.enums.GisWaterQualityPointKindEnum;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水质采样点有效值判定测试。
 *
 * <p>覆盖《水质报警规则》§2.2（COD）与 §2.3（电导率）的边界值。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityValiditySupportTest {
    /** 出厂默认口径参数（本次断言的是默认值下的行为）。 */
    private static final GisWaterQualityAlgorithmParams PARAMS =
        GisWaterQualityAlgorithmParams.defaults();

    /**
     * COD 的负数判为无效并判设备异常。
     */
    @Test
    void codNegativeIsInvalid() {
        assertThat(GisWaterQualityValiditySupport.classify("COD", -1D, PARAMS)).isEqualTo(GisWaterQualityPointKindEnum.INVALID);
        assertThat(GisWaterQualityValiditySupport.isDeviceAbnormal("COD", -0.01D, PARAMS)).isTrue();
    }

    /**
     * COD 大于等于 499 判为超量程并判设备异常。
     */
    @Test
    void codOverRangeIsDeviceAbnormal() {
        assertThat(GisWaterQualityValiditySupport.classify("COD", 499D, PARAMS)).isEqualTo(GisWaterQualityPointKindEnum.OVER_RANGE);
        assertThat(GisWaterQualityValiditySupport.classify("COD", 500D, PARAMS)).isEqualTo(GisWaterQualityPointKindEnum.OVER_RANGE);
        assertThat(GisWaterQualityValiditySupport.isDeviceAbnormal("COD", 499D, PARAMS)).isTrue();
        assertThat(GisWaterQualityValiditySupport.classify("COD", 498.9D, PARAMS)).isEqualTo(GisWaterQualityPointKindEnum.VALID);
    }

    /**
     * COD 小于等于 0.1 判为贴底，本点不参与水质报警。
     */
    @Test
    void codBottomBoundaryIsInclusive() {
        assertThat(GisWaterQualityValiditySupport.classify("COD", 0D, PARAMS)).isEqualTo(GisWaterQualityPointKindEnum.BOTTOM);
        assertThat(GisWaterQualityValiditySupport.classify("COD", 0.1D, PARAMS)).isEqualTo(GisWaterQualityPointKindEnum.BOTTOM);
        assertThat(GisWaterQualityValiditySupport.classify("COD", 0.10001D, PARAMS)).isEqualTo(GisWaterQualityPointKindEnum.VALID);
        assertThat(GisWaterQualityValiditySupport.isBottom("COD", 0.1D, PARAMS)).isTrue();
        assertThat(GisWaterQualityValiditySupport.isParticipable("COD", 0.1D, PARAMS)).isFalse();
    }

    /**
     * 电导率等于 0 判为贴底、大于 0 可参与。
     */
    @Test
    void conductivityBottomIsZeroOnly() {
        assertThat(GisWaterQualityValiditySupport.classify("CONDUCTIVITY", 0D, PARAMS))
            .isEqualTo(GisWaterQualityPointKindEnum.BOTTOM);
        assertThat(GisWaterQualityValiditySupport.classify("CONDUCTIVITY", -0.5D, PARAMS))
            .isEqualTo(GisWaterQualityPointKindEnum.INVALID);
        assertThat(GisWaterQualityValiditySupport.classify("CONDUCTIVITY", 0.001D, PARAMS))
            .isEqualTo(GisWaterQualityPointKindEnum.VALID);
        assertThat(GisWaterQualityValiditySupport.classify("CONDUCTIVITY", 4031D, PARAMS))
            .isEqualTo(GisWaterQualityPointKindEnum.VALID);
    }

    /**
     * 不受支持的指标返回null，避免误判为可参与。
     */
    @Test
    void unsupportedMetricReturnsNull() {
        assertThat(GisWaterQualityValiditySupport.classify("PH", 7D, PARAMS)).isNull();
        assertThat(GisWaterQualityValiditySupport.classify(null, 7D, PARAMS)).isNull();
        assertThat(GisWaterQualityValiditySupport.isParticipable("PH", 7D, PARAMS)).isFalse();
        assertThat(GisWaterQualityValiditySupport.isDeviceAbnormal("PH", 7D, PARAMS)).isFalse();
    }

    /**
     * 数值缺失时返回null而非判为设备异常。
     */
    @Test
    void nullValueReturnsNull() {
        assertThat(GisWaterQualityValiditySupport.classify("COD", (Double) null, PARAMS)).isNull();
        assertThat(GisWaterQualityValiditySupport.classify("COD", 12D, PARAMS)).isEqualTo(GisWaterQualityPointKindEnum.VALID);
    }

    /**
     * 贴底不单独判设备异常（仅表示不参与水质报警）。
     */
    @Test
    void bottomIsNotDeviceAbnormalByItself() {
        assertThat(GisWaterQualityValiditySupport.isDeviceAbnormal("COD", 0D, PARAMS)).isFalse();
        assertThat(GisWaterQualityValiditySupport.isDeviceAbnormal("CONDUCTIVITY", 0D, PARAMS)).isFalse();
    }
}
