package org.dromara.gis.service.support;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GIS预警内容模板渲染器。
 *
 * @author Liu Hao
 */
@Component
public class GisWarningContentTemplateRenderer {

    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{([A-Za-z][A-Za-z0-9_]*)}");

    /**
     * 渲染预警内容模板。
     *
     * @param template 模板
     * @param variables 变量
     * @return 渲染后的内容
     */
    public String render(String template, Map<String, ?> variables) {
        if (template == null || template.isBlank()) {
            return "";
        }
        Matcher matcher = VARIABLE_PATTERN.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            Object value = variables == null ? null : variables.get(matcher.group(1));
            matcher.appendReplacement(result, Matcher.quoteReplacement(value == null ? "" : String.valueOf(value)));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
