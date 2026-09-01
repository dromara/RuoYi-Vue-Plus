package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
// 河道为物理删除，逻辑删除注解已注释
// import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * 河道基础信息对象 gis_river。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_river")
public class GisRiver extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 河道ID。
     */
    @TableId(value = "river_id")
    private Long riverId;

    /**
     * 所属园区ID（部门ID）。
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
     * 河道边界JSON。
     */
    private String boundaryJson;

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
     * 删除标志。
     * <p>
     * 河道为物理删除，逻辑删除注解已注释（del_flag 列保留，默认 '0'）。
     */
    // @TableLogic
    private String delFlag;
}
