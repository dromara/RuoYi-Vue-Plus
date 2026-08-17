package org.dromara.gis;

import org.dromara.gis.config.GisHj212Properties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS HJ212配置契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisHj212PropertiesPolicyTest {

    /**
     * 校验HJ212服务默认关闭并使用安全的监听与线程参数。
     */
    @Test
    void hj212PropertiesUseSafeDefaults() {
        GisHj212Properties properties = new GisHj212Properties();

        assertThat(properties.isEnabled()).isFalse();
        assertThat(properties.getBindAddress()).isEqualTo("0.0.0.0");
        assertThat(properties.getPort()).isEqualTo(9021);
        assertThat(properties.getBossThreads()).isEqualTo(1);
        assertThat(properties.getIdleTimeoutSeconds()).isEqualTo(300);
        assertThat(properties.getMaxFrameLength()).isEqualTo(8192);
        assertThat(properties.resolveWorkerThreads()).isPositive();
        assertThat(properties.resolveBusinessThreads()).isPositive();
    }
}
