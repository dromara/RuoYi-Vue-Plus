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
     * 枚举值：ENTERPRISE=企业，OUTFALL=排口，EMERGENCY_POOL=应急池，RIVER=河道，
     * HYDRAULIC_FACILITY=河道水利设施，PIPELINE=管网，PIPELINE_NODE=节点，
     * MONITOR_DEVICE=监测设备，MARKER=用户标注点，DEVICE_BIND=设备点位绑定。
     */
    private String bizType;

    /**
     * 业务对象ID。
     */
    private Long bizId;

    /**
     * 操作类型。
     * 枚举值：INSERT=新增，UPDATE=修改，DELETE=删除，ENABLE=启用，DISABLE=禁用，
     * IMPORT=导入，EXPORT=导出。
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
