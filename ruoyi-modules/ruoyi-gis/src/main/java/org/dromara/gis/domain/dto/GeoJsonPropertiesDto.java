package org.dromara.gis.domain.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GeoJSON Properties 数据传输对象。
 * 用于解析管网GeoJSON数据中的属性字段。
 *
 * @author Liu Hao
 */
@Data
public class GeoJsonPropertiesDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * OID。
     */
    @JsonAlias("OID_")
    private Integer oid_;

    /**
     * X1坐标。
     */
    @JsonAlias("X1")
    private Double x1;

    /**
     * Y1坐标。
     */
    @JsonAlias("Y1")
    private Double y1;

    /**
     * X2坐标。
     */
    @JsonAlias("X2")
    private Double x2;

    /**
     * Y2坐标。
     */
    @JsonAlias("Y2")
    private Double y2;

    /**
     * 形状长度。
     */
    @JsonAlias("Shape_Leng")
    private Double shape_Leng;

    /**
     * 对象ID。
     */
    @JsonAlias("OBJECTID")
    private Integer objectid;

    /**
     * 序号。
     */
    private Integer 序号;

    /**
     * 标识码。
     */
    private String 标识码;

    /**
     * 代码。
     */
    private String 代码;

    /**
     * 起点点号。
     */
    private String 起点点;

    /**
     * 终点点号。
     */
    private String 终点点;

    /**
     * 起点埋深。
     */
    private Double 起点埋;

    /**
     * 终点埋深。
     */
    private Double 终点埋;

    /**
     * 埋设类型。
     */
    private Integer 埋设类;

    /**
     * 材质。
     */
    private String 材质;

    /**
     * 管径。
     */
    private String 管径;

    /**
     * 断面尺寸。
     */
    private String 断面尺;

    /**
     * 线型。
     */
    private String 线型;

    /**
     * 电缆条数。
     */
    private String 电缆条;

    /**
     * 占用孔数。
     */
    private String 占用孔;

    /**
     * 总孔数。
     */
    private String 总孔数;

    /**
     * 电压值。
     */
    private String 电压值;

    /**
     * 压力。
     */
    private String 压力;

    /**
     * 所在道路。
     */
    private String 所在道;

    /**
     * 所含管线。
     */
    private String 所含管;

    /**
     * 探测状况。
     */
    private String 探测状;

    /**
     * 使用状况。
     */
    private String 使用状;

    /**
     * 监理单位。
     */
    private String 监理单;

    /**
     * 权属单位。
     */
    private String 权属单;

    /**
     * 探测单位。
     */
    private String 探测单;

    /**
     * 建设年代。
     */
    private String 建设年;

    /**
     * 备注。
     */
    private String 备注;

    /**
     * 探测日期。
     */
    private String 探测日;

    /**
     * 修改日期。
     */
    private String 修改日;

    /**
     * 流向。
     */
    private String 流向;

    /**
     * 保护材料。
     */
    private String 保护材;

    /**
     * 使用年限。
     */
    private String 使用年;

    /**
     * 通道权属。
     */
    private String 通道权;

    /**
     * 专业注记。
     */
    private String 专业注;

    /**
     * 专业_1。
     */
    private String 专业_1;

    /**
     * 专业_12。
     */
    private String 专业_12;

    /**
     * 专业__13。
     */
    private String 专业__13;

    /**
     * 辅助类型。
     */
    private String 辅助类;

    /**
     * 删除标志。
     */
    private String 删除标;

    /**
     * 长度。
     */
    private Double 长度;

    /**
     * 起点高程。
     */
    private Double 起点高;

    /**
     * 终点高程。
     */
    private Double 终点高;

    /**
     * X1_1。
     */
    @JsonAlias("X1_1")
    private Double x1_1;

    /**
     * Y1_1。
     */
    @JsonAlias("Y1_1")
    private Double y1_1;

    /**
     * H1高程。
     */
    @JsonAlias("H1")
    private Double h1;

    /**
     * X2_1。
     */
    @JsonAlias("X2_1")
    private Double x2_1;

    /**
     * Y2_1。
     */
    @JsonAlias("Y2_1")
    private Double y2_1;

    /**
     * H2高程。
     */
    @JsonAlias("H2")
    private Double h2;

    /**
     * 管线类型。
     */
    private String 管线类;

    /**
     * 线路ID。
     */
    @JsonAlias("LineID")
    private String lineID;

    /**
     * 图层。
     */
    private Integer 图层;
}