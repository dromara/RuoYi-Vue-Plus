package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisImportLog;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS导入日志视图对象 gis_import_log。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisImportLog.class)
public class GisImportLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 导入日志ID。
     */
    private Long importLogId;

    /**
     * 导入类型。
     */
    private String importType;

    /**
     * 文件名称。
     */
    private String fileName;

    /**
     * 总条数。
     */
    private Integer totalCount;

    /**
     * 成功条数。
     */
    private Integer successCount;

    /**
     * 失败条数。
     */
    private Integer failCount;

    /**
     * 错误清单文件地址。
     */
    private String errorFileUrl;

    /**
     * 导入人ID。
     */
    private Long importUserId;

    /**
     * 导入时间。
     */
    private LocalDateTime importTime;

    /**
     * 导入结果状态。
     */
    private String resultStatus;

    /**
     * 备注。
     */
    private String remark;
}
