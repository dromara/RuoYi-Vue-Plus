package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisExportLog;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS导出日志视图对象 gis_export_log。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisExportLog.class)
public class GisExportLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 导出日志ID。
     */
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
