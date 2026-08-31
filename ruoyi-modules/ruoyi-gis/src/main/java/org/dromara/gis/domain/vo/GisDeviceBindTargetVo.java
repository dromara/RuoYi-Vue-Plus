package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 设备绑定对象视图对象，用于监测设备响应返回绑定对象类型、ID 和名称。
 *
 * @author Liu Hao
 */
@Data
public class GisDeviceBindTargetVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 绑定对象类型。
     */
    private String targetType;

    /**
     * 绑定对象ID。
     */
    private Long targetId;

    /**
     * 绑定对象名称。
     */
    private String targetName;

    /**
     * 绑定对象编码。
     */
    private String targetCode;
}
