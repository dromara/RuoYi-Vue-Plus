package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisDeviceAccessConfig;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS设备接入配置业务对象 gis_device_access_config。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisDeviceAccessConfig.class, reverseConvertGenerate = false)
public class GisDeviceAccessConfigBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 配置ID。 */
    @NotNull(message = "配置ID不能为空", groups = {EditGroup.class})
    private Long configId;

    /** 配置编号。 */
    @NotBlank(message = "配置编号不能为空", groups = {AddGroup.class, EditGroup.class})
    private String configCode;

    /** 配置名称。 */
    @NotBlank(message = "配置名称不能为空", groups = {AddGroup.class, EditGroup.class})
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
