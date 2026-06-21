package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * GIS用户标注点对象 gis_marker。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_marker")
public class GisMarker extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标注点ID。
     */
    @TableId(value = "marker_id")
    private Long markerId;

    /**
     * 部门ID。
     */
    private Long deptId;

    /**
     * 标注编号。
     */
    private String markerCode;

    /**
     * 标注名称。
     */
    private String markerName;

    /**
     * 标注类型。
     */
    private String markerType;

    /**
     * 详细描述。
     */
    private String description;

    /**
     * 所属区域名称。
     */
    private String regionName;

    /**
     * 所属企业ID。
     */
    private Long enterpriseId;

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
     * 可见范围。
     */
    private String visibilityScope;

    /**
     * 处理状态。
     */
    private String processStatus;

    /**
     * 创建人ID。
     */
    private Long createUserId;

    /**
     * 标注时间。
     */
    private LocalDateTime markerTime;

    /**
     * 状态。
     */
    private String status;

    /**
     * 备注。
     */
    private String remark;

    /**
     * 删除标志。
     */
    @TableLogic
    private String delFlag;
}
