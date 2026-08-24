package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.domain.GisMonitorDevice;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 监测设备视图对象 gis_monitor_device。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMonitorDevice.class)
public class GisMonitorDeviceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 设备ID。
     */
    @ExcelProperty(value = "设备ID")
    private Long deviceId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区ID（部门ID）")
    private Long deptId;

    /**
     * 所属园区名称。
     */
    @Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "deptId")
    @ExcelProperty(value = "所属园区名称")
    private String deptName;

    /**
     * 设备编号。
     */
    @ExcelProperty(value = "设备编号")
    private String deviceCode;

    /**
     * 设备名称。
     */
    @ExcelProperty(value = "设备名称")
    private String deviceName;

    /**
     * 设备类型。
     */
    @ExcelProperty(value = "设备类型")
    private String deviceType;

    /**
     * 设备品牌。
     */
    @ExcelProperty(value = "设备品牌")
    private String deviceBrand;

    /**
     * 设备型号。
     */
    @ExcelProperty(value = "设备型号")
    private String deviceModel;

    /**
     * 协议类型。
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
    private String reportLogEnabled;

    /**
     * 默认接入配置名称。
     */
    @ExcelProperty(value = "默认接入配置名称")
    private String accessConfigName;

    /**
     * 当前启用绑定ID。
     */
    @ExcelIgnore
    private Long currentBindId;

    /**
     * 当前绑定对象类型。
     */
    @ExcelIgnore
    private String bindTargetType;

    /**
     * 当前绑定对象ID。
     */
    @ExcelIgnore
    private Long bindTargetId;

    /**
     * 当前绑定对象名称。
     */
    @ExcelProperty(value = "当前绑定对象")
    private String bindTargetName;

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
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;
}
