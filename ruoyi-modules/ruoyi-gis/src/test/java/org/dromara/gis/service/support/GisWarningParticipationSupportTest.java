package org.dromara.gis.service.support;

import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 指标参与预警判定测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningParticipationSupportTest {

    /**
     * 指标配置缺失时按参与预警处理。
     */
    @Test
    void missingConfigParticipatesInWarning() {
        assertThat(GisWarningParticipationSupport.isEnabled(null)).isTrue();
    }

    /**
     * 启用状态参与预警。
     */
    @Test
    void enabledStatusParticipatesInWarning() {
        assertThat(GisWarningParticipationSupport.isEnabled(config("0"))).isTrue();
    }

    /**
     * 禁用状态不参与预警。
     */
    @Test
    void disabledStatusSkipsWarning() {
        assertThat(GisWarningParticipationSupport.isEnabled(config("1"))).isFalse();
    }

    /**
     * 历史数据未写状态时按参与预警处理。
     */
    @Test
    void blankStatusFallsBackToParticipating() {
        assertThat(GisWarningParticipationSupport.isEnabled(config(null))).isTrue();
    }

    /**
     * 构造指标配置。
     *
     * @param warningEnabled 是否参与预警
     * @return 指标配置
     */
    private GisDeviceMetricConfigVo config(String warningEnabled) {
        GisDeviceMetricConfigVo config = new GisDeviceMetricConfigVo();
        config.setWarningEnabled(warningEnabled);
        return config;
    }
}
