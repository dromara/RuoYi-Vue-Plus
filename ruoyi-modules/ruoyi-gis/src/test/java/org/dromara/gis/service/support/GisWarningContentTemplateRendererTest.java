package org.dromara.gis.service.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS预警内容模板渲染测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningContentTemplateRendererTest {

    /**
     * 已知变量替换为值，缺失变量替换为空字符串。
     */
    @Test
    void renderReplacesKnownVariablesAndKeepsMissingVariablesEmpty() {
        GisWarningContentTemplateRenderer renderer = new GisWarningContentTemplateRenderer();

        String content = renderer.render(
            "{enterpriseName}-{targetName}（{targetCode}）({deviceCode})【{metricName}】于{triggerTime}数值异常，监测值：{metricValue}大于{thresholdValue}，缺失{missing}",
            Map.of(
                "enterpriseName", "和桥镇",
                "targetName", "片区5管井编号",
                "targetCode", "1WS68",
                "deviceCode", "8026030684",
                "metricName", "COD值",
                "triggerTime", "2026-07-09 10:57",
                "metricValue", "547",
                "thresholdValue", "500"
            )
        );

        assertThat(content).isEqualTo("和桥镇-片区5管井编号（1WS68）(8026030684)【COD值】于2026-07-09 10:57数值异常，监测值：547大于500，缺失");
    }
}
