package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisMapLayerDataBo;
import org.dromara.gis.domain.bo.GisMapFeatureDetailBo;
import org.dromara.gis.domain.bo.GisMapLayerPreferenceBo;
import org.dromara.gis.domain.bo.GisMapSearchBo;
import org.dromara.gis.domain.vo.GisMapConfigVo;
import org.dromara.gis.domain.vo.GisMapFeatureDetailVo;
import org.dromara.gis.domain.vo.GisMapLayerDataVo;
import org.dromara.gis.domain.vo.GisMapLayerVo;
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
     * 保存用户图层偏好。
     *
     * @param bo 图层偏好
     * @return 是否保存成功
     */
    Boolean saveLayerPreference(GisMapLayerPreferenceBo bo);
}
