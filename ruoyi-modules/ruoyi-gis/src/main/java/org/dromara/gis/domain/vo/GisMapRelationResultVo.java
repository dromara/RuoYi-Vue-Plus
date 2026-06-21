package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS地图关联设施查询结果视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapRelationResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 源地图要素摘要。
     */
    private GisMapSearchItemVo source;

    /**
     * 关联设施分组列表。
     */
    private List<GisMapRelationGroupVo> groups;
}
