package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisMapLayerDataBo;
import org.dromara.gis.domain.bo.GisMapFeatureDetailBo;
import org.dromara.gis.domain.bo.GisMapFavoriteBo;
import org.dromara.gis.domain.bo.GisMapLayerPreferenceBo;
import org.dromara.gis.domain.bo.GisMapNearbyBo;
import org.dromara.gis.domain.bo.GisMapRelationBo;
import org.dromara.gis.domain.bo.GisMapSearchBo;
import org.dromara.gis.domain.vo.GisMapConfigVo;
import org.dromara.gis.domain.vo.GisMapFeatureDetailVo;
import org.dromara.gis.domain.vo.GisMapFavoriteVo;
import org.dromara.gis.domain.vo.GisMapLayerDataVo;
import org.dromara.gis.domain.vo.GisMapLayerVo;
import org.dromara.gis.domain.vo.GisMapNearbyResultVo;
import org.dromara.gis.domain.vo.GisMapOutfallDashboardVo;
import org.dromara.gis.domain.vo.GisMapRelationResultVo;
import org.dromara.gis.domain.vo.GisMapSearchResultVo;

import java.util.List;

/**
 * GIS地图Service接口。
 *
 * @author Liu Hao
 */
public interface IGisMapService {

    /**
     * 获取地图基础配置。
     *
     * @return 地图基础配置
     */
    GisMapConfigVo getConfig();

    /**
     * 查询地图图层列表。
     *
     * @return 地图图层列表
     */
    List<GisMapLayerVo> queryLayers();

    /**
     * 查询地图图层数据。
     *
     * @param bo 查询条件
     * @return 地图图层数据列表
     */
    List<GisMapLayerDataVo> queryLayerData(GisMapLayerDataBo bo);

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
     * 查询排口地图弹窗聚合详情。
     *
     * @param outfallId 排口ID
     * @return 排口地图弹窗聚合详情
     */
    GisMapOutfallDashboardVo queryOutfallDashboard(Long outfallId);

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

    /**
     * 查询当前用户地图收藏列表。
     *
     * @return 当前用户地图收藏列表
     */
    List<GisMapFavoriteVo> queryFavorites();

    /**
     * 新增当前用户地图收藏。
     *
     * @param bo 地图收藏
     * @return 是否新增成功
     */
    Boolean addFavorite(GisMapFavoriteBo bo);

    /**
     * 删除当前用户地图收藏。
     *
     * @param favoriteIds 收藏ID数组
     * @return 是否删除成功
     */
    Boolean deleteFavorites(Long[] favoriteIds);

    /**
     * 保存用户图层偏好。
     *
     * @param bo 图层偏好
     * @return 是否保存成功
     */
    Boolean saveLayerPreference(GisMapLayerPreferenceBo bo);
}
