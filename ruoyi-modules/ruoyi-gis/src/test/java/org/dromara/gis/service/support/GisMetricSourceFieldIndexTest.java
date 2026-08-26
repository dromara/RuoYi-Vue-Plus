package org.dromara.gis.service.support;

import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 指标来源字段索引构建器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMetricSourceFieldIndexTest {

    @Test
    void skipsBlankSourceFields() {
        List<GisDeviceMetricConfigVo> metrics = List.of(metric(1L, "blank", "", 1), metric(2L, "ok", "FIELD", 2));
        Map<String, GisDeviceMetricConfigVo> index = GisMetricSourceFieldIndex.build(metrics, s -> s.toUpperCase(Locale.ROOT));
        assertThat(index).containsOnlyKeys("FIELD");
    }

    @Test
    void normalizesKeysByFunction() {
        List<GisDeviceMetricConfigVo> metrics = List.of(metric(1L, "low", "flow", 1), metric(2L, "up", "FLOW", 2));
        Map<String, GisDeviceMetricConfigVo> index = GisMetricSourceFieldIndex.build(metrics, s -> s.toUpperCase(Locale.ROOT));
        assertThat(index).containsOnlyKeys("FLOW");
        assertThat(index.get("FLOW").getMetricCode()).isEqualTo("low");
    }

    @Test
    void prefersLowerDisplayOrder() {
        List<GisDeviceMetricConfigVo> metrics = List.of(metric(10L, "later", "BAT", 2), metric(20L, "first", "BAT", 1));
        Map<String, GisDeviceMetricConfigVo> index = GisMetricSourceFieldIndex.build(metrics, s -> s.toUpperCase(Locale.ROOT));
        assertThat(index.get("BAT").getMetricCode()).isEqualTo("first");
    }

    @Test
    void breaksTiesByMetricConfigId() {
        List<GisDeviceMetricConfigVo> metrics = List.of(metric(30L, "id30", "BAT", 1), metric(20L, "id20", "BAT", 1));
        Map<String, GisDeviceMetricConfigVo> index = GisMetricSourceFieldIndex.build(metrics, s -> s.toUpperCase(Locale.ROOT));
        assertThat(index.get("BAT").getMetricCode()).isEqualTo("id20");
    }

    @Test
    void putsNullDisplayOrderLast() {
        List<GisDeviceMetricConfigVo> metrics = List.of(metric(10L, "ordered", "BAT", 5), metric(20L, "nullOrder", "BAT", null));
        Map<String, GisDeviceMetricConfigVo> index = GisMetricSourceFieldIndex.build(metrics, s -> s.toUpperCase(Locale.ROOT));
        assertThat(index.get("BAT").getMetricCode()).isEqualTo("ordered");
    }

    @Test
    void returnsEmptyForNullList() {
        assertThat(GisMetricSourceFieldIndex.build(null, s -> s)).isEmpty();
        assertThat(GisMetricSourceFieldIndex.build(List.of(), s -> s)).isEmpty();
    }

    private static GisDeviceMetricConfigVo metric(Long id, String code, String sourceField, Integer displayOrder) {
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setMetricConfigId(id);
        metric.setMetricCode(code);
        metric.setSourceField(sourceField);
        metric.setDisplayOrder(displayOrder);
        return metric;
    }
}
