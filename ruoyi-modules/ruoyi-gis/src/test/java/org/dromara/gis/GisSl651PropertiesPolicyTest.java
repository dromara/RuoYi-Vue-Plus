package org.dromara.gis;

import org.dromara.gis.config.GisSl651Properties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS SL651配置契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisSl651PropertiesPolicyTest {

    /**
     * 校验SL651服务默认关闭并使用安全的监听与图片会话参数。
     */
    @Test
    void sl651PropertiesUseSafeDefaults() {
        GisSl651Properties properties = new GisSl651Properties();

        assertThat(properties.isEnabled()).isFalse();
        assertThat(properties.getBindAddress()).isEqualTo("0.0.0.0");
        assertThat(properties.getPort()).isEqualTo(9022);
        assertThat(properties.getBossThreads()).isEqualTo(1);
        assertThat(properties.getIdleTimeoutSeconds()).isEqualTo(300);
        assertThat(properties.getMaxFrameLength()).isEqualTo(8192);
        assertThat(properties.getMaxImagePackets()).isEqualTo(4095);
        assertThat(properties.getMaxImageBytes()).isEqualTo(2097152);
        assertThat(properties.getImageSessionTimeoutSeconds()).isEqualTo(300);
        assertThat(properties.resolveWorkerThreads()).isPositive();
        assertThat(properties.resolveBusinessThreads()).isPositive();
    }
}
