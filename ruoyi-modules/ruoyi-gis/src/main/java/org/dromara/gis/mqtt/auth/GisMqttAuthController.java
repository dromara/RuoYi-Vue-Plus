package org.dromara.gis.mqtt.auth;

import cn.dev33.satoken.annotation.SaIgnore;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.dromara.gis.mqtt.status.GisMqttDeviceStatusConsumer;

/**
 * EMQX HTTP认证和ACL回调控制器。
 *
 * @author Liu Hao
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/gis/mqtt")
public class GisMqttAuthController {

    private final GisMqttAclService aclService;
    private final GisMqttDeviceStatusConsumer statusConsumer;

    /**
     * EMQX认证回调。
     *
     * @param request 认证请求
     * @return EMQX认证响应
     */
    @SaIgnore
    @PostMapping("/auth")
    public GisMqttAclService.AuthResponse authenticate(@RequestBody GisMqttAclService.AuthRequest request) {
        return aclService.authenticate(request);
    }

    /**
     * EMQX ACL回调。
     *
     * @param request ACL请求
     * @return EMQX ACL响应
     */
    @SaIgnore
    @PostMapping("/acl")
    public GisMqttAclService.AclResponse authorize(@RequestBody GisMqttAclService.AclRequest request) {
        return aclService.authorize(request);
    }

    /**
     * EMQX连接或LWT状态事件回调。
     *
     * @param event 状态事件
     */
    @SaIgnore
    @PostMapping("/status-event")
    public void statusEvent(@RequestBody GisMqttDeviceStatusConsumer.StatusEvent event) {
        statusConsumer.onEvent(event);
    }
}
