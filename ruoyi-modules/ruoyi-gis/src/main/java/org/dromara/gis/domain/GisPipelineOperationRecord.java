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
 * GIS管网运维记录对象 gis_pipeline_operation_record。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_pipeline_operation_record")
public class GisPipelineOperationRecord extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 运维记录ID。
     */
    @TableId(value = "record_id")
    private Long recordId;

    /**
     * 管网ID。
     */
    private Long pipelineId;

    /**
     * 运维时间。
     */
    private LocalDateTime operationTime;

    /**
     * 运维内容。
     */
    private String operationContent;

    /**
     * 运维单位。
     */
    private String operationUnit;

    /**
     * 负责人。
     */
    private String principal;

    /**
     * 现场图片OSS ID列表。
     */
    private String siteImageOssIds;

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
