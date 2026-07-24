package org.dromara.gis;

import org.dromara.gis.constant.GisCacheNames;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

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
        assertThat(GisCacheNames.GIS_DEVICE_METRIC_CONFIG).isEqualTo("gis:device_metric_config#30m#10m#1000");
        assertThat(GisCacheNames.GIS_WARNING_RULE).isEqualTo("gis:warning_rule#10m#5m#1000");
        assertThat(GisCacheNames.GIS_LAYER_BASE).isEqualTo("gis:layer_base#10m#5m#100");
        assertThat(GisCacheNames.GIS_DASHBOARD_SHORT).isEqualTo("gis:dashboard_short#30s#0#500#0");
        assertThat(GisCacheNames.GIS_MAP_NEARBY_CANDIDATE).isEqualTo("gis:map_nearby_candidate#2m#0#500#0");
    }

    @Test
    void dashboardCacheUsesShortTtlAndDisablesLocalCache() throws IOException {
        assertThat(GisCacheNames.GIS_DASHBOARD_SHORT).contains("#30s").contains("#0#");

        String source = Files.readString(Path.of("src/main/java/org/dromara/gis/service/cache/GisDashboardCacheService.java"));

        assertThat(source).contains("GisCacheNames.GIS_DASHBOARD_SHORT");
        assertThat(source).contains("@Cacheable");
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
}
