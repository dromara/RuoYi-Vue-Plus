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
 * GIS标注处理记录对象 gis_marker_process_record。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_marker_process_record")
public class GisMarkerProcessRecord extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 处理记录ID。
     */
    @TableId(value = "record_id")
    private Long recordId;

    /**
     * 标注点ID。
     */
    private Long markerId;

    /**
     * 处理人ID。
     */
    private Long processUserId;

    /**
     * 处理时间。
     */
    private LocalDateTime processTime;

    /**
     * 处理内容。
     */
    private String processContent;

    /**
     * 处理结果。
     */
    private String processResult;

    /**
     * 处理前状态。
     */
    private String beforeStatus;

    /**
     * 处理后状态。
     */
    private String afterStatus;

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
