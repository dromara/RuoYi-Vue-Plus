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
 * GIS用户标注对象 gis_user_marker
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_user_marker")
public class GisUserMarker extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标注ID
     */
    @TableId(value = "marker_id")
    private Long markerId;

    /**
     * 所属组织/园区ID
     */
    private Long deptId;

    /**
     * 所属企业ID
     */
    private Long enterpriseId;

    /**
     * 标注编号
     */
    private String markerCode;

    /**
     * 标注名称
     */
    private String markerName;

    /**
     * 标注类型
     */
    private String markerType;

    /**
     * 详细描述
     */
    private String description;

    /**
     * 位置描述
     */
    private String locationDesc;

    /**
     * 经度
     */
    private Double longitude;

    /**
     * 纬度
     */
    private Double latitude;

    /**
     * 坐标系
     */
    private String coordinateSystem;

    /**
     * 可见范围
     */
    private String visibleScope;

    /**
     * 标注时间
     */
    private LocalDateTime markerTime;

    /**
     * 处理状态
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
