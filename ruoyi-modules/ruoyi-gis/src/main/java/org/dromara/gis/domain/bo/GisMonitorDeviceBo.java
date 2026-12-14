package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.excel.annotation.ExcelRequired;
import org.dromara.gis.domain.GisMonitorDevice;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 监测设备业务对象 gis_monitor_device。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMonitorDevice.class, reverseConvertGenerate = false)
public class GisMonitorDeviceBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 设备ID。
     */
    @ExcelIgnore
    @NotNull(message = "设备ID不能为空", groups = {EditGroup.class})
    private Long deviceId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区ID（部门ID）")
    private Long deptId;

    /**
     * 设备编号。
     */
    @ExcelProperty(value = "设备编号")
    private String deviceCode;

    /**
     * 设备名称。
     */
    @ExcelRequired
    @ExcelProperty(value = "设备名称")
    @NotBlank(message = "设备名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String deviceName;

    /**
     * 设备类型。
     * 枚举值：FLOW=流量仪，WATER_QUALITY=水质仪，MICRO_WATER_QUALITY=微水质仪，
     * ENTERPRISE_MONITOR=企业监测设备，LEVEL=液位计，RAINFALL=雨量计，
     * VIDEO=视频，PUMP_STATION=泵站设备，GATE=闸门设备，ELECTRIC_CABINET=电柜设备，OTHER=其他。
     */
    @ExcelProperty(value = "设备类型")
    private String deviceType;

    /**
     * 设备品牌。
     */
    @ExcelRequired
    @ExcelProperty(value = "设备品牌")
    @NotBlank(message = "设备品牌不能为空", groups = {AddGroup.class, EditGroup.class})
    private String deviceBrand;

    /**
     * 设备型号。
     */
    @ExcelRequired
    @ExcelProperty(value = "设备型号")
    @NotBlank(message = "设备型号不能为空", groups = {AddGroup.class, EditGroup.class})
    private String deviceModel;

    /**
     * 协议类型。
     * 枚举值：HTTP=HTTP，MQTT=MQTT，MODBUS=Modbus，WEBSOCKET=WebSocket，
     * GB28181=GB28181，OTHER=其他。
     */
    @ExcelProperty(value = "协议类型")
    private String protocolType;

    /**
     * 默认接入配置ID。
     */
    @ExcelProperty(value = "默认接入配置ID")
    private Long accessConfigId;

    /**
     * 是否记录上报记录，0是，1否。
     */
    @ExcelIgnore
    private String reportLogEnabled;

    /**
     * 经度。
     */
    @ExcelProperty(value = "经度")
    private Double longitude;

    /**
     * 纬度。
     */
    @ExcelProperty(value = "纬度")
    private Double latitude;

    /**
     * 安装日期。
     */
    @ExcelProperty(value = "安装日期")
    private LocalDate installDate;

    /**
     * 位置描述。
     */
    @ExcelProperty(value = "位置描述")
    private String address;

    /**
     * 运维单位。
     */
    @ExcelProperty(value = "运维单位")
    private String operationUnit;

    /**
     * 健康状态。
     * 枚举值：ONLINE=在线，OFFLINE=离线，ABNORMAL=异常，FAULT=故障。
     */
    @ExcelProperty(value = "健康状态")
    private String healthStatus;

    /**
     * 最新采集时间。
     */
    @ExcelProperty(value = "最新采集时间")
    private LocalDateTime lastCollectTime;

    /**
     * 状态。
     * 枚举值：0=启用，1=禁用。
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;
}
