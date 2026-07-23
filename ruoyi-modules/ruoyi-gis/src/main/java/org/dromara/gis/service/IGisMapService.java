package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisMapFeatureDetailBo;
import org.dromara.gis.domain.bo.GisMapNearbyBo;
import org.dromara.gis.domain.bo.GisMapRelationBo;
import org.dromara.gis.domain.bo.GisMapSearchBo;
import org.dromara.gis.domain.vo.GisMapFeatureDetailVo;
import org.dromara.gis.domain.vo.GisMapNearbyResultVo;
import org.dromara.gis.domain.vo.GisMapRelationResultVo;
import org.dromara.gis.domain.vo.GisMapSearchResultVo;

/**
 * GIS地图Service接口。
 *
 * @author Liu Hao
 */
public interface IGisMapService {

    /**
     * 检索地图要素。
     *
     * @param bo 检索条件
     * @return 检索结果
     */
    GisMapSearchResultVo search(GisMapSearchBo bo);

    /**
     * 查询地图要素详情。
     *
     * @param bo 查询条件
     * @return 地图要素详情
     */
    GisMapFeatureDetailVo queryFeatureDetail(GisMapFeatureDetailBo bo);

    /**
     * 查询地图关联设施。
     *
     * @param bo 查询条件
     * @return 地图关联设施查询结果
     */
    GisMapRelationResultVo queryRelations(GisMapRelationBo bo);

    /**
     * 查询地图周边设施。
     *
     * @param bo 查询条件
     * @return 地图周边设施查询结果
     */
    GisMapNearbyResultVo queryNearby(GisMapNearbyBo bo);
}
