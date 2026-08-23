package org.dromara.gis.mqtt.router;

import org.dromara.gis.mqtt.model.GisMqttDeviceContext;

import java.util.ArrayList;
import java.util.List;

/**
 * 按Topic模板匹配设备和消息类型，支持{deviceCode}、+和#。
 *
 * @author Liu Hao
 */
public final class GisMqttTopicMatcher {

    private final List<Rule> rules;

    /**
     * 创建Topic匹配器。
     *
     * @param rules Topic匹配规则，按优先级顺序传入
     */
    public GisMqttTopicMatcher(List<Rule> rules) {
        this.rules = rules == null ? List.of() : rules.stream().map(Rule::validated).toList();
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
            List<String> expected = rule.segments();
            if (actual.length < expected.size() - (rule.multiLevelWildcard() ? 1 : 0)
                || (!rule.multiLevelWildcard() && actual.length != expected.size())) {
                continue;
            }
            String deviceCode = null;
            boolean matched = true;
            for (int i = 0; i < expected.size(); i++) {
                String segment = expected.get(i);
                if ("#".equals(segment)) {
                    break;
                }
                if (i >= actual.length) {
                    matched = false;
                    break;
                }
                if ("+".equals(segment)) {
                    continue;
                }
                if (segment.startsWith("{") && segment.endsWith("}")) {
                    if ("deviceCode".equals(segment.substring(1, segment.length() - 1))) {
                        deviceCode = actual[i];
                    } else {
                        matched = false;
                        break;
                    }
                    continue;
                }
                if (!segment.equals(actual[i])) {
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
     * @param segments 已编译的Topic层级
     * @param multiLevelWildcard 是否以多级通配符结尾
     */
    public record Rule(String template, String messageType, String adapterCode, List<String> segments,
                       boolean multiLevelWildcard) {
        public Rule(String template, String messageType, String adapterCode) {
            this(template, messageType, adapterCode, List.of(), false);
        }

        private Rule validated() {
            if (template == null || template.isBlank() || messageType == null || messageType.isBlank()
                || adapterCode == null || adapterCode.isBlank()) {
                throw new IllegalArgumentException("MQTT Topic规则不能为空");
            }
            String[] parts = template.split("/", -1);
            List<String> compiled = new ArrayList<>(List.of(parts));
            for (int i = 0; i < compiled.size(); i++) {
                String part = compiled.get(i);
                if ("#".equals(part) && i != compiled.size() - 1) {
                    throw new IllegalArgumentException("MQTT多级通配符#必须位于末尾");
                }
                if (part.contains("#") && !"#".equals(part)) {
                    throw new IllegalArgumentException("MQTT多级通配符#必须独占Topic层级");
                }
                if (part.contains("+") && !"+".equals(part)) {
                    throw new IllegalArgumentException("MQTT单级通配符+必须独占Topic层级");
                }
                if (part.startsWith("{") || part.endsWith("}")) {
                    if (!"{deviceCode}".equals(part)) {
                        throw new IllegalArgumentException("MQTT Topic占位符仅支持{deviceCode}");
                    }
                }
            }
            return new Rule(template, messageType, adapterCode, List.copyOf(compiled),
                "#".equals(compiled.get(compiled.size() - 1)));
        }
    }
}
