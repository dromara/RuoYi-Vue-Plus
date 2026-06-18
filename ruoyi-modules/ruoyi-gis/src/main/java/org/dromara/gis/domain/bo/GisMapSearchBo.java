package org.dromara.gis.domain.bo;

import lombok.Data;

import java.util.List;

/**
 * GIS地图检索查询对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapSearchBo {

    /**
     * 检索关键词。
     */
    private String keyword;

    /**
     * 业务类型列表。
     */
    private List<String> bizTypes;

    /**
     * 结果数量上限。
     */
    private Integer limit;

    /**
     * 是否包含禁用数据。
     */
    private Boolean includeDisabled;
}
