package org.dromara.gis.control;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashSet;
import java.util.Set;

/**
 * GIS设备控制动作参数校验器。
 *
 * @author Liu Hao
 */
@Component
@RequiredArgsConstructor
public class GisDeviceControlActionParameterValidator {

    private final JsonMapper jsonMapper;

    /**
     * 校验动作参数。
     *
     * @param action 动作配置
     * @param actionParams 动作参数JSON
     */
    public void validate(GisDeviceControlActionVo action, String actionParams) {
        if (action == null || StringUtils.isBlank(action.getParameterSchema())) {
            return;
        }
        final JsonNode schema;
        final JsonNode params;
        try {
            schema = jsonMapper.readTree(action.getParameterSchema());
            params = jsonMapper.readTree(StringUtils.isBlank(actionParams) ? "{}" : actionParams);
        } catch (RuntimeException ex) {
            throw new ServiceException("控制动作参数必须是合法JSON", ex);
        }
        if (params == null || !params.isObject()) {
            throw new ServiceException("控制动作参数必须是JSON对象");
        }
        if (schema == null || !schema.isObject()) {
            throw new ServiceException("控制动作参数Schema配置不合法");
        }
        JsonNode type = schema.get("type");
        if (type != null && type.isString() && "object".equals(type.asString()) && !params.isObject()) {
            throw new ServiceException("控制动作参数类型不合法");
        }
        JsonNode required = schema.get("required");
        if (required != null && required.isArray()) {
            for (JsonNode item : required) {
                if (item.isString() && !params.has(item.asString())) {
                    throw new ServiceException("控制动作参数缺少必填字段: " + item.asString());
                }
            }
        }
        JsonNode properties = schema.get("properties");
        JsonNode additionalProperties = schema.get("additionalProperties");
        if (additionalProperties != null && additionalProperties.isBoolean() && !additionalProperties.asBoolean()
            && properties != null && properties.isObject()) {
            Set<String> allowed = new HashSet<>();
            allowed.addAll(properties.propertyNames());
            for (String field : params.propertyNames()) {
                if (!allowed.contains(field)) {
                    throw new ServiceException("控制动作参数包含未配置字段: " + field);
                }
            }
        }
    }
}
