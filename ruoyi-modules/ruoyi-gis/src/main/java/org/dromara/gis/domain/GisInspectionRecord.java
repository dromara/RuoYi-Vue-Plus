package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * GIS检测记录对象 gis_inspection_record。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_inspection_record")
public class GisInspectionRecord extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 检测记录ID。 */
    @TableId(value = "inspection_id")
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

    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}
