package org.dromara.gis.mqtt.observability;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS MQTT运行计数器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMqttMetricsTest {
    @Test
    void exposesAllAcceptanceCountersWithoutPayloadDimensions() {
        GisMqttMetrics metrics = new GisMqttMetrics();

        metrics.received();
        metrics.parsed();
        metrics.rejected();
        metrics.duplicate();
        metrics.published();
        metrics.replied();
        metrics.retried();
        metrics.timedOut();

        assertThat(metrics.snapshot()).containsExactlyEntriesOf(java.util.Map.of(
            "received", 1L,
            "parsed", 1L,
            "rejected", 1L,
            "duplicate", 1L,
            "published", 1L,
            "replied", 1L,
            "retried", 1L,
            "timedOut", 1L
        ));
    }
}
