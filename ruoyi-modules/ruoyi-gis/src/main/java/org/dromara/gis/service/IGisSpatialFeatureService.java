package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisSpatialFeatureBo;

/**
 * GIS统一空间要素 服务层
 *
 * @author Liu Hao
 */
public interface IGisSpatialFeatureService {

    /**
     * 按要素类型和业务ID写入或更新空间要素。
     *
     * @param bo 空间要素业务对象
     * @return true 操作成功，false 操作失败
     */
    Boolean upsertByBusiness(GisSpatialFeatureBo bo);
}
