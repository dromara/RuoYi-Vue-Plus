package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.gis.domain.GisSpatialFeature;
import org.dromara.gis.domain.bo.GisSpatialFeatureBo;
import org.dromara.gis.mapper.GisSpatialFeatureMapper;
import org.dromara.gis.service.IGisSpatialFeatureService;
import org.springframework.stereotype.Service;

/**
 * GIS统一空间要素 服务实现
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisSpatialFeatureServiceImpl implements IGisSpatialFeatureService {

    private final GisSpatialFeatureMapper spatialFeatureMapper;

    @Override
    public Boolean upsertByBusiness(GisSpatialFeatureBo bo) {
        GisSpatialFeature feature = MapstructUtils.convert(bo, GisSpatialFeature.class);
        GisSpatialFeature existing = spatialFeatureMapper.selectByBusiness(bo.getFeatureType(), bo.getBusinessId());
        if (existing == null) {
            return spatialFeatureMapper.insert(feature) > 0;
        }
        feature.setFeatureId(existing.getFeatureId());
        return spatialFeatureMapper.updateById(feature) > 0;
    }
}
