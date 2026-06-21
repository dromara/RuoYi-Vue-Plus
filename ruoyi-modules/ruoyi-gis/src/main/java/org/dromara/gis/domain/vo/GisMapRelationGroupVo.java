package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS地图关联设施分组视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapRelationGroupVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 关联类型编码。
     */
    private String relationType;

    /**
     * 关联类型名称。
     */
    private String relationName;

    /**
     * 关联项数量。
     */
    private Long total;

    /**
     * 关联项列表。
     */
    private List<GisMapSearchItemVo> items;
}
