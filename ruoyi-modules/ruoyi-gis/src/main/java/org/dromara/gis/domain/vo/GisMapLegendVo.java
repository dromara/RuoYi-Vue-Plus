package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisMapLegend;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS地图图例配置视图对象 gis_map_legend
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMapLegend.class)
public class GisMapLegendVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图例ID
     */
    private Long legendId;

    /**
     * 图层编码
     */
    private String layerCode;

    /**
     * 图例名称
     */
    private String legendName;

    /**
     * 图例类型
     */
    private String legendType;

    /**
     * 图标
     */
    private String icon;

    /**
     * 颜色
     */
    private String color;

    /**
     * 是否显示
     */
    private String visibleFlag;

    /**
     * 排序
     */
    private Integer sortOrder;

    /**
     * 状态
     */
    private String status;

    /**
     * 备注
     */
    private String remark;
}
