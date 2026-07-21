package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisDeviceRawData;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS设备原始数据业务对象 gis_device_raw_data。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisDeviceRawData.class, reverseConvertGenerate = false)
public class GisDeviceRawDataBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 原始数据ID。 */
    private Long rawDataId;
    /** 设备ID。 */
    private Long deviceId;
    /** 接入配置ID。 */
    private Long accessConfigId;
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
    /** 请求参数。 */
    private Map<String, Object> params = new HashMap<>();
}
