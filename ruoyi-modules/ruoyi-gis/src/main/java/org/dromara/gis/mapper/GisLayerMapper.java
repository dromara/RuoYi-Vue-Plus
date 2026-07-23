package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisLayer;
import org.dromara.gis.domain.vo.GisLayerVo;

import java.util.List;

/**
 * GIS图层发布配置Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisLayerMapper extends BaseMapperPlus<GisLayer, GisLayerVo> {

    /**
     * 判断图层编码是否存在。
     *
     * @param layerCode 图层编码
     * @param excludeId 排除的图层ID
     * @return true 表示存在
     */
    default boolean existsByLayerCode(String layerCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisLayer.class)
            .eq(GisLayer::getLayerCode, layerCode)
            .ne(excludeId != null, GisLayer::getId, excludeId));
    }

    /**
     * 按图层编码查询图层。
     *
     * @param layerCode 图层编码
     * @return 图层
     */
    default GisLayerVo selectByLayerCode(String layerCode) {
        return selectVoOne(Wrappers.lambdaQuery(GisLayer.class)
            .eq(GisLayer::getLayerCode, layerCode));
    }

    /**
     * 查询已发布的图层列表。
     *
     * @return 已发布图层列表
     */
    default List<GisLayerVo> selectPublishedLayers() {
        return selectVoList(Wrappers.lambdaQuery(GisLayer.class)
            .eq(GisLayer::getPublished, true)
            .eq(GisLayer::getVisible, true)
            .orderByAsc(GisLayer::getSortOrder)
            .orderByAsc(GisLayer::getId));
    }

    /**
     * 查询可见图层列表。
     *
     * @return 可见图层列表
     */
    default List<GisLayerVo> selectVisibleLayers() {
        return selectVoList(Wrappers.lambdaQuery(GisLayer.class)
            .eq(GisLayer::getVisible, true)
            .orderByAsc(GisLayer::getSortOrder)
            .orderByAsc(GisLayer::getId));
    }
}
