package org.dromara.gis;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import org.dromara.gis.constant.GisCacheNames;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
        assertThat(GisCacheNames.GIS_WATER_QUALITY_PARAM).isEqualTo("gis:water_quality_warning_param_v3#30m#10m#100");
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

    /**
     * 算法参数缓存值必须能被反序列化回原类型。
     *
     * <p>这是「final 类不能作为缓存根值」这条约束的具体回归用例：{@code GisWaterQualityAlgorithmParams}
     * 曾是 {@code final class}，写进 Redis 的值不带类型信息，读的时候按 {@code Object} 反序列化
     * 又强制要求类型信息，于是每读必炸——阈值重算与报警评估全线失败。</p>
     */
    @Test
    void waterQualityParamsCacheValueCanDeserializeAsObject() {
        ObjectMapper mapper = redisObjectMapper();
        Map<String, Double> stored = new LinkedHashMap<>();
        stored.put(GisWaterQualityAlgorithmParams.KEY_MODE_WINDOW_RATIO, 0.9D);
        GisWaterQualityAlgorithmParams params = GisWaterQualityAlgorithmParams.of(stored);

        Object decoded = mapper.readValue(mapper.writeValueAsString(params), Object.class);

        assertThat(decoded).isInstanceOf(GisWaterQualityAlgorithmParams.class);
        GisWaterQualityAlgorithmParams decodedParams = (GisWaterQualityAlgorithmParams) decoded;
        assertThat(decodedParams.modeWindowRatio()).isEqualTo(0.9D);
        assertThat(decodedParams.madToSigma()).isEqualTo(1.4826D);
    }

    /**
     * 被 {@code @Cacheable} 缓存的返回值不能是 final 类或 record。
     *
     * <p>原因见 {@link #waterQualityParamsCacheValueCanDeserializeAsObject()}：Redisson 的
     * {@code TypedJsonJackson3Codec} 在 {@code DefaultTyping.NON_FINAL} 下不给 final 类写类型信息，
     * 而读取端固定按 {@code Object} 反序列化并要求类型信息，两端不对称。</p>
     *
     * <p>标量（{@code String} 等）不受影响，Jackson 对 JSON 标量既不会写也不会要求类型信息，
     * 所以本用例只拦「仓库内声明的 final 类与 record」；集合返回一律走
     * {@link GisCacheListValue} 包装（见本类其它用例）。</p>
     */
    @Test
    void cacheableReturnTypesAreNeverFinalOrRecord() throws IOException {
        Map<String, String> uncacheable = uncacheableTypeDeclarations();
        List<String> violations = new ArrayList<>();
        try (var files = Files.walk(Path.of("src/main/java"))) {
            for (Path path : files.filter(file -> file.toString().endsWith(".java")).toList()) {
                List<String> lines = Files.readAllLines(path);
                for (int index = 0; index < lines.size(); index++) {
                    if (!lines.get(index).contains("@Cacheable")) {
                        continue;
                    }
                    String returnType = cachedReturnType(lines, index);
                    String declaration = returnType == null ? null : uncacheable.get(returnType);
                    if (declaration != null) {
                        violations.add(path.getFileName() + " 的 @Cacheable 返回 " + returnType + "（" + declaration + "）");
                    }
                }
            }
        }
        assertThat(violations)
            .as("缓存根值若是 final 类/record，写入后无法读回（缺 As.WRAPPER_ARRAY 类型信息）")
            .isEmpty();
    }

    /**
     * 取 {@code @Cacheable} 之后第一个方法签名的返回类型简单名。
     *
     * @param lines           源文件行
     * @param cacheableIndex  {@code @Cacheable} 所在行号
     * @return 返回类型简单名；找不到时返回null
     */
    private String cachedReturnType(List<String> lines, int cacheableIndex) {
        Pattern signature = Pattern.compile(
            "^\\s*(?:public|protected|private)?\\s*([A-Za-z_$][\\w.$]*)\\s*(?:<[^()]*>)?\\s+\\w+\\s*\\(");
        int end = Math.min(lines.size(), cacheableIndex + 10);
        for (int index = cacheableIndex + 1; index < end; index++) {
            String line = lines.get(index);
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("*") || trimmed.startsWith("@")) {
                continue;
            }
            Matcher matcher = signature.matcher(line);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        return null;
    }

    /**
     * 收集仓库内被声明为 final 类或 record 的类型。
     *
     * @return 类型简单名到声明摘要的映射
     */
    private Map<String, String> uncacheableTypeDeclarations() throws IOException {
        Pattern declaration = Pattern.compile(
            "^\\s*(?:public\\s+)?(?:(final|abstract|sealed)\\s+)?(class|record|enum|interface)\\s+(\\w+)");
        Map<String, String> result = new LinkedHashMap<>();
        try (var files = Files.walk(Path.of("src/main/java"))) {
            for (Path path : files.filter(file -> file.toString().endsWith(".java")).toList()) {
                for (String line : Files.readAllLines(path)) {
                    Matcher matcher = declaration.matcher(line);
                    if (!matcher.find()) {
                        continue;
                    }
                    boolean isFinalClass = "final".equals(matcher.group(1)) && "class".equals(matcher.group(2));
                    if (isFinalClass || "record".equals(matcher.group(2))) {
                        result.put(matcher.group(3), matcher.group(1) + " " + matcher.group(2));
                    }
                }
            }
        }
        return result;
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
