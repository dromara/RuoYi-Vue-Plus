package org.dromara.gis.service.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 指标值SpEL换算服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMetricValueConvertServiceTest {

    private final GisMetricValueConvertService service = new GisMetricValueConvertService();

    @Test
    void multipliesNumericValue() {
        assertThat(service.convert("23717", "value * 0.01")).isEqualTo("237.17");
    }

    @Test
    void supportsOffsetAndRegisteredFunctions() {
        assertThat(service.convert("18", "#round(value * 0.125, 1)")).isEqualTo("2.3");
        assertThat(service.convert("-3", "#abs(value)")).isEqualTo("3");
    }

    @Test
    void passesThroughBlankExpression() {
        assertThat(service.convert("123", null)).isEqualTo("123");
        assertThat(service.convert("123", "  ")).isEqualTo("123");
    }

    @Test
    void passesThroughNullResult() {
        assertThat(service.convert("123", "value > 999 ? 1 : null")).isEqualTo("123");
    }

    @Test
    void rejectsTypeReference() {
        assertThatThrownBy(() -> service.convert("1", "T(java.lang.Runtime).getRuntime()"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsConstructorAndBeanReference() {
        assertThatThrownBy(() -> service.convert("1", "new java.lang.Object()"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.convert("1", "@bean"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsArbitraryMethodChains() {
        assertThatThrownBy(() -> service.convert("1", "''.getClass().forName('java.lang.Runtime')"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void validatesExpression() {
        assertThatCode(() -> service.validate("value * 2")).doesNotThrowAnyException();
        assertThatThrownBy(() -> service.validate("value ** 2"))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
