package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisPipelineNode;

import java.io.Serial;
import java.io.Serializable;

/**
 * 排水节点视图对象 gis_pipeline_node。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisPipelineNode.class)
public class GisPipelineNodeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排水节点ID。
     */
    private Long nodeId;

    /**
     * 部门ID。
     */
    private Long deptId;

    /**
     * 节点编号。
     */
    private String nodeCode;

    /**
     * 节点名称。
     */
    private String nodeName;

    /**
     * 节点类型。
     */
    private String nodeType;

    /**
     * 所属管网ID。
     */
    private Long pipelineId;

    /**
     * 所属区域名称。
     */
    private String regionName;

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
     * 井室尺寸。
     */
    private String chamberSize;

    /**
     * 井底高程。
     */
    private Double bottomElevation;

    /**
     * 地面高程。
     */
    private Double groundElevation;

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
}
