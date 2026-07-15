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
 * GIS设备原始数据对象 gis_device_raw_data。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_device_raw_data")
public class GisDeviceRawData extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 原始数据ID。
     */
    @TableId(value = "raw_data_id")
    private Long rawDataId;

    /**
     * 设备ID。
     */
    private Long deviceId;

    /**
     * 接入配置ID。
     */
    private Long accessConfigId;

    /**
     * 协议类型。
     */
    private String protocolType;

    /**
     * 原始内容。
     */
    private String rawContent;

    /**
     * 接收时间。
     */
    private LocalDateTime receiveTime;

    /**
     * 解析状态。
     */
    private String parseStatus;

    /**
     * 错误信息。
     */
    private String errorMessage;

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
