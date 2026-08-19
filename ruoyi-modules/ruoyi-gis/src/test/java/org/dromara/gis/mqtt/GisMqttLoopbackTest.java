package org.dromara.gis.mqtt;

import org.dromara.gis.mqtt.simulator.GisMqttDeviceSimulator;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS MQTT设备接入回环验收测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMqttLoopbackTest {
    @Test
    void simulatesTwoVendorsAnd200DevicesWithObservableLifecycleCounters() {
        GisMqttDeviceSimulator simulator = GisMqttDeviceSimulator.create200DeviceLoopback();

        simulator.deviceCodes().parallelStream().forEach(deviceCode -> {
            String vendor = Integer.parseInt(deviceCode.substring(deviceCode.length() - 3)) % 2 == 0
                ? "factory-b" : "factory-a";
            simulator.publishTelemetry(vendor, deviceCode, "m-" + deviceCode, true);
        });
        simulator.publishTelemetry("factory-a", "device-001", "m-device-001", true);
        simulator.publishMalformedTelemetry("factory-b", "device-200");
        simulator.connect("device-001");
        simulator.disconnect("device-001");
        simulator.publishControl("device-001");
        simulator.retryControl("device-003");
        simulator.replyControl("device-001", true);
        simulator.replyControl("device-002", false);
        simulator.expireControl("device-003");

        assertThat(simulator.deviceCount()).isEqualTo(200);
        assertThat(simulator.metrics().received()).isEqualTo(202);
        assertThat(simulator.metrics().parsed()).isEqualTo(200);
        assertThat(simulator.metrics().duplicates()).isEqualTo(1);
        assertThat(simulator.metrics().rejected()).isEqualTo(1);
        assertThat(simulator.metrics().connected()).isEqualTo(1);
        assertThat(simulator.metrics().disconnected()).isEqualTo(1);
        assertThat(simulator.metrics().published()).isEqualTo(1);
        assertThat(simulator.metrics().replied()).isEqualTo(2);
        assertThat(simulator.metrics().retried()).isEqualTo(1);
        assertThat(simulator.metrics().timedOut()).isEqualTo(1);
        assertThat(simulator.observedTopics()).anyMatch(topic -> topic.startsWith("factory-a/") && topic.endsWith("/telemetry"));
        assertThat(simulator.observedTopics()).anyMatch(topic -> topic.startsWith("factory-b/") && topic.endsWith("/data"));
        assertThat(simulator.normalLogs()).allMatch(log -> !log.contains("pressure"));
    }
}
