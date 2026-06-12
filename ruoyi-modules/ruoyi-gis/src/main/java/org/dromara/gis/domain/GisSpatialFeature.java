package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.math.BigDecimal;

/**
 * GIS统一空间要素对象 gis_spatial_feature
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_spatial_feature")
public class GisSpatialFeature extends BaseEntity {

    /**
     * 空间要素ID
     */
    @TableId(value = "feature_id")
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
    @TableLogic
    private String delFlag;

    /**
     * 备注
     */
    private String remark;

}
