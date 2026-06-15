package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS地图图例配置对象 gis_map_legend
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_map_legend")
public class GisMapLegend extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图例ID
     */
    @TableId(value = "legend_id")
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
     * 删除标志
     */
    @TableLogic
    private String delFlag;

    /**
     * 备注
     */
    private String remark;
}
