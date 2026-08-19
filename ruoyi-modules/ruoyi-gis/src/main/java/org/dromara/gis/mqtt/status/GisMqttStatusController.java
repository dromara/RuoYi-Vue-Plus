package org.dromara.gis.mqtt.status;

import cn.dev33.satoken.annotation.SaIgnore;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * EMQX 连接状态事件回调控制器。
 *
 * @author Liu Hao
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/gis/mqtt")
public class GisMqttStatusController {

    private final GisMqttDeviceStatusConsumer statusConsumer;

    /**
     * 接收 EMQX 连接或断开状态事件。
     *
     * @param event 状态事件
     */
    @SaIgnore
    @PostMapping("/status-event")
    public void statusEvent(@RequestBody GisMqttDeviceStatusConsumer.StatusEvent event) {
        statusConsumer.onEvent(event);
    }
}
