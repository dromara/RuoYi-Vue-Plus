package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisUserMarker;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS用户标注业务对象 gis_user_marker
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisUserMarker.class, reverseConvertGenerate = false)
public class GisUserMarkerBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标注ID
     */
    @NotNull(message = "标注ID不能为空", groups = { EditGroup.class })
    private Long markerId;

    /**
     * 所属组织/园区ID
     */
    @NotNull(message = "所属组织/园区不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long deptId;

    /**
     * 所属企业ID
     */
    private Long enterpriseId;

    /**
     * 标注编号
     */
    @NotBlank(message = "标注编号不能为空", groups = { AddGroup.class, EditGroup.class })
    private String markerCode;

    /**
     * 标注名称
     */
    @NotBlank(message = "标注名称不能为空", groups = { AddGroup.class, EditGroup.class })
    private String markerName;

    /**
     * 标注类型
     */
    @NotBlank(message = "标注类型不能为空", groups = { AddGroup.class, EditGroup.class })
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
    @NotNull(message = "经度不能为空", groups = { AddGroup.class, EditGroup.class })
    private Double longitude;

    /**
     * 纬度
     */
    @NotNull(message = "纬度不能为空", groups = { AddGroup.class, EditGroup.class })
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
    private String delFlag;

    /**
     * 备注
     */
    private String remark;

    /**
     * 查询参数
     */
    private Map<String, Object> params = new HashMap<>();

}
