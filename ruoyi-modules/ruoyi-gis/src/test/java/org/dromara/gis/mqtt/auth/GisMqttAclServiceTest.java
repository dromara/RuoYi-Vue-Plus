package org.dromara.gis.mqtt.auth;

import org.dromara.gis.domain.GisDeviceAccessConfig;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * MQTT设备认证和ACL服务测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisMqttAclServiceTest {

    private final GisMonitorDeviceMapper deviceMapper = mock(GisMonitorDeviceMapper.class);
    private final GisDeviceAccessConfigMapper configMapper = mock(GisDeviceAccessConfigMapper.class);
    private final GisMqttAclService service = new GisMqttAclService(deviceMapper, configMapper);

    @Test
    void allowsValidDeviceCredentialAndReturnsDeviceScopedPermissions() {
        GisMonitorDeviceVo device = device("dev-01", "0", 10L);
        GisDeviceAccessConfig config = config(10L, "0", "0", sha256("secret"));
        when(deviceMapper.selectByDeviceCode("dev-01")).thenReturn(device);
        when(configMapper.selectById(10L)).thenReturn(config);

        GisMqttAclService.AuthResponse auth = service.authenticate(
            new GisMqttAclService.AuthRequest("dev-01", "secret", "mqtt-dev-01"));
        GisMqttAclService.AclResponse publish = service.authorize(
            new GisMqttAclService.AclRequest("dev-01", "mqtt-dev-01", "publish", "gis/dev-01/telemetry"));
        GisMqttAclService.AclResponse subscribe = service.authorize(
            new GisMqttAclService.AclRequest("dev-01", "mqtt-dev-01", "subscribe", "gis/dev-01/command"));

        assertThat(auth.result()).isEqualTo("allow");
        assertThat(publish.result()).isEqualTo("allow");
        assertThat(subscribe.result()).isEqualTo("allow");
    }

    @Test
    void deniesInvalidSecretClientIdentityAndCrossDeviceTopic() {
        GisMonitorDeviceVo device = device("dev-01", "0", 10L);
        GisDeviceAccessConfig config = config(10L, "0", "0", sha256("secret"));
        when(deviceMapper.selectByDeviceCode("dev-01")).thenReturn(device);
        when(configMapper.selectById(10L)).thenReturn(config);

        assertThat(service.authenticate(new GisMqttAclService.AuthRequest("dev-01", "bad", "mqtt-dev-01")).result())
            .isEqualTo("deny");
        assertThat(service.authenticate(new GisMqttAclService.AuthRequest("dev-01", "secret", "other")).result())
            .isEqualTo("deny");
        assertThat(service.authorize(new GisMqttAclService.AclRequest(
            "dev-01", "mqtt-dev-01", "publish", "gis/dev-02/telemetry")).result()).isEqualTo("deny");
        assertThat(service.authorize(new GisMqttAclService.AclRequest(
            "dev-01", "mqtt-dev-01", "subscribe", "gis/dev-01/telemetry")).result()).isEqualTo("deny");
    }

    private GisMonitorDeviceVo device(String code, String status, Long accessConfigId) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode(code);
        device.setStatus(status);
        device.setAccessConfigId(accessConfigId);
        return device;
    }

    private GisDeviceAccessConfig config(Long id, String enabled, String status, String hash) {
        GisDeviceAccessConfig config = new GisDeviceAccessConfig();
        config.setConfigId(id);
        config.setProtocolType("MQTT");
        config.setAuthType("PASSWORD");
        config.setAuthConfig("{\"passwordHash\":\"" + hash + "\"}");
        config.setEnabled(enabled);
        config.setStatus(status);
        return config;
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new AssertionError(exception);
        }
    }
}
