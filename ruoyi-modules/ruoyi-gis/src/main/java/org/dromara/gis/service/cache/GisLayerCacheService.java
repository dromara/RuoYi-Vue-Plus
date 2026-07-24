package org.dromara.gis.service.cache;

import lombok.RequiredArgsConstructor;
import org.dromara.common.redis.utils.CacheUtils;
import org.dromara.gis.constant.GisCacheNames;
import org.dromara.gis.domain.vo.GisLayerVo;
import org.dromara.gis.mapper.GisLayerMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * GIS图层基础数据缓存服务。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisLayerCacheService {

    private final GisLayerMapper layerMapper;

    /**
     * 查询已发布基础图层列表。
     *
     * @return 已发布基础图层列表
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_LAYER_BASE, key = "'published'")
    public GisCacheListValue<GisLayerVo> selectPublishedBaseLayers() {
        return GisCacheListValue.of(Optional.ofNullable(layerMapper.selectPublishedLayers()).orElse(List.of()));
    }

    /**
     * 清空图层基础数据缓存。
     */
    public void clearAll() {
        CacheUtils.clear(GisCacheNames.GIS_LAYER_BASE);
    }
}
