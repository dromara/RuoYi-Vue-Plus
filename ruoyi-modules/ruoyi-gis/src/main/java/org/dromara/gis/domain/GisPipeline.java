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
 * 管网基础信息对象 gis_pipeline。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_pipeline")
public class GisPipeline extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 管网ID。
     */
    @TableId(value = "pipeline_id")
    private Long pipelineId;

    /**
     * 所属园区ID（部门ID）。
     */
    private Long deptId;

    /**
     * 管网编号。
     */
    private String pipelineCode;

    /**
     * 管网名称。
     */
    private String pipelineName;

    /**
     * 管网类型。
     */
    private String pipelineType;

    /**
     * 归属信息。
     */
    private String ownerType;

    /**
     * 所属区域名称。
     */
    private String regionName;

    /**
     * 起点节点编号。
     */
    private String startNodeId;

    /**
     * 终点节点编号。
     */
    private String endNodeId;

    /**
     * 总长度。
     */
    private Double totalLength;

    /**
     * 管径。
     */
    private Double pipeDiameter;

    /**
     * 管材。
     */
    private String pipeMaterial;

    /**
     * 起点埋深。
     */
    private Double startBurialDepth;

    /**
     * 终点埋深。
     */
    private Double endBurialDepth;

    /**
     * 流向描述。
     */
    private String flowDirection;

    /**
     * 管线JSON。
     */
    private String lineJson;

    /**
     * 建设时间。
     */
    private LocalDate constructionDate;

    /**
     * 竣工验收时间。
     */
    private LocalDate acceptanceDate;

    /**
     * 施工方式。
     */
    private String constructionMethod;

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
     * 删除标志。
     */
    @TableLogic
    private String delFlag;
}
