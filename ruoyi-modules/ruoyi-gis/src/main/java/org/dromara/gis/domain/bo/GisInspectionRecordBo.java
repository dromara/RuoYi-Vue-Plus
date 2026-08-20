package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisInspectionRecord;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS检测记录业务对象 gis_inspection_record。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisInspectionRecord.class, reverseConvertGenerate = false)
public class GisInspectionRecordBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 检测记录ID。 */
    @NotNull(message = "检测记录ID不能为空", groups = EditGroup.class)
    private Long inspectionId;

    /** 关联对象类型。 */
    @NotBlank(message = "关联对象类型不能为空", groups = AddGroup.class)
    private String bizType;

    /** 关联对象ID。 */
    @NotNull(message = "关联对象ID不能为空", groups = AddGroup.class)
    private Long bizId;

    /** 节点缺陷类型编码集合。 */
    private String nodeDefectTypes;

    /** 结构性缺陷名称编码集合。 */
    private String structuralDefectNames;

    /** 结构性缺陷数量。 */
    private Integer structuralDefectCount;

    /** 结构性缺陷级别。 */
    private String structuralDefectLevel;

    /** 功能性缺陷名称编码集合。 */
    private String functionalDefectNames;

    /** 功能性缺陷数量。 */
    private Integer functionalDefectCount;

    /** 功能性缺陷级别。 */
    private String functionalDefectLevel;

    /** 检测单位。 */
    private String inspectionUnit;

    /** 检测时间。 */
    private LocalDateTime inspectionTime;

    /** 备注。 */
    private String remark;
}
