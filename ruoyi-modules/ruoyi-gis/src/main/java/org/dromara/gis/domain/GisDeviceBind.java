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
 * 设备点位绑定关系对象 gis_device_bind。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_device_bind")
public class GisDeviceBind extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 绑定ID。
     */
    @TableId(value = "bind_id")
    private Long bindId;

    /**
     * 设备ID。
     */
    private Long deviceId;

    /**
     * 绑定对象类型。
     */
    private String targetType;

    /**
     * 绑定对象ID。
     */
    private Long targetId;

    /**
     * 绑定状态。
     */
    private String bindStatus;

    /**
     * 绑定时间。
     */
    private LocalDateTime bindTime;

    /**
     * 解绑时间。
     */
    private LocalDateTime unbindTime;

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
