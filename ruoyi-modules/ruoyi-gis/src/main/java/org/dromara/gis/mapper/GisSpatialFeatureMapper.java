package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisSpatialFeature;
import org.dromara.gis.domain.vo.GisSpatialFeatureVo;

/**
 * GIS统一空间要素 数据层
 *
 * @author Liu Hao
 */
@Mapper
public interface GisSpatialFeatureMapper extends BaseMapperPlus<GisSpatialFeature, GisSpatialFeatureVo> {

    /**
     * 根据要素类型和业务ID查询空间要素。
     *
     * @param featureType 要素类型
     * @param businessId 业务ID
     * @return 空间要素
     */
    default GisSpatialFeature selectByBusiness(String featureType, Long businessId) {
        return this.lambda()
            .eq(GisSpatialFeature::getFeatureType, featureType)
            .eq(GisSpatialFeature::getBusinessId, businessId)
            .one();
    }
}
