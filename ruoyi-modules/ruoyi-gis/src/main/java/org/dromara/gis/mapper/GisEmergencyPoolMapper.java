package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;

/**
 * GIS应急池 数据层
 *
 * @author Liu Hao
 */
@Mapper
public interface GisEmergencyPoolMapper extends BaseMapperPlus<GisEmergencyPool, GisEmergencyPoolVo> {

    /**
     * 判断应急池编号是否已存在。
     *
     * @param poolCode 应急池编号
     * @param poolId 排除的应急池ID
     * @return true 已存在，false 不存在
     */
    default boolean existsByPoolCode(String poolCode, Long poolId) {
        return this.lambda()
            .eq(GisEmergencyPool::getPoolCode, poolCode)
            .ne(poolId != null, GisEmergencyPool::getPoolId, poolId)
            .exists();
    }

    /**
     * 统计企业下应急池数量。
     *
     * @param enterpriseId 企业ID
     * @return 应急池数量
     */
    default long countByEnterpriseId(Long enterpriseId) {
        return this.lambda()
            .eq(GisEmergencyPool::getEnterpriseId, enterpriseId)
            .count();
    }
}
