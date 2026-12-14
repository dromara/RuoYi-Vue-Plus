package org.dromara.gis.domain.bo;

import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.annotation.ExcelDynamicOptions;
import org.dromara.common.excel.annotation.ExcelRequired;
import org.dromara.common.excel.convert.DeptExcelConverter;
import org.dromara.common.excel.convert.ExcelDictConvert;
import org.dromara.common.excel.core.DeptExcelOptions;

import java.io.Serial;
import java.io.Serializable;

/**
 * 管线Excel导入业务对象。
 *
 * @author wangjun
 */
@Data
public class GisPipelineExcelBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区", converter = DeptExcelConverter.class)
    @ExcelDynamicOptions(providerClass = DeptExcelOptions.class)
    private Long deptId;

    /**
     * 起点点号。
     */
    @ExcelRequired
    @ExcelProperty(value = "起点点号")
    private String startPointNo;

    /**
     * 终点点号。
     */
    @ExcelRequired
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
     * 枚举值：PVC=PVC，HDPE=HDPE，砼=砼，波纹管=波纹管，钢=钢，PE=PE，
     * 砖石=砖石，玻璃钢=玻璃钢。
     */
    @ExcelProperty(value = "材质", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_pipeline_material")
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
     * 枚举值：顺=顺流向，逆=逆流向。
     */
    @ExcelProperty(value = "流向")
    @ExcelDictFormat(dictType = "gis_pipeline_flow_direction")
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

    /**
     * 管网类型。
     * 枚举值：RAIN=雨水，SEWAGE=污水，COMBINED=合流，COMMUNITY=小区。
     */
    @ExcelProperty(value = "type")
    private String type;
}
