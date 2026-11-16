package org.dromara.gis;

import org.dromara.gis.config.GisSchedulingConfig;
import org.dromara.gis.scheduler.GisDeviceHealthStatusScheduler;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS设备健康状态定时任务策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisDeviceHealthSchedulerPolicyTest {

    /**
     * GIS模块独立启用Spring定时任务。
     */
    @Test
    void gisSchedulingConfigEnablesSpringScheduling() {
        assertThat(GisSchedulingConfig.class.getAnnotation(EnableScheduling.class)).isNotNull();
    }

    /**
     * 设备健康状态定时任务默认每30秒执行一次且支持配置关闭。
     *
     * @throws NoSuchMethodException 方法不存在时抛出
     */
    @Test
    void deviceHealthSchedulerUsesConfigurableThirtySecondFixedDelay() throws NoSuchMethodException {
        Scheduled scheduled = GisDeviceHealthStatusScheduler.class
            .getDeclaredMethod("refreshDeviceHealthStatus")
            .getAnnotation(Scheduled.class);
        ConditionalOnProperty condition = GisDeviceHealthStatusScheduler.class.getAnnotation(ConditionalOnProperty.class);

        assertThat(scheduled).isNotNull();
        assertThat(scheduled.fixedDelayString()).isEqualTo("${gis.device-health-scheduler.fixed-delay:30000}");
        assertThat(scheduled.initialDelayString()).isEqualTo("${gis.device-health-scheduler.initial-delay:30000}");
        assertThat(condition).isNotNull();
        assertThat(condition.prefix()).isEqualTo("gis.device-health-scheduler");
        assertThat(condition.name()).containsExactly("enabled");
        assertThat(condition.havingValue()).isEqualTo("true");
        assertThat(condition.matchIfMissing()).isTrue();
    }

    /**
     * 视频设备在线状态任务默认每 10 分钟执行一次且支持配置关闭。
     *
     * @throws NoSuchMethodException 方法不存在时抛出
     */
    @Test
    void videoDeviceStatusSchedulerUsesConfigurableTenMinuteFixedDelay() throws NoSuchMethodException {
        Scheduled scheduled = org.dromara.gis.scheduler.GisVideoDeviceStatusScheduler.class
            .getDeclaredMethod("refreshVideoDeviceHealthStatus")
            .getAnnotation(Scheduled.class);
        ConditionalOnProperty condition = org.dromara.gis.scheduler.GisVideoDeviceStatusScheduler.class
            .getAnnotation(ConditionalOnProperty.class);

        assertThat(scheduled).isNotNull();
        assertThat(scheduled.fixedDelayString())
            .isEqualTo("${gis.video-device-status-scheduler.fixed-delay:600000}");
        assertThat(scheduled.initialDelayString())
            .isEqualTo("${gis.video-device-status-scheduler.initial-delay:60000}");
        assertThat(condition).isNotNull();
        assertThat(condition.prefix()).isEqualTo("gis.video-device-status-scheduler");
        assertThat(condition.name()).containsExactly("enabled");
        assertThat(condition.havingValue()).isEqualTo("true");
        assertThat(condition.matchIfMissing()).isTrue();
    }
}
