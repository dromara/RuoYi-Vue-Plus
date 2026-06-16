package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisChangeLog;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS业务变更日志业务对象 gis_change_log。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisChangeLog.class, reverseConvertGenerate = false)
public class GisChangeLogBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 变更日志ID。
     */
    private Long changeLogId;

    /**
     * 业务对象类型。
     */
    private String bizType;

    /**
     * 业务对象ID。
     */
    private Long bizId;

    /**
     * 操作类型。
     */
    private String operationType;

    /**
     * 操作人ID。
     */
    private Long operationUserId;

    /**
     * 查询参数。
     */
    private Map<String, Object> params = new HashMap<>();
}
