package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDate;

/**
 * 排水节点对象 gis_pipeline_node。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_pipeline_node")
public class GisPipelineNode extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排水节点ID。
     */
    @TableId(value = "node_id")
    private Long nodeId;

    /**
     * 所属园区ID（部门ID）。
     */
    private Long deptId;

    /**
     * 节点编号。
     */
    private String nodeCode;

    /**
     * 节点名称。
     */
    private String pipelineNodeName;

    /**
     * 节点类型。
     */
    private String nodeType;

    /**
     * 归属信息。
     */
    private String ownerType;

    /**
     * 经度。
     */
    private Double longitude;

    /**
     * 纬度。
     */
    private Double latitude;

    /**
     * 井深。
     */
    private Double wellDepth;

    /**
     * 管径。
     */
    private Double pipeDiameter;

    /**
     * 材质。
     */
    private String material;

    /**
     * 井室尺寸。
     */
    private String chamberSize;

    /**
     * 井室类型。
     */
    private String chamberType;

    /**
     * 井底高程。
     */
    private Double bottomElevation;

    /**
     * 地面高程。
     */
    private Double groundElevation;

    /**
     * 建设时间。
     */
    private LocalDate constructionDate;

    /**
     * 是否满水。
     */
    private String fullWater;

    /**
     * 探测单位。
     */
    private String surveyUnit;

    /**
     * 探测日期。
     */
    private LocalDate surveyDate;

    /**
     * 接入管数量。
     */
    private Integer inletCount;

    /**
     * 接出管数量。
     */
    private Integer outletCount;

    /**
     * 运维单位。
     */
    private String operationUnit;

    /**
     * 状态。
     */
    private String status;

    /**
     * 备注。
     */
    private String remark;

    /**
     * 所属区域名称。
     */
    private String regionName;

    /**
     * 删除标志。
     */
    @TableLogic
    private String delFlag;
}
