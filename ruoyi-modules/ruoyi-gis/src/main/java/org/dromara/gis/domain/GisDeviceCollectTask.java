package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * GIS设备采集任务对象 gis_device_collect_task。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_device_collect_task")
public class GisDeviceCollectTask extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务ID。
     */
    @TableId(value = "task_id")
    private Long taskId;

    /**
     * 任务编号。
     */
    private String taskCode;

    /**
     * 任务名称。
     */
    private String taskName;

    /**
     * 设备ID。
     */
    private Long deviceId;

    /**
     * 接入配置ID。
     */
    private Long accessConfigId;

    /**
     * 采集模式。
     */
    private String collectMode;

    /**
     * 采集间隔，单位秒。
     */
    private Integer collectInterval;

    /**
     * 最近采集时间。
     */
    private LocalDateTime lastCollectTime;

    /**
     * 下次采集时间。
     */
    private LocalDateTime nextCollectTime;

    /**
     * 最近采集结果。
     */
    private String lastResultStatus;

    /**
     * 是否启用，0启用，1停用。
     */
    private String enabled;

    /**
     * 状态，0启用，1禁用。
     */
    private String status;

    /**
     * 备注。
     */
    private String remark;

    /**
     * 删除标志。
     */
    @TableLogic
    private String delFlag;
}
