package org.dromara.gis.domain.bo;

import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.excel.annotation.ExcelNotation;
import org.dromara.common.excel.annotation.ExcelRequired;

import java.io.Serial;
import java.io.Serializable;

/**
 * 管线节点Excel导入业务对象。
 *
 * @author wangjun
 */
@Data
public class PipelineNodeExcelBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 物探点号。
     */
    @ExcelRequired
    @ExcelProperty(value = "物探点号")
    private String pointNo;

    /**
     * 节点名称，留空时取附属物。
     */
    @ExcelNotation("与「附属物」至少填写一个，优先作为节点名称")
    @ExcelProperty(value = "节点名称")
    private String nodeName;

    /**
     * 附属物。
     */
    @ExcelNotation("与「节点名称」至少填写一个，导入时作为节点名称")
    @ExcelProperty(value = "附属物")
    private String annex;

    /**
     * X坐标。
     */
    @ExcelProperty(value = "X")
    private Double x;

    /**
     * Y坐标。
     */
    @ExcelProperty(value = "Y")
    private Double y;

    /**
     * 地面高程。
     */
    @ExcelProperty(value = "地面高程")
    private Double groundElevation;

    /**
     * 所在道路。
     */
    @ExcelProperty(value = "所在道路")
    private String road;

    /**
     * 井盖材质。
     */
    @ExcelProperty(value = "井盖材质")
    private String coverMaterial;

    /**
     * 井盖形状。
     */
    @ExcelProperty(value = "井盖形状")
    private String coverShape;

    /**
     * 井盖尺寸。
     */
    @ExcelProperty(value = "井盖尺寸")
    private Double coverSize;

    /**
     * 井深。
     */
    @ExcelProperty(value = "井深")
    private Double wellDepth;

    /**
     * 所含管类。
     */
    @ExcelProperty(value = "所含管类")
    private String pipeType;

    /**
     * 节点类型。
     * 枚举值：INSPECTION_WELL=检查井，RAIN_WELL=雨水井，RAIN_GRATE=雨水篦，SEWAGE_WELL=污水井，
     * THREE_WAY_WELL=三通井，PIPELINE_ENDPOINT=管网端点，OTHER=其他。
     */
    @ExcelProperty(value = "type")
    private String type;
}
