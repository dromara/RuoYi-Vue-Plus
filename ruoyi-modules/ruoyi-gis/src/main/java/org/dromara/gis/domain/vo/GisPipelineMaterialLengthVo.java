package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS管网管材长度统计项视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisPipelineMaterialLengthVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 管材编码。 */
    private String material;

    /** 管材名称。 */
    private String materialName;

    /** 长度（米）。 */
    private Double length;
}
