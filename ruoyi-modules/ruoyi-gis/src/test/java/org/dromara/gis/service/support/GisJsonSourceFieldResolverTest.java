package org.dromara.gis.service.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * JSON报文来源字段解析器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisJsonSourceFieldResolverTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void extractsRootLevelBareField() {
        JsonNode root = mapper.valueToTree(Map.of("A_voltage", 23717));
        assertThat(GisJsonSourceFieldResolver.extract(root, "A_voltage")).isEqualTo("23717");
    }

    @Test
    void extractsNestedPathWithLeadingSlash() {
        JsonNode root = mapper.valueToTree(Map.of("values", Map.of("ph", 7.2)));
        assertThat(GisJsonSourceFieldResolver.extract(root, "/values/ph")).isEqualTo("7.2");
    }

    @Test
    void returnsNullForBlankSourceField() {
        JsonNode root = mapper.valueToTree(Map.of("A", 1));
        assertThat(GisJsonSourceFieldResolver.extract(root, null)).isNull();
        assertThat(GisJsonSourceFieldResolver.extract(root, "")).isNull();
        assertThat(GisJsonSourceFieldResolver.extract(root, "  ")).isNull();
        assertThat(GisJsonSourceFieldResolver.extract(null, "A")).isNull();
    }

    @Test
    void returnsNullForMissingOrNullField() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("A", 1);
        payload.put("B", null);
        JsonNode root = mapper.valueToTree(payload);
        assertThat(GisJsonSourceFieldResolver.extract(root, "NOPE")).isNull();
        assertThat(GisJsonSourceFieldResolver.extract(root, "B")).isNull();
    }

    @Test
    void returnsStringForTextAndBooleanValues() {
        JsonNode root = mapper.valueToTree(Map.of("mode", "auto", "status", true));
        assertThat(GisJsonSourceFieldResolver.extract(root, "mode")).isEqualTo("auto");
        assertThat(GisJsonSourceFieldResolver.extract(root, "status")).isEqualTo("true");
    }
}
