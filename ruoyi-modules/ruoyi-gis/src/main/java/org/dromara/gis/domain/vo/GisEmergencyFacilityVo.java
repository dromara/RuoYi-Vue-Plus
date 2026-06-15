package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS关联应急设施视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisEmergencyFacilityVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 设施类型
     */
    private String facilityType;

    /**
     * 设施ID
     */
    private Long facilityId;

    /**
     * 设施编号
     */
    private String facilityCode;

    /**
     * 设施名称
     */
    private String facilityName;

    /**
     * 经度
     */
    private Double longitude;

    /**
     * 纬度
     */
    private Double latitude;

    /**
     * 可用状态
     */
    private String availableStatus;

    /**
     * 可用容量
     */
    private Double availableCapacity;

    /**
     * 总容量
     */
    private Double totalCapacity;

    /**
     * 距离，单位米
     */
    private Double distanceMeters;
}
