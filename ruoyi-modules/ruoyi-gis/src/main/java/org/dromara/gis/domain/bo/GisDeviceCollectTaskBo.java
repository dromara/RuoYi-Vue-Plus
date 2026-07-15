package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisDeviceCollectTask;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS设备采集任务业务对象 gis_device_collect_task。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisDeviceCollectTask.class, reverseConvertGenerate = false)
public class GisDeviceCollectTaskBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 任务ID。 */
    @NotNull(message = "任务ID不能为空", groups = {EditGroup.class})
    private Long taskId;

    /** 任务编号。 */
    @NotBlank(message = "任务编号不能为空", groups = {AddGroup.class, EditGroup.class})
    private String taskCode;

    /** 任务名称。 */
    @NotBlank(message = "任务名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String taskName;

    /** 设备ID。 */
    private Long deviceId;

    /** 接入配置ID。 */
    private Long accessConfigId;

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
