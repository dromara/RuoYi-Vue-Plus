package org.dromara.gis.domain.bo;

import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;

import java.io.Serial;
import java.io.Serializable;

/**
 * 管线Excel导入业务对象。
 *
 * @author wangjun
 */
@Data
public class PipelineExcelBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 起点点号。
     */
    @ExcelProperty(value = "起点点号")
    private String startPointNo;

    /**
     * 终点点号。
     */
    @ExcelProperty(value = "终点点号")
    private String endPointNo;

    /**
     * 起点埋深。
     */
    @ExcelProperty(value = "起点埋深")
    private Double startBurialDepth;

    /**
     * 终点埋深。
     */
    @ExcelProperty(value = "终点埋深")
    private Double endBurialDepth;

    /**
     * 埋设类型。
     */
    @ExcelProperty(value = "埋设类型")
    private String burialType;

    /**
     * 材质。
     */
    @ExcelProperty(value = "材质")
    private String material;

    /**
     * 管径。
     */
    @ExcelProperty(value = "管径")
    private Double pipeDiameter;

    /**
     * 所在道路。
     */
    @ExcelProperty(value = "所在道路")
    private String road;

    /**
     * 所含管类。
     */
    @ExcelProperty(value = "所含管类")
    private String pipeType;

    /**
     * 流向。
     */
    @ExcelProperty(value = "流向")
    private String flowDirection;

    /**
     * 长度。
     */
    @ExcelProperty(value = "长度")
    private Double length;

    /**
     * 起点高程。
     */
    @ExcelProperty(value = "起点高程")
    private Double startElevation;

    /**
     * 终点高程。
     */
    @ExcelProperty(value = "终点高程")
    private Double endElevation;

    /**
     * X1坐标。
     */
    @ExcelProperty(value = "X1")
    private Double x1;

    /**
     * Y1坐标。
     */
    @ExcelProperty(value = "Y1")
    private Double y1;

    /**
     * H1高程。
     */
    @ExcelProperty(value = "H1")
    private Double h1;

    /**
     * X2坐标。
     */
    @ExcelProperty(value = "X2")
    private Double x2;

    /**
     * Y2坐标。
     */
    @ExcelProperty(value = "Y2")
    private Double y2;

    /**
     * H2高程。
     */
    @ExcelProperty(value = "H2")
    private Double h2;

    @ExcelProperty(value = "type")
    private String type;
}
