package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.gis.domain.GisSpatialFeature;
import org.dromara.gis.domain.bo.GisSpatialFeatureBo;
import org.dromara.gis.domain.vo.GisSpatialFeatureVo;
import org.dromara.gis.mapper.GisSpatialFeatureMapper;
import org.dromara.gis.service.IGisSpatialFeatureService;
import org.springframework.stereotype.Service;

import java.util.List;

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

    @Override
    public List<GisSpatialFeatureVo> queryMapFeatures(GisSpatialFeatureBo bo) {
        LambdaQueryWrapper<GisSpatialFeature> lqw = QueryBuilder.lambda(GisSpatialFeature.class)
            .eqIfText(GisSpatialFeature::getFeatureType, bo.getFeatureType())
            .eqIfPresent(GisSpatialFeature::getDeptId, bo.getDeptId())
            .eqIfPresent(GisSpatialFeature::getEnterpriseId, bo.getEnterpriseId())
            .eqIfText(GisSpatialFeature::getStatus, bo.getStatus())
            .orderByAsc(GisSpatialFeature::getFeatureType)
            .orderByAsc(GisSpatialFeature::getFeatureName)
            .build();
        return spatialFeatureMapper.selectVoList(lqw);
    }

    @Override
    public List<GisSpatialFeatureVo> globalSearch(String keyword) {
        if (StringUtils.isBlank(keyword)) {
            return List.of();
        }
        LambdaQueryWrapper<GisSpatialFeature> lqw = QueryBuilder.lambda(GisSpatialFeature.class)
            .and(wrapper -> wrapper
                .like(GisSpatialFeature::getFeatureName, keyword)
                .or()
                .like(GisSpatialFeature::getFeatureCode, keyword)
                .or()
                .like(GisSpatialFeature::getAddress, keyword))
            .orderByAsc(GisSpatialFeature::getFeatureType)
            .orderByAsc(GisSpatialFeature::getFeatureName)
            .build();
        return spatialFeatureMapper.selectVoList(lqw);
    }
}
