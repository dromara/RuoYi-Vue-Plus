package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMapLayerConfig;
import org.dromara.gis.domain.vo.GisMapLayerConfigVo;

import java.util.List;

/**
 * GIS地图图层配置Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMapLayerConfigMapper extends BaseMapperPlus<GisMapLayerConfig, GisMapLayerConfigVo> {

    /**
     * 判断图层编码是否存在。
     *
     * @param layerCode 图层编码
     * @param excludeId 排除的图层ID
     * @return true 表示存在
     */
    default boolean existsByLayerCode(String layerCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisMapLayerConfig.class)
            .eq(GisMapLayerConfig::getLayerCode, layerCode)
            .ne(excludeId != null, GisMapLayerConfig::getLayerId, excludeId));
    }

    /**
     * 查询启用图层列表。
     *
     * @return 启用图层列表
     */
    default List<GisMapLayerConfigVo> selectEnabledLayers() {
        return selectVoList(Wrappers.lambdaQuery(GisMapLayerConfig.class)
            .eq(GisMapLayerConfig::getStatus, "0")
            .orderByAsc(GisMapLayerConfig::getSortOrder)
            .orderByAsc(GisMapLayerConfig::getLayerId));
    }
}
