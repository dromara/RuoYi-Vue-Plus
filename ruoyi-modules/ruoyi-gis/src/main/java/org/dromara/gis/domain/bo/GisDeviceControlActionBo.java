package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisDeviceControlAction;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS设备控制动作配置业务对象。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisDeviceControlAction.class, reverseConvertGenerate = false)
public class GisDeviceControlActionBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 控制动作配置ID。 */
    @NotNull(message = "控制动作配置ID不能为空", groups = EditGroup.class)
    private Long actionConfigId;
    /** 设备类型作用域。 */
    private String deviceType;
    /** 设备ID作用域。 */
    private Long deviceId;
    /** 接入配置ID作用域。 */
    private Long accessConfigId;
    /** 设备品牌作用域。 */
    private String deviceBrand;
    /** 设备型号作用域。 */
    private String deviceModel;
    /** 设备动作编码。 */
    @NotBlank(message = "控制动作编码不能为空", groups = {AddGroup.class, EditGroup.class})
    private String actionCode;
    /** 设备动作名称。 */
    @NotBlank(message = "控制动作名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String actionName;
    /** 协议适配器编码。 */
    @NotBlank(message = "协议适配器编码不能为空", groups = {AddGroup.class, EditGroup.class})
    private String adapterCode;
    /** 动作匹配优先级。 */
    private Integer priority;
    /** 请求参数JSON Schema。 */
    private String parameterSchema;
    /** 请求端点模板。 */
    private String endpointTemplate;
    /** 请求元数据模板。 */
    private String requestMeta;
    /** 请求载荷模板。 */
    @NotBlank(message = "请求载荷模板不能为空", groups = {AddGroup.class, EditGroup.class})
    private String requestTemplate;
    /** 回执规则配置。 */
    private String replyRule;
    /** 超时时间，单位秒。 */
    private Integer timeoutSeconds;
    /** 最大重试次数。 */
    private Integer retryCount;
    /** 是否需要设备状态确认，0是，1否。 */
    private String stateConfirmationRequired;
    /** 状态确认规则表达式JSON。 */
    private String stateConfirmationRule;
    /** 状态确认规则适配器编码。 */
    private String stateConfirmationAdapterCode;
    /** 状态，0启用，1禁用。 */
    private String status;
    /** 备注。 */
    private String remark;
}
