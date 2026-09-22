package org.dromara.gis.control;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * GIS设备控制动作参数校验测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisDeviceControlActionParameterValidatorTest {

    private final GisDeviceControlActionParameterValidator validator =
        new GisDeviceControlActionParameterValidator(JsonMapper.builder().build());

    @Test
    void rejectsMissingRequiredParameter() {
        GisDeviceControlActionVo action = action("{\"type\":\"object\",\"required\":[\"level\"]}");

        assertThatThrownBy(() -> validator.validate(action, "{}"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("level");
    }

    @Test
    void rejectsUnknownParameterWhenSchemaDisallowsAdditionalProperties() {
        GisDeviceControlActionVo action = action("{\"type\":\"object\",\"properties\":{\"level\":{\"type\":\"number\"}},\"additionalProperties\":false}");

        assertThatThrownBy(() -> validator.validate(action, "{\"unexpected\":1}"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("unexpected");
    }

    @Test
    void acceptsValidJsonAndNoSchema() {
        assertThatCode(() -> validator.validate(action(null), "{\"level\":1}"))
            .doesNotThrowAnyException();
    }

    @Test
    void rejectsNumberBelowMinimum() {
        GisDeviceControlActionVo action = action("{\"type\":\"object\",\"properties\":{"
            + "\"delayed_pump_stop_time\":{\"type\":\"integer\",\"minimum\":0,\"maximum\":120}}}");

        assertThatThrownBy(() -> validator.validate(action, "{\"delayed_pump_stop_time\":-1}"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("delayed_pump_stop_time");
    }

    @Test
    void rejectsNumberAboveMaximum() {
        GisDeviceControlActionVo action = action("{\"type\":\"object\",\"properties\":{"
            + "\"delayed_pump_stop_time\":{\"type\":\"integer\",\"minimum\":0,\"maximum\":120}}}");

        assertThatThrownBy(() -> validator.validate(action, "{\"delayed_pump_stop_time\":121}"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("delayed_pump_stop_time");
    }

    @Test
    void rejectsWrongDeclaredType() {
        GisDeviceControlActionVo action = action(
            "{\"type\":\"object\",\"properties\":{\"count\":{\"type\":\"integer\"}}}");

        assertThatThrownBy(() -> validator.validate(action, "{\"count\":\"5\"}"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("count");
    }

    @Test
    void rejectsNonIntegralValueForIntegerType() {
        GisDeviceControlActionVo action = action(
            "{\"type\":\"object\",\"properties\":{\"count\":{\"type\":\"integer\"}}}");

        assertThatThrownBy(() -> validator.validate(action, "{\"count\":5.5}"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("count");
    }

    @Test
    void acceptsValueWithinDeclaredRange() {
        GisDeviceControlActionVo action = action("{\"type\":\"object\","
            + "\"required\":[\"delayed_pump_stop_time\"],"
            + "\"properties\":{\"delayed_pump_stop_time\":{\"type\":\"integer\","
            + "\"minimum\":0,\"maximum\":120}},\"additionalProperties\":false}");

        assertThatCode(() -> validator.validate(action, "{\"delayed_pump_stop_time\":5}"))
            .doesNotThrowAnyException();
    }

    @Test
    void ignoresUnsupportedSchemaKeywords() {
        GisDeviceControlActionVo action = action(
            "{\"type\":\"object\",\"properties\":{\"name\":"
                + "{\"type\":\"string\",\"pattern\":\"^[0-9]+$\",\"enum\":[\"a\",\"b\"]}}}");

        assertThatCode(() -> validator.validate(action, "{\"name\":\"zzz\"}"))
            .doesNotThrowAnyException();
    }

    @Test
    void acceptsBooleanAndStringTypes() {
        GisDeviceControlActionVo action = action("{\"type\":\"object\",\"properties\":{"
            + "\"enabled\":{\"type\":\"boolean\"},\"label\":{\"type\":\"string\"}}}");

        assertThatCode(() -> validator.validate(action, "{\"enabled\":true,\"label\":\"ok\"}"))
            .doesNotThrowAnyException();
    }

    private GisDeviceControlActionVo action(String schema) {
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("CUSTOM_ACTION");
        action.setParameterSchema(schema);
        return action;
    }
}
