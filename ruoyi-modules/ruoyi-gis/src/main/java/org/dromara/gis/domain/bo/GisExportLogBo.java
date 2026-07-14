package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisExportLog;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS导出日志业务对象 gis_export_log。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisExportLog.class, reverseConvertGenerate = false)
public class GisExportLogBo implements Serializable {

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
     * 导出人ID。
     */
    private Long exportUserId;

    /**
     * 导出结果状态。
     * 枚举值：SUCCESS=成功，FAIL=失败。
     */
    private String resultStatus;

    /**
     * 查询参数。
     */
    private Map<String, Object> params = new HashMap<>();
}
