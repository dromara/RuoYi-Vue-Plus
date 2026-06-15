package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS弹窗拓扑节点视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisTopologyNodeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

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
     * 经度
     */
    private Double longitude;

    /**
     * 纬度
     */
    private Double latitude;

    /**
     * 关系类型
     */
    private String relationType;

    /**
     * 方向
     */
    private String direction;

    /**
     * 排序
     */
    private Integer sortOrder;
}
