package org.dromara.gis.domain.bo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS远程控制指令同步执行请求对象。
 *
 * @author Liu Hao
 */
@Data
public class GisControlCommandExecuteBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 设备SN（设备编号）。 */
    @NotBlank(message = "设备SN不能为空")
    private String deviceSN;

    /** 设备动作编码。 */
    @NotBlank(message = "动作编码不能为空")
    private String actionCode;

    /** 设备动作参数JSON，可为空。 */
    private String actionParams;
}
