package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 监测设备对象 gis_monitor_device。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_monitor_device")
public class GisMonitorDevice extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 设备ID。
     */
    @TableId(value = "device_id")
    private Long deviceId;

    /**
     * 部门ID。
     */
    private Long deptId;

    /**
     * 设备编号。
     */
    private String deviceCode;

    /**
     * 设备名称。
     */
    private String deviceName;

    /**
     * 设备类型。
     */
    private String deviceType;

    /**
     * 设备品牌。
     */
    private String deviceBrand;

    /**
     * 设备型号。
     */
    private String deviceModel;

    /**
     * 协议类型。
     */
    private String protocolType;

    /**
     * 所属区域或园区ID。
     */
    private Long regionId;

    /**
     * 安装位置。
     */
    private String installLocation;

    /**
     * 经度。
     */
    private Double longitude;

    /**
     * 纬度。
     */
    private Double latitude;

    /**
     * 安装日期。
     */
    private LocalDate installDate;

    /**
     * 运维单位。
     */
    private String operationUnit;

    /**
     * 健康状态。
     */
    private String healthStatus;

    /**
     * 最新采集时间。
     */
    private LocalDateTime lastCollectTime;

    /**
     * 状态。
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
