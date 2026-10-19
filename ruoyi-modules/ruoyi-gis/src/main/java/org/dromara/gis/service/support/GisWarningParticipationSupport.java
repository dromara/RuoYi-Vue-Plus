package org.dromara.gis.service.support;

import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.enums.GisCommonStatusEnum;

/**
 * 指标参与预警判定。
 *
 * <p>配置缺失时按参与预警处理：指标配置不保证覆盖设备上报的全部指标，
 * 若把「没有配置」当成「禁用」，升级后这些指标的既有预警会静默失效。</p>
 *
 * @author Liu Hao
 */
public final class GisWarningParticipationSupport {

    private GisWarningParticipationSupport() {
    }

    /**
     * 判断指标配置是否参与预警。
     *
     * @param config 指标配置，可为null
     * @return true 表示参与预警
     */
    public static boolean isEnabled(GisDeviceMetricConfigVo config) {
        return config == null
            || !GisCommonStatusEnum.DISABLED.getCode().equals(config.getWarningEnabled());
    }
}
