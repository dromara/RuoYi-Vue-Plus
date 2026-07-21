package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.dromara.gis.domain.GisDeviceRawData;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS设备原始数据视图对象 gis_device_raw_data。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisDeviceRawData.class)
public class GisDeviceRawDataVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 原始数据ID。 */
    private Long rawDataId;
    /** 设备ID。 */
    private Long deviceId;
    /** 监测设备对象。 */
    @ExcelIgnore
    private GisMonitorDeviceVo device;
    /** 接入配置ID。 */
    private Long accessConfigId;
    /** 接入配置对象。 */
    @ExcelIgnore
    private GisDeviceAccessConfigVo accessConfig;
    /** 协议类型。 */
    private String protocolType;
    /** 原始内容。 */
    private String rawContent;
    /** 接收时间。 */
    private LocalDateTime receiveTime;
    /** 解析状态。 */
    private String parseStatus;
    /** 错误信息。 */
    private String errorMessage;
    /** 备注。 */
    private String remark;
}
