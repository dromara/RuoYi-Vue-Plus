package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisSpatialFeature;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * GIS统一空间要素业务对象 gis_spatial_feature
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisSpatialFeature.class, reverseConvertGenerate = false)
public class GisSpatialFeatureBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 空间要素ID
     */
    private Long featureId;

    /**
     * 部门ID
     */
    private Long deptId;

    /**
     * 企业ID
     */
    private Long enterpriseId;

    /**
     * 要素类型
     */
    private String featureType;

    /**
     * 业务ID
     */
    private Long businessId;

    /**
     * 要素编码
     */
    private String featureCode;

    /**
     * 要素名称
     */
    private String featureName;

    /**
     * 地址
     */
    private String address;

    /**
     * 经度
     */
    private BigDecimal longitude;

    /**
     * 纬度
     */
    private BigDecimal latitude;

    /**
     * 坐标系
     */
    private String coordinateSystem;

    /**
     * 几何JSON
     */
    private String geometryJson;

    /**
     * 状态
     */
    private String status;

    /**
     * 删除标志
     */
    private String delFlag;

    /**
     * 备注
     */
    private String remark;

}
