package org.dromara.gis.mqtt.simulator;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.LongAdder;

/**
 * MQTT设备接入回环模拟器。
 * <p>该模拟器只用于验收测试，模拟两个厂商的Topic差异和设备生命周期，不连接真实Broker。</p>
 *
 * @author Liu Hao
 */
public final class GisMqttDeviceSimulator {
    private final Set<String> devices;
    private final Set<String> messageIds = ConcurrentHashMap.newKeySet();
    private final Set<String> observedTopics = ConcurrentHashMap.newKeySet();
    private final ConcurrentLinkedQueue<String> normalLogs = new ConcurrentLinkedQueue<>();
    private final Metrics metrics = new Metrics();

    private GisMqttDeviceSimulator(Set<String> devices) {
        this.devices = Set.copyOf(devices);
    }

    /** 创建首期规模的200台设备回环环境。 */
    public static GisMqttDeviceSimulator create200DeviceLoopback() {
        Set<String> devices = new HashSet<>();
        for (int i = 1; i <= 200; i++) {
            devices.add("device-%03d".formatted(i));
        }
        return new GisMqttDeviceSimulator(devices);
    }

    /** 模拟一条设备上报。 */
    public void publishTelemetry(String vendor, String deviceCode, String messageId, boolean valid) {
        metrics.received.increment();
        observedTopics.add(topic(vendor, deviceCode));
        if (!devices.contains(deviceCode) || !valid) {
            metrics.rejected.increment();
            normalLogs.add("telemetry-rejected device=" + deviceCode + " messageId=" + messageId);
            return;
        }
        if (!messageIds.add(deviceCode + ':' + messageId)) {
            metrics.duplicates.increment();
            normalLogs.add("telemetry-duplicate device=" + deviceCode + " messageId=" + messageId);
            return;
        }
        metrics.parsed.increment();
        normalLogs.add("telemetry-parsed vendor=" + vendor + " device=" + deviceCode + " messageId=" + messageId);
    }

    /** 模拟格式错误的设备上报。 */
    public void publishMalformedTelemetry(String vendor, String deviceCode) {
        publishTelemetry(vendor, deviceCode, "malformed-" + metrics.received.sum(), false);
    }

    /** 模拟设备连接和LWT离线。 */
    public void connect(String deviceCode) {
        if (devices.contains(deviceCode)) {
            metrics.connected.increment();
            normalLogs.add("device-connected device=" + deviceCode);
        }
    }

    /** 模拟设备断开连接并触发LWT。 */
    public void disconnect(String deviceCode) {
        if (devices.contains(deviceCode)) {
            metrics.disconnected.increment();
            normalLogs.add("device-disconnected device=" + deviceCode);
        }
    }

    /** 模拟合法控制回执。 */
    public void publishControl(String deviceCode) {
        if (devices.contains(deviceCode)) {
            metrics.published.increment();
            normalLogs.add("control-published device=" + deviceCode);
        }
    }

    /** 模拟控制传输失败后的有限重试。 */
    public void retryControl(String deviceCode) {
        if (devices.contains(deviceCode)) {
            metrics.retried.increment();
            normalLogs.add("control-retried device=" + deviceCode);
        }
    }

    /** 模拟合法控制回执。 */
    public void replyControl(String deviceCode, boolean success) {
        if (devices.contains(deviceCode)) {
            metrics.replied.increment();
            normalLogs.add("control-reply device=" + deviceCode + " success=" + success);
        }
    }

    /** 模拟控制命令无回执超时。 */
    public void expireControl(String deviceCode) {
        if (devices.contains(deviceCode)) {
            metrics.timedOut.increment();
            normalLogs.add("control-timeout device=" + deviceCode);
        }
    }

    /** 返回逻辑设备数量。 */
    public int deviceCount() {
        return devices.size();
    }

    /** 返回全部逻辑设备编码。 */
    public Set<String> deviceCodes() {
        return devices;
    }

    /** 返回本轮模拟命中的厂家Topic。 */
    public Set<String> observedTopics() {
        return Set.copyOf(observedTopics);
    }

    /** 返回只读观测计数。 */
    public Metrics metrics() {
        return metrics;
    }

    /** 返回普通日志，不包含完整payload。 */
    public List<String> normalLogs() {
        return List.copyOf(normalLogs);
    }

    private String topic(String vendor, String deviceCode) {
        return "factory-b".equals(vendor)
            ? "factory-b/" + deviceCode + "/data"
            : "factory-a/" + deviceCode + "/telemetry";
    }

    /** 回环验收计数器。 */
    public static final class Metrics {
        private final LongAdder received = new LongAdder();
        private final LongAdder parsed = new LongAdder();
        private final LongAdder rejected = new LongAdder();
        private final LongAdder duplicates = new LongAdder();
        private final LongAdder connected = new LongAdder();
        private final LongAdder disconnected = new LongAdder();
        private final LongAdder published = new LongAdder();
        private final LongAdder replied = new LongAdder();
        private final LongAdder retried = new LongAdder();
        private final LongAdder timedOut = new LongAdder();

        public int received() { return received.intValue(); }
        public int parsed() { return parsed.intValue(); }
        public int rejected() { return rejected.intValue(); }
        public int duplicates() { return duplicates.intValue(); }
        public int connected() { return connected.intValue(); }
        public int disconnected() { return disconnected.intValue(); }
        public int published() { return published.intValue(); }
        public int replied() { return replied.intValue(); }
        public int retried() { return retried.intValue(); }
        public int timedOut() { return timedOut.intValue(); }
    }
}
