package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS设备状态确认适配器视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisStateConfirmationAdapterVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 适配器编码。 */
    private String code;
    /** 适配器名称。 */
    private String name;
    /** 适配器备注。 */
    private String remark;
}
