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

    private GisDeviceControlActionVo action(String schema) {
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("CUSTOM_ACTION");
        action.setParameterSchema(schema);
        return action;
    }
}
