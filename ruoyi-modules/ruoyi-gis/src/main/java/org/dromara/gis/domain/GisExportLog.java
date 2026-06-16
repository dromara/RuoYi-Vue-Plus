package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * GIS导出日志对象 gis_export_log。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_export_log")
public class GisExportLog extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 导出日志ID。
     */
    @TableId(value = "export_log_id")
    private Long exportLogId;

    /**
     * 导出类型。
     */
    private String exportType;

    /**
     * 导出条件。
     */
    private String exportCondition;

    /**
     * 导出条数。
     */
    private Integer exportCount;

    /**
     * 文件地址。
     */
    private String fileUrl;

    /**
     * 导出人ID。
     */
    private Long exportUserId;

    /**
     * 导出时间。
     */
    private LocalDateTime exportTime;

    /**
     * 导出结果状态。
     */
    private String resultStatus;

    /**
     * 备注。
     */
    private String remark;
}
