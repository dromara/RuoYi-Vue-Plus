package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS空间要素业务对象。
 *
 * @author Liu Hao
 */
@Data
public class GisSpatialFeatureBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 部门ID。
     */
    private Long deptId;

    /**
     * 企业ID。
     */
    private Long enterpriseId;

    /**
     * 要素类型。
     */
    private String featureType;

    /**
     * 业务ID。
     */
    private Long businessId;

    /**
     * 要素编码。
     */
    private String featureCode;

    /**
     * 要素名称。
     */
    private String featureName;

    /**
     * 地址。
     */
    private String address;

    /**
     * 经度。
     */
    private Double longitude;

    /**
     * 纬度。
     */
    private Double latitude;

    /**
     * 坐标系。
     */
    private String coordinateSystem;

    /**
     * 几何JSON。
     */
    private String geometryJson;

    /**
     * 状态。
     */
    private String status;

    /**
     * 备注。
     */
    private String remark;
}
