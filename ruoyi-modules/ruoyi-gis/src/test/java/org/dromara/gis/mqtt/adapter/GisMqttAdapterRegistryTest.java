package org.dromara.gis.mqtt.adapter;

import org.dromara.gis.domain.vo.GisMqttAdapterVo;
import org.dromara.gis.mqtt.config.GisMqttProperties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS MQTT协议适配器注册表测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMqttAdapterRegistryTest {

    private final GisMqttAdapterRegistry registry = new GisMqttAdapterRegistry(List.of(
        new GenericJsonMqttProtocolAdapter(JsonMapper.builder().build()),
        new FboxJsonMqttProtocolAdapter(JsonMapper.builder().build(), new GisMqttProperties())));

    /**
     * 列表返回全部适配器元数据并保持注册顺序。
     */
    @Test
    void listsAdapterMetadataInRegistrationOrder() {
        List<GisMqttAdapterVo> adapters = registry.list();

        assertThat(adapters).extracting(GisMqttAdapterVo::getCode)
            .containsExactly("GENERIC_JSON", "FBOX_JSON");
        assertThat(adapters).extracting(GisMqttAdapterVo::getName)
            .containsExactly("通用JSON适配器", "FBOX JSON适配器");
        assertThat(adapters).extracting(GisMqttAdapterVo::getRemark)
            .allSatisfy(remark -> assertThat(remark).isNotBlank());
    }

    /**
     * 支持按名称或编码大小写不敏感模糊过滤。
     */
    @Test
    void filtersAdaptersByNameOrCodeCaseInsensitively() {
        List<GisMqttAdapterVo> byName = registry.list("fbox", null);
        List<GisMqttAdapterVo> byCode = registry.list(null, "generic");
        List<GisMqttAdapterVo> emptyResult = registry.list("不存在", null);

        assertThat(byName).extracting(GisMqttAdapterVo::getCode).containsExactly("FBOX_JSON");
        assertThat(byCode).extracting(GisMqttAdapterVo::getCode).containsExactly("GENERIC_JSON");
        assertThat(emptyResult).isEmpty();
    }
}
