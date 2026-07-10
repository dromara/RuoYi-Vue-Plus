package org.dromara.gis.domain.vo;

import lombok.Data;

@Data
public class LayerBaseVO {
    /**
     * 业务编码。
     */
    private String bizType;
    /**
     * 业务ID。
     */
    private Long id;

    private String name;
}
