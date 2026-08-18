package org.dromara.gis.mqtt.router;

import org.dromara.gis.mqtt.model.GisMqttDeviceContext;

import java.util.List;

/** 按Topic模板匹配设备和消息类型，支持{deviceCode}、+和#。 */
public final class GisMqttTopicMatcher {

    private final List<Rule> rules;

    /**
     * 创建Topic匹配器。
     *
     * @param rules Topic匹配规则，按优先级顺序传入
     */
    public GisMqttTopicMatcher(List<Rule> rules) {
        this.rules = rules == null ? List.of() : List.copyOf(rules);
    }

    /**
     * 匹配消息Topic并提取设备上下文。
     *
     * @param topic MQTT Topic
     * @return 匹配结果，未匹配时返回null
     */
    public GisMqttDeviceContext match(String topic) {
        if (topic == null) {
            return null;
        }
        for (Rule rule : rules) {
            String[] actual = topic.split("/", -1);
            String[] expected = rule.template().split("/", -1);
            if (actual.length != expected.length && (expected.length == 0 || !"#".equals(expected[expected.length - 1]))) {
                continue;
            }
            String deviceCode = null;
            boolean matched = true;
            for (int i = 0; i < expected.length; i++) {
                if ("#".equals(expected[i])) {
                    break;
                }
                if (i >= actual.length) {
                    matched = false;
                    break;
                }
                if ("+".equals(expected[i])) {
                    continue;
                }
                if (expected[i].startsWith("{") && expected[i].endsWith("}")) {
                    if ("deviceCode".equals(expected[i].substring(1, expected[i].length() - 1))) {
                        deviceCode = actual[i];
                    }
                    continue;
                }
                if (!expected[i].equals(actual[i])) {
                    matched = false;
                    break;
                }
            }
            if (matched) {
                return new GisMqttDeviceContext(deviceCode, rule.messageType(), rule.adapterCode(), topic);
            }
        }
        return null;
    }

    /**
     * Topic匹配规则。
     *
     * @param template Topic模板
     * @param messageType 消息类型
     * @param adapterCode 协议适配器编码
     */
    public record Rule(String template, String messageType, String adapterCode) {
    }
}
