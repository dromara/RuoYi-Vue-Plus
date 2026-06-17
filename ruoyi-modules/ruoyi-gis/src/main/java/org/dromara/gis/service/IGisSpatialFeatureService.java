package org.dromara.gis.service;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.gis.domain.bo.GisSpatialFeatureBo;

/**
 * GIS空间要素Service接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface IGisSpatialFeatureService {

    /**
     * 按业务对象新增或更新空间要素。
     *
     * @param bo 空间要素业务对象
     * @return 是否处理成功
     */
    Boolean upsertByBusiness(GisSpatialFeatureBo bo);
}
