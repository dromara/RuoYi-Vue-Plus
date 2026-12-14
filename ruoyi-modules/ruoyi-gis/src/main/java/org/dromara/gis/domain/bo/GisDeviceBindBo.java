package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.excel.annotation.ExcelRequired;
import org.dromara.gis.domain.GisDeviceBind;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 设备点位绑定关系业务对象 gis_device_bind。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisDeviceBind.class, reverseConvertGenerate = false)
public class GisDeviceBindBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 绑定ID。
     */
    @ExcelIgnore
    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long bindId;

    /**
     * 设备ID。
     */
    @ExcelRequired
    @ExcelProperty(value = "设备ID")
    @NotNull(message = "设备ID不能为空", groups = {AddGroup.class})
    private Long deviceId;

    /**
     * 设备ID列表。
     */
    @ExcelIgnore
    private List<Long> deviceIds;

    /**
     * 绑定对象类型。
     * 枚举值：ENTERPRISE=企业，OUTFALL=排口，EMERGENCY_POOL=应急池，RIVER=河道，
     * HYDRAULIC_FACILITY=水利设施，PIPELINE=管网，PIPELINE_NODE=排水节点，
     * MEASURE_POINT=实测点。
     */
    @ExcelRequired
    @ExcelProperty(value = "绑定对象类型")
    @NotNull(message = "绑定对象类型不能为空", groups = {AddGroup.class})
    private String targetType;

    /**
     * 绑定对象ID。
     */
    @ExcelRequired
    @ExcelProperty(value = "绑定对象ID")
    @NotNull(message = "绑定对象ID不能为空", groups = {AddGroup.class})
    private Long targetId;

    /**
     * 绑定对象ID列表。
     */
    @ExcelIgnore
    private List<Long> targetIds;

    /**
     * 绑定状态。
     * 枚举值：0=启用，1=解除。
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
