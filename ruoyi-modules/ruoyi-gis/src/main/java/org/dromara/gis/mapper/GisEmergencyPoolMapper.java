package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;

/**
 * 应急池信息Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisEmergencyPoolMapper extends BaseMapperPlus<GisEmergencyPool, GisEmergencyPoolVo> {

    /**
     * 判断应急池编号是否存在。
     *
     * @param poolCode  应急池编号
     * @param excludeId 排除的应急池ID
     * @return true 表示存在
     */
    default boolean existsByPoolCode(String poolCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisEmergencyPool.class)
            .eq(GisEmergencyPool::getPoolCode, poolCode)
            .ne(excludeId != null, GisEmergencyPool::getPoolId, excludeId));
    }

    /**
     * 按企业统计应急池数量。
     *
     * @param enterpriseId 企业ID
     * @return 应急池数量
     */
    default Long countByEnterpriseId(Long enterpriseId) {
        return selectCount(Wrappers.lambdaQuery(GisEmergencyPool.class)
            .eq(GisEmergencyPool::getEnterpriseId, enterpriseId));
    }
}
