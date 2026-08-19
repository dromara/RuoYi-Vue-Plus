package org.dromara.gis.mqtt.auth;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisDeviceAccessConfig;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * EMQX设备认证和ACL服务。
 *
 * @author Liu Hao
 */
@Service
public class GisMqttAclService {

    private static final String MQTT_PROTOCOL = "MQTT";
    private static final String ENABLED = "0";

    private final GisMonitorDeviceMapper deviceMapper;
    private final GisDeviceAccessConfigMapper accessConfigMapper;

    /**
     * 创建MQTT ACL服务。
     *
     * @param deviceMapper       设备Mapper
     * @param accessConfigMapper 接入配置Mapper
     */
    public GisMqttAclService(GisMonitorDeviceMapper deviceMapper,
                             GisDeviceAccessConfigMapper accessConfigMapper) {
        this.deviceMapper = deviceMapper;
        this.accessConfigMapper = accessConfigMapper;
    }

    /**
     * 校验EMQX客户端认证信息。
     *
     * @param request 认证请求
     * @return EMQX认证结果
     */
    public AuthResponse authenticate(AuthRequest request) {
        GisMonitorDeviceVo device = findDevice(request == null ? null : request.username());
        if (device == null || !ENABLED.equals(device.getStatus())
            || !clientIdMatches(device, request.clientId()) || findConfig(device) == null) {
            return AuthResponse.deny();
        }
        GisDeviceAccessConfig config = findConfig(device);
        if (!isEnabledMqttConfig(config)
            || !passwordMatches(config.getAuthConfig(), request.password())) {
            return AuthResponse.deny();
        }
        return AuthResponse.allow();
    }

    /**
     * 校验EMQX发布或订阅权限。
     *
     * @param request ACL请求
     * @return EMQX授权结果
     */
    public AclResponse authorize(AclRequest request) {
        GisMonitorDeviceVo device = findDevice(request == null ? null : request.username());
        if (device == null || !ENABLED.equals(device.getStatus())
            || !clientIdMatches(device, request.clientId()) || !isEnabledMqttConfig(findConfig(device))) {
            return AclResponse.deny();
        }
        String deviceCode = device.getDeviceCode();
        String topic = request.topic();
        if (StringUtils.isBlank(topic) || StringUtils.isBlank(request.action())) {
            return AclResponse.deny();
        }
        boolean telemetryPublish = "publish".equalsIgnoreCase(request.action())
            && ("gis/" + deviceCode + "/telemetry").equals(topic);
        boolean commandSubscribe = "subscribe".equalsIgnoreCase(request.action())
            && (("gis/" + deviceCode + "/command").equals(topic)
            || topic.startsWith("gis/" + deviceCode + "/command/"));
        return telemetryPublish || commandSubscribe ? AclResponse.allow() : AclResponse.deny();
    }

    private GisMonitorDeviceVo findDevice(String deviceCode) {
        return StringUtils.isBlank(deviceCode) ? null : deviceMapper.selectByDeviceCode(deviceCode);
    }

    private GisDeviceAccessConfig findConfig(GisMonitorDeviceVo device) {
        return device.getAccessConfigId() == null ? null : accessConfigMapper.selectById(device.getAccessConfigId());
    }

    private boolean isEnabledMqttConfig(GisDeviceAccessConfig config) {
        return config != null && ENABLED.equals(config.getEnabled()) && ENABLED.equals(config.getStatus())
            && MQTT_PROTOCOL.equalsIgnoreCase(config.getProtocolType());
    }

    private boolean clientIdMatches(GisMonitorDeviceVo device, String clientId) {
        return StringUtils.isNotBlank(clientId) && ("mqtt-" + device.getDeviceCode()).equals(clientId);
    }

    private boolean passwordMatches(String authConfig, String password) {
        try {
            JSONObject values = JSONUtil.parseObj(authConfig);
            String hash = values == null ? null : values.getStr("passwordHash");
            if (StringUtils.isBlank(hash) || password == null) {
                return false;
            }
            byte[] actual = sha256(password);
            return MessageDigest.isEqual(actual, hexToBytes(hash));
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256不可用", exception);
        }
    }

    private byte[] hexToBytes(String value) {
        if (value.length() != 64) {
            return new byte[0];
        }
        byte[] result = new byte[32];
        for (int i = 0; i < result.length; i++) {
            int high = Character.digit(value.charAt(i * 2), 16);
            int low = Character.digit(value.charAt(i * 2 + 1), 16);
            if (high < 0 || low < 0) {
                return new byte[0];
            }
            result[i] = (byte) ((high << 4) + low);
        }
        return result;
    }

    /**
     * EMQX认证请求。
     *
     * @param username 设备编号
     * @param password 设备认证密码
     * @param clientId MQTT客户端ID
     */
    public record AuthRequest(String username, String password, @JsonProperty("clientid") String clientId) {
    }

    /**
     * EMQX认证响应。
     *
     * @param result 认证结果
     */
    public record AuthResponse(String result) {
        static AuthResponse allow() {
            return new AuthResponse("allow");
        }

        static AuthResponse deny() {
            return new AuthResponse("deny");
        }
    }

    /**
     * EMQX ACL请求。
     *
     * @param username 设备编号
     * @param clientId MQTT客户端ID
     * @param action MQTT操作类型
     * @param topic 请求访问的Topic
     */
    public record AclRequest(String username, @JsonProperty("clientid") String clientId,
                             String action, String topic) {
    }

    /**
     * EMQX ACL响应。
     *
     * @param result 授权结果
     */
    public record AclResponse(String result) {
        static AclResponse allow() {
            return new AclResponse("allow");
        }

        static AclResponse deny() {
            return new AclResponse("deny");
        }
    }
}
