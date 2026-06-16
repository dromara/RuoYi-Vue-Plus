package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * GIS导入日志对象 gis_import_log。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_import_log")
public class GisImportLog extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 导入日志ID。
     */
    @TableId(value = "import_log_id")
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
