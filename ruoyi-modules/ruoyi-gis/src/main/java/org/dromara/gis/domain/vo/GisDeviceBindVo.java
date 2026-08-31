package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisDeviceBind;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 设备点位绑定关系视图对象 gis_device_bind。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisDeviceBind.class)
public class GisDeviceBindVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 绑定ID。
     */
    @ExcelProperty(value = "绑定ID")
    private Long bindId;

    /**
     * 设备ID。
     */
    @ExcelIgnore
    private Long deviceId;

    /**
     * 设备名称。
     */
    @ExcelProperty(value = "设备")
    private String deviceName;

    /**
     * 监测设备对象。
     */
    @ExcelIgnore
    private GisMonitorDeviceVo device;

    /**
     * 绑定对象类型。
     */
    @ExcelProperty(value = "绑定对象类型")
    private String targetType;

    /**
     * 绑定对象ID。
     */
    @ExcelIgnore
    private Long targetId;

    /**
     * 绑定对象名称。
     */
    @ExcelProperty(value = "绑定对象")
    private String targetName;

    /**
     * 绑定对象编码。
     */
    @ExcelIgnore
    private String targetCode;

    /**
     * 绑定目标对象，按 targetType 返回对应 GIS 业务 VO。
     */
    @ExcelIgnore
    private Object target;

    /**
     * 绑定状态。
     */
    @ExcelProperty(value = "绑定状态")
    private String bindStatus;

    /**
     * 绑定时间。
     */
    @ExcelProperty(value = "绑定时间")
    private LocalDateTime bindTime;

    /**
     * 解绑时间。
     */
    @ExcelProperty(value = "解绑时间")
    private LocalDateTime unbindTime;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;
}
