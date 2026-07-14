package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisImportLog;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS导入日志业务对象 gis_import_log。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisImportLog.class, reverseConvertGenerate = false)
public class GisImportLogBo implements Serializable {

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
     * 导入人ID。
     */
    private Long importUserId;

    /**
     * 导入结果状态。
     * 枚举值：SUCCESS=成功，FAIL=失败。
     */
    private String resultStatus;

    /**
     * 查询参数。
     */
    private Map<String, Object> params = new HashMap<>();
}
