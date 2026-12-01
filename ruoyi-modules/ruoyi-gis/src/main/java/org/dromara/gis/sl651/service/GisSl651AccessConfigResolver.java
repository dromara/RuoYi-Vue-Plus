package org.dromara.gis.sl651.service;

import cn.hutool.core.lang.Dict;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.enums.GisDeviceAuthTypeEnum;
import org.dromara.gis.service.cache.GisDeviceAccessConfigCacheService;
import org.dromara.gis.sl651.protocol.GisSl651ProtocolException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * SL651接入配置和设备密码解析器。
 *
 * @author Liu Hao
 */
@Service
public class GisSl651AccessConfigResolver {

    private static final String CONFIG_CODE = "SL651_2014_TCP";

    private static final String PROTOCOL_TYPE = "SL651";

    private final GisDeviceAccessConfigCacheService accessConfigCacheService;

    private final AuthConfigParser authConfigParser;

    /**
     * 创建使用项目全局JSON配置的接入解析器。
     *
     * @param accessConfigCacheService 接入配置缓存服务
     */
    @Autowired
    public GisSl651AccessConfigResolver(GisDeviceAccessConfigCacheService accessConfigCacheService) {
        this(accessConfigCacheService, JsonUtils::parseMap);
    }

    /**
     * 创建可替换JSON解析边界的接入解析器。
     *
     * @param accessConfigCacheService 接入配置缓存服务
     * @param authConfigParser        认证配置解析器
     */
    GisSl651AccessConfigResolver(GisDeviceAccessConfigCacheService accessConfigCacheService,
                                 AuthConfigParser authConfigParser) {
        this.accessConfigCacheService = accessConfigCacheService;
        this.authConfigParser = authConfigParser;
    }

    /**
     * 解析启用接入配置并校验设备密码。
     *
     * @param requestPw 报文访问密码
     * @return 接入配置
     */
    public GisDeviceAccessConfigVo resolve(String requestPw) {
        GisDeviceAccessConfigVo config = resolveConfig();
        authenticate(config, requestPw);
        return config;
    }

    /**
     * 解析启用的SL651接入配置。
     *
     * @return 接入配置
     */
    public GisDeviceAccessConfigVo resolveConfig() {
        GisDeviceAccessConfigVo config = accessConfigCacheService
            .selectEnabledByConfigCodeAndProtocol(CONFIG_CODE, PROTOCOL_TYPE);
        if (config == null || !"0".equals(config.getEnabled()) || !"0".equals(config.getStatus())) {
            throw new GisSl651ProtocolException(2, "SL651接入配置不存在或已停用");
        }
        return config;
    }

    /**
     * 按接入配置校验设备密码。
     *
     * @param config    接入配置
     * @param requestPw 报文访问密码
     */
    public void authenticate(GisDeviceAccessConfigVo config, String requestPw) {
        if (config == null) {
            throw authenticationException();
        }
        if (GisDeviceAuthTypeEnum.NONE.getCode().equalsIgnoreCase(config.getAuthType())) {
            return;
        }
        if (!GisDeviceAuthTypeEnum.PASSWORD.getCode().equalsIgnoreCase(config.getAuthType())) {
            throw authenticationException();
        }

        String configuredPassword = parseConfiguredPassword(config.getAuthConfig());
        byte[] expected = configuredPassword.getBytes(StandardCharsets.UTF_8);
        byte[] actual = StringUtils.defaultString(requestPw).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, actual)) {
            throw authenticationException();
        }
    }

    /**
     * 从认证配置解析非空密码。
     *
     * @param authConfig 认证配置JSON
     * @return 配置密码
     */
    private String parseConfiguredPassword(String authConfig) {
        try {
            Dict config = authConfigParser.parse(authConfig);
            String password = config == null ? null : config.getStr("password");
            if (StringUtils.isBlank(password)) {
                throw authenticationException();
            }
            return password;
        } catch (GisSl651ProtocolException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw authenticationException();
        }
    }

    /**
     * 创建不包含密码内容的认证异常。
     *
     * @return 协议异常
     */
    private GisSl651ProtocolException authenticationException() {
        return new GisSl651ProtocolException(3, "SL651设备认证失败");
    }

    /**
     * 认证配置JSON解析边界。
     */
    @FunctionalInterface
    interface AuthConfigParser {

        /**
         * 解析认证配置。
         *
         * @param authConfig 认证配置JSON
         * @return 认证配置字段
         */
        Dict parse(String authConfig);
    }
}
