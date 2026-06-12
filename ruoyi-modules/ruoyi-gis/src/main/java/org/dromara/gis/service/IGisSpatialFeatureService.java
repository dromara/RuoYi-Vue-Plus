package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisSpatialFeatureBo;
import org.dromara.gis.domain.vo.GisSpatialFeatureVo;

import java.util.List;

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

    /**
     * 查询地图空间要素列表。
     *
     * @param bo 查询条件
     * @return 空间要素列表
     */
    List<GisSpatialFeatureVo> queryMapFeatures(GisSpatialFeatureBo bo);

    /**
     * 全局检索空间要素。
     *
     * @param keyword 关键词
     * @return 空间要素列表
     */
    List<GisSpatialFeatureVo> globalSearch(String keyword);
}
