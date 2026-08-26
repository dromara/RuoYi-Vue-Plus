package org.dromara.gis.service.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS监测数据时间粒度聚合辅助类测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisMonitorDataTimeAggregationSupportTest {

    /**
     * 数值型指标值规整为最多两位小数并去掉无意义尾随零。
     */
    @Test
    void formatMetricValueRoundsNumericValuesToTwoDecimals() {
        assertThat(GisMonitorDataTimeAggregationSupport.formatMetricValue("7")).isEqualTo("7");
        assertThat(GisMonitorDataTimeAggregationSupport.formatMetricValue("7.1")).isEqualTo("7.1");
        assertThat(GisMonitorDataTimeAggregationSupport.formatMetricValue("7.126")).isEqualTo("7.13");
        assertThat(GisMonitorDataTimeAggregationSupport.formatMetricValue("7.125")).isEqualTo("7.13");
        assertThat(GisMonitorDataTimeAggregationSupport.formatMetricValue("7.00")).isEqualTo("7");
        assertThat(GisMonitorDataTimeAggregationSupport.formatMetricValue("-1.235")).isEqualTo("-1.24");
        assertThat(GisMonitorDataTimeAggregationSupport.formatMetricValue(" 8.0625 ")).isEqualTo("8.06");
    }

    /**
     * 空值和非法数值原样返回，不参与规整。
     */
    @Test
    void formatMetricValueKeepsBlankAndNonNumericValuesUnchanged() {
        assertThat(GisMonitorDataTimeAggregationSupport.formatMetricValue(null)).isNull();
        assertThat(GisMonitorDataTimeAggregationSupport.formatMetricValue("")).isEmpty();
        assertThat(GisMonitorDataTimeAggregationSupport.formatMetricValue("正常")).isEqualTo("正常");
        assertThat(GisMonitorDataTimeAggregationSupport.formatMetricValue("<10")).isEqualTo("<10");
    }
}
