package org.dromara.common.mqtt.core.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * MQTT主题通用响应，用于按消息ID在进程间同步回传回执内容。
 *
 * @param <T> 回执内容类型
 * @author Liu Hao
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommonTopicResponse<T> implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /** 消息唯一ID。 */
    private String tid;

    /** 回执内容。 */
    private T data;
}
