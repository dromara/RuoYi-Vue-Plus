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
        if (properties != null && properties.isObject()) {
            for (String field : params.propertyNames()) {
                JsonNode fieldSchema = properties.get(field);
                if (fieldSchema != null && fieldSchema.isObject()) {
                    validateField(field, params.get(field), fieldSchema);
                }
            }
        }
    }

    /**
     * 校验单个动作参数的类型与数值区间。
     *
     * <p>仅实现{@code type}与{@code minimum}/{@code maximum}两个关键字，其余未声明的关键字一律忽略，
     * 保持既有轻量校验的边界，避免把运维的冗余配置变成故障。</p>
     *
     * @param field 参数名
     * @param value 参数值
     * @param fieldSchema 参数Schema
     */
    private void validateField(String field, JsonNode value, JsonNode fieldSchema) {
        JsonNode typeNode = fieldSchema.get("type");
        if (typeNode != null && typeNode.isString()) {
            String type = typeNode.asString();
            if (!matchesType(type, value)) {
                throw new ServiceException("控制动作参数类型不匹配: " + field + "，期望" + type);
            }
        }
        if (value != null && value.isNumber()) {
            JsonNode minimum = fieldSchema.get("minimum");
            if (minimum != null && minimum.isNumber() && value.decimalValue().compareTo(minimum.decimalValue()) < 0) {
                throw new ServiceException("控制动作参数小于允许的最小值: " + field);
            }
            JsonNode maximum = fieldSchema.get("maximum");
            if (maximum != null && maximum.isNumber() && value.decimalValue().compareTo(maximum.decimalValue()) > 0) {
                throw new ServiceException("控制动作参数大于允许的最大值: " + field);
            }
        }
    }

    /**
     * 判断参数值是否满足声明的JSON类型。
     *
     * @param type JSON类型名称
     * @param value 参数值
     * @return 匹配返回true，未实现的类型一律放过
     */
    private boolean matchesType(String type, JsonNode value) {
        if (value == null || value.isNull()) {
            return true;
        }
        return switch (type) {
            case "string" -> value.isString();
            case "integer" -> value.isIntegralNumber();
            case "number" -> value.isNumber();
            case "boolean" -> value.isBoolean();
            case "object" -> value.isObject();
            case "array" -> value.isArray();
            default -> true;
        };
    }
}
