package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisDeviceAccessConfig;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS设备接入配置视图对象 gis_device_access_config。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisDeviceAccessConfig.class)
public class GisDeviceAccessConfigVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 配置ID。 */
    private Long configId;
    /** 配置编号。 */
    private String configCode;
    /** 配置名称。 */
    private String configName;
    /** 接入模式。 */
    private String accessMode;
    /** 协议类型。 */
    private String protocolType;
    /** 接口地址或连接地址。 */
    private String endpointUrl;
    /** 认证方式。 */
    private String authType;
    /** 认证配置。 */
    private String authConfig;
    /** 采集间隔，单位秒。 */
    private Integer collectInterval;
    /** 超时时间，单位秒。 */
    private Integer timeoutSeconds;
    /** 重试次数。 */
    private Integer retryCount;
    /** 是否记录上报记录，0是，1否。 */
    private String reportLogEnabled;
    /** 最近测试时间。 */
    private LocalDateTime lastTestTime;
    /** 最近测试结果。 */
    private String lastTestResult;
    /** 是否启用，0启用，1停用。 */
    private String enabled;
    /** 状态，0启用，1禁用。 */
    private String status;
    /** 备注。 */
    private String remark;
}
