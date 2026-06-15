package org.dromara.gis.service;

import org.dromara.gis.domain.vo.GisEmergencyFacilityVo;
import org.dromara.gis.domain.vo.GisMapLayerVo;
import org.dromara.gis.domain.vo.GisMapLegendVo;
import org.dromara.gis.domain.vo.GisPopupDetailVo;

import java.util.List;

/**
 * GIS地图基础展示 服务层
 *
 * @author Liu Hao
 */
public interface IGisMapDisplayService {

    /**
     * 查询可展示图层。
     *
     * @return 图层列表
     */
    List<GisMapLayerVo> queryLayers();

    /**
     * 查询专题图层树。
     *
     * @return 专题图层树
     */
    List<GisMapLayerVo> queryLayerTree();

    /**
     * 查询可展示图例。
     *
     * @param layerCodes 图层编码列表
     * @return 图例列表
     */
    List<GisMapLegendVo> queryLegends(List<String> layerCodes);

    /**
     * 查询弹窗详情。
     *
     * @param featureType 要素类型
     * @param businessId 业务ID
     * @return 弹窗详情
     */
    GisPopupDetailVo queryPopupDetail(String featureType, Long businessId);

    /**
     * 查询关联应急设施。
     *
     * @param featureType 要素类型
     * @param businessId 业务ID
     * @return 关联应急设施
     */
    List<GisEmergencyFacilityVo> queryEmergencyFacilities(String featureType, Long businessId);
}
