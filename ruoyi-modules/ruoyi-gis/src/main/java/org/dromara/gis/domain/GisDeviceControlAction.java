package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS设备控制动作配置对象 gis_device_control_action。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_device_control_action")
public class GisDeviceControlAction extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 控制动作配置ID。 */
    @TableId(value = "action_config_id")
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
    private String actionCode;
    /** 设备动作名称。 */
    private String actionName;
    /** 协议适配器编码。 */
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
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}
