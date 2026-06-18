package org.dromara.gis.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * GIS地图检索响应对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapSearchResultVo {

    /**
     * 检索关键词。
     */
    private String keyword;

    /**
     * 总结果数量。
     */
    private Long total;

    /**
     * 分组结果。
     */
    private List<GisMapSearchGroupVo> groups;
}
