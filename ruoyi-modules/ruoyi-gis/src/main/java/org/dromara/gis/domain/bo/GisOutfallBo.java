package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.apache.fesod.sheet.annotation.write.style.ColumnWidth;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.annotation.ExcelDynamicOptions;
import org.dromara.common.excel.annotation.ExcelRequired;
import org.dromara.common.excel.convert.DeptExcelConverter;
import org.dromara.common.excel.convert.ExcelDictConvert;
import org.dromara.common.excel.core.DeptExcelOptions;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.excel.convert.GisTargetObjectExcelConverter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 排口信息业务对象 gis_outfall。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisOutfall.class, reverseConvertGenerate = false)
public class GisOutfallBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排口ID。
     */
    @ExcelIgnore
    @NotNull(message = "排口ID不能为空", groups = {EditGroup.class})
    private Long outfallId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区", converter = DeptExcelConverter.class)
    @ExcelDynamicOptions(providerClass = DeptExcelOptions.class)
    private Long deptId;

    /**
     * 排口编号。
     */
    @ExcelProperty(value = "排口编号")
    private String outfallCode;

    /**
     * 排口名称。
     */
    @ExcelRequired
    @ExcelProperty(value = "排口名称")
    @NotBlank(message = "排口名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String outfallName;

    /**
     * 节点编号。
     */
    @ExcelRequired
    @ExcelProperty(value = "节点编号")
    @NotBlank(message = "节点编号不能为空", groups = {AddGroup.class, EditGroup.class})
    private String outfallNodeCode;

    /**
     * 所属对象类型。
     * 枚举值参考 GIS 排口所属对象类型：RIVER=河道，PUBLIC=公建，RESIDENTIAL=小区，COMPANY=企业。
     */
    @ExcelProperty(value = "所属对象类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_outfall_target_type")
    private String targetType;

    /**
     * 所属对象ID。
     * 导入时“所属对象”列填写对象名称，由转换器按“所属对象类型”查对应业务表转换为ID。
     */
    @ExcelProperty(value = "所属对象", converter = GisTargetObjectExcelConverter.class)
    private Long targetId;

    /**
     * 所属对象ID列表。
     */
    @ExcelIgnore
    private List<Long> targetIds;

    /**
     * 排口类型。
     * 枚举值：RAIN=雨水，SEWAGE=污水，COMBINED=合流，EMERGENCY=应急。
     */
    @ExcelProperty(value = "排口类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_outfall_type")
    private String outfallType;

    /**
     * 排放类型。
     * 枚举值：CONTINUOUS=连续，INTERMITTENT=间歇，EMERGENCY=应急。
     */
    @ExcelProperty(value = "排放类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_outfall_discharge_type")
    private String dischargeType;

    /**
     * 排放去向。
     */
    @ExcelProperty(value = "排放去向")
    private String dischargeDestination;

    /**
     * 河道桩号。
     */
    @ExcelProperty(value = "河道桩号")
    private String stakeNo;

    /**
     * 管径。
     */
    @ExcelProperty(value = "管径")
    @ColumnWidth(15)
    private Double pipeDiameter;

    /**
     * 管底高程。
     */
    @ExcelProperty(value = "管底高程")
    private Double pipeBottomElevation;

    /**
     * 设计排放量。
     */
    @ExcelProperty(value = "设计排放量")
    private Double designDischarge;

    /**
     * 许可排放量。
     */
    @ExcelProperty(value = "许可排放量")
    private Double permittedDischarge;

    /**
     * 经度。
     */
    @ExcelProperty(value = "经度")
    @ColumnWidth(15)
    private Double longitude;

    /**
     * 纬度。
     */
    @ExcelProperty(value = "纬度")
    @ColumnWidth(15)
    private Double latitude;

    /**
     * 运维单位。
     */
    @ExcelProperty(value = "运维单位")
    private String operationUnit;

    /**
     * 联系人。
     */
    @ExcelProperty(value = "联系人")
    private String contactPerson;

    /**
     * 联系电话。
     */
    @ExcelProperty(value = "联系电话")
    private String contactPhone;

    /**
     * 状态。
     * 枚举值：0=启用，1=禁用。
     */
    @ExcelProperty(value = "状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_common_status")
    private String status;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;
}
