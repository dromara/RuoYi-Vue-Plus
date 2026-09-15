package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisDeviceCollectTask;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS设备采集任务视图对象 gis_device_collect_task。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisDeviceCollectTask.class)
public class GisDeviceCollectTaskVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 任务ID。 */
    private Long taskId;
    /** 任务编号。 */
    private String taskCode;
    /** 任务名称。 */
    private String taskName;
    /** 设备ID。 */
    private Long deviceId;
    /**
     * 设备名称。
     *
     * <p>不是表字段，由 Service 按 {@code deviceId} 批量补全：
     * 列表里直接展示「设备ID」对运维没有可读性。</p>
     */
    private String deviceName;
    /** 接入配置ID。 */
    private Long accessConfigId;
    /**
     * 接入配置名称。
     *
     * <p>同样不是表字段，由 Service 批量补全。</p>
     */
    private String accessConfigName;
    /** 采集模式。 */
    private String collectMode;
    /** 采集间隔，单位秒。 */
    private Integer collectInterval;
    /** 最近采集时间。 */
    private LocalDateTime lastCollectTime;
    /** 下次采集时间。 */
    private LocalDateTime nextCollectTime;
    /** 最近采集结果。 */
    private String lastResultStatus;
    /** 是否启用，0启用，1停用。 */
    private String enabled;
    /** 状态，0启用，1禁用。 */
    private String status;
    /** 备注。 */
    private String remark;
}
