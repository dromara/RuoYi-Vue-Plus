package org.dromara.gis.hj212.service;

import cn.hutool.core.lang.Dict;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.hj212.protocol.GisHj212ProtocolException;
import org.dromara.gis.service.cache.GisDeviceAccessConfigCacheService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * HJ212接入配置和密码认证测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisHj212AccessConfigResolverTest {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private final GisDeviceAccessConfigCacheService cacheService = mock(GisDeviceAccessConfigCacheService.class);

    private final GisHj212AccessConfigResolver resolver = new GisHj212AccessConfigResolver(cacheService, authConfig -> {
        if (StringUtils.isBlank(authConfig)) {
            return null;
        }
        return JSON_MAPPER.readValue(authConfig, Dict.class);
    });

    /**
     * 无认证配置接受任意设备PW。
     */
    @Test
    void noneAuthenticationAcceptsAnyPw() {
        GisDeviceAccessConfigVo config = config("NONE", null);
        when(cacheService.selectEnabledByConfigCodeAndProtocol("HJ212_2017_TCP", "HJ212"))
            .thenReturn(config);

        assertThat(resolver.resolve("anything")).isSameAs(config);
    }

    /**
     * 密码认证只接受JSON配置中的相同密码，异常不泄露密码。
     */
    @Test
    void passwordAuthenticationRequiresMatchingJsonPassword() {
        GisDeviceAccessConfigVo config = config("PASSWORD", "{\"password\":\"123456\"}");
        when(cacheService.selectEnabledByConfigCodeAndProtocol("HJ212_2017_TCP", "HJ212"))
            .thenReturn(config);

        assertThat(resolver.resolve("123456")).isSameAs(config);
        assertThatThrownBy(() -> resolver.resolve("654321"))
            .isInstanceOfSatisfying(GisHj212ProtocolException.class, exception -> {
                assertThat(exception.getResultCode()).isEqualTo(3);
                assertThat(exception.getMessage()).doesNotContain("123456", "654321");
            });
    }

    /**
     * 密码认证配置为空或格式错误时必须关闭认证入口。
     *
     * @param authConfig 认证配置
     */
    @ParameterizedTest
    @ValueSource(strings = {" ", "{}", "not-json"})
    void malformedPasswordAuthConfigFailsClosed(String authConfig) {
        when(cacheService.selectEnabledByConfigCodeAndProtocol("HJ212_2017_TCP", "HJ212"))
            .thenReturn(config("PASSWORD", authConfig));

        assertThatThrownBy(() -> resolver.resolve("123456"))
            .isInstanceOfSatisfying(GisHj212ProtocolException.class, exception -> {
                assertThat(exception.getResultCode()).isEqualTo(3);
                assertThat(exception.getMessage()).doesNotContain("123456");
            });
    }

    /**
     * 构造测试接入配置。
     *
     * @param authType 认证类型
     * @param authConfig 认证配置
     * @return 接入配置
     */
    private GisDeviceAccessConfigVo config(String authType, String authConfig) {
        GisDeviceAccessConfigVo config = new GisDeviceAccessConfigVo();
        config.setConfigId(100L);
        config.setConfigCode("HJ212_2017_TCP");
        config.setProtocolType("HJ212");
        config.setAuthType(authType);
        config.setAuthConfig(authConfig);
        config.setEnabled("0");
        config.setStatus("0");
        return config;
    }
}
