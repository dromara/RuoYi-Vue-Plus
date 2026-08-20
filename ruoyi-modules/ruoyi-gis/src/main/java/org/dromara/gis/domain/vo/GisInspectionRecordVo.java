package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisInspectionRecord;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS检测记录视图对象 gis_inspection_record。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisInspectionRecord.class)
public class GisInspectionRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 检测记录ID。 */
    private Long inspectionId;
    /** 关联对象类型。 */
    private String bizType;
    /** 关联对象ID。 */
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
    /** 创建时间。 */
    private LocalDateTime createTime;
    /** 更新时间。 */
    private LocalDateTime updateTime;
}
