package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisRiver;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 河道基础信息视图对象 gis_river。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisRiver.class)
public class GisRiverVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 河道ID。
     */
    private Long riverId;

    /**
     * 部门ID。
     */
    private Long deptId;

    /**
     * 河道编号。
     */
    private String riverCode;

    /**
     * 河道名称。
     */
    private String riverName;

    /**
     * 所属区域名称。
     */
    private String regionName;

    /**
     * 河道等级。
     */
    private String riverLevel;

    /**
     * 起点描述。
     */
    private String startLocation;

    /**
     * 终点描述。
     */
    private String endLocation;

    /**
     * 河道长度。
     */
    private Double length;

    /**
     * 河道中心线JSON。
     */
    private String centerlineJson;

    /**
     * 流域面积。
     */
    private Double basinArea;

    /**
     * 管理单位。
     */
    private String managementUnit;

    /**
     * 联系人。
     */
    private String contactPerson;

    /**
     * 联系电话。
     */
    private String contactPhone;

    /**
     * 状态。
     */
    private String status;

    /**
     * 备注。
     */
    private String remark;

    /**
     * 创建时间。
     */
    private LocalDateTime createTime;

    /**
     * 更新时间。
     */
    private LocalDateTime updateTime;
}
