package org.dromara.gis;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import org.dromara.gis.constant.GisCacheNames;
import org.dromara.gis.domain.vo.GisDashboardChartItemVo;
import org.dromara.gis.service.cache.GisCacheListValue;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.DefaultTyping;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS缓存策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisCachePolicyTest {

    @Test
    void gisCacheNamesDeclareExpectedTtlAndCapacity() {
        assertThat(GisCacheNames.GIS_DEVICE_ACCESS_CONFIG).isEqualTo("gis:device_access_config#30m#10m#200");
        assertThat(GisCacheNames.GIS_DEVICE_METRIC_CONFIG).isEqualTo("gis:device_metric_config_v2#30m#10m#1000");
        assertThat(GisCacheNames.GIS_WARNING_RULE).isEqualTo("gis:warning_rule_v2#10m#5m#1000");
        assertThat(GisCacheNames.GIS_MQTT_TOPIC_RULE).isEqualTo("gis:mqtt_topic_rule_v1#10m#0#100#1");
        assertThat(GisCacheNames.GIS_LAYER_BASE).isEqualTo("gis:layer_base_v2#10m#5m#100");
        assertThat(GisCacheNames.GIS_DASHBOARD_SHORT).isEqualTo("gis:dashboard_short_v2#30s#0#500#0");
        assertThat(GisCacheNames.GIS_MAP_NEARBY_CANDIDATE).isEqualTo("gis:map_nearby_candidate_v2#2m#0#500#0");
    }

    @Test
    void dashboardCacheUsesShortTtlAndDisablesLocalCache() throws IOException {
        assertThat(GisCacheNames.GIS_DASHBOARD_SHORT).contains("#30s").contains("#0#");

        String source = Files.readString(Path.of("src/main/java/org/dromara/gis/service/cache/GisDashboardCacheService.java"));

        assertThat(source).contains("GisCacheNames.GIS_DASHBOARD_SHORT");
        assertThat(source).contains("@Cacheable");
        assertThat(source).contains("GisCacheListValue");
    }

    @Test
    void dashboardListCacheWrapperCanDeserializeAsObject() throws IOException {
        ObjectMapper mapper = redisObjectMapper();
        GisDashboardChartItemVo item = new GisDashboardChartItemVo();
        item.setCode("DEVICE_TOTAL");
        item.setName("监测设备");
        item.setValue(1D);
        item.setUnit("台");
        GisCacheListValue<GisDashboardChartItemVo> cache = GisCacheListValue.of(List.of(item));

        String json = mapper.writeValueAsString(cache);
        Object decoded = mapper.readValue(json, Object.class);

        assertThat(decoded).isInstanceOf(GisCacheListValue.class);
        GisCacheListValue<?> decodedCache = (GisCacheListValue<?>) decoded;
        assertThat(decodedCache.getItems())
            .singleElement()
            .satisfies(chartItem -> {
                assertThat(chartItem).isInstanceOf(GisDashboardChartItemVo.class);
                GisDashboardChartItemVo decodedItem = (GisDashboardChartItemVo) chartItem;
                assertThat(decodedItem.getCode()).isEqualTo("DEVICE_TOTAL");
                assertThat(decodedItem.getName()).isEqualTo("监测设备");
                assertThat(decodedItem.getValue()).isEqualTo(1D);
            });
    }

    @Test
    void queryPageListMethodsDoNotUseCacheable() throws IOException {
        Path serviceRoot = Path.of("src/main/java/org/dromara/gis/service/impl");
        try (var files = Files.walk(serviceRoot)) {
            List<String> queryPageListBlocks = files
                .filter(path -> path.toString().endsWith(".java"))
                .map(this::readSource)
                .flatMap(source -> source.lines()
                    .filter(line -> line.contains("@Cacheable") || line.contains("queryPageList"))
                )
                .toList();

            assertThat(queryPageListBlocks).noneMatch(line -> line.contains("@Cacheable") && line.contains("queryPageList"));
        }
    }

    private String readSource(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private ObjectMapper redisObjectMapper() {
        return JsonMapper.builder()
            .changeDefaultVisibility(visibilityChecker -> visibilityChecker
                .withVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY))
            .activateDefaultTyping(BasicPolymorphicTypeValidator.builder()
                .allowIfSubType((ctxt, clazz) -> true)
                .build(), DefaultTyping.NON_FINAL)
            .build();
    }
}
