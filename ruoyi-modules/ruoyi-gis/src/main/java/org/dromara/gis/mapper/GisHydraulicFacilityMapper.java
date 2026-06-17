package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;

/**
 * 河道水利设施Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisHydraulicFacilityMapper extends BaseMapperPlus<GisHydraulicFacility, GisHydraulicFacilityVo> {

    /**
     * 判断水利设施编号是否存在。
     *
     * @param facilityCode 水利设施编号
     * @param excludeId    排除的水利设施ID
     * @return true 表示存在
     */
    default boolean existsByFacilityCode(String facilityCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisHydraulicFacility.class)
            .eq(GisHydraulicFacility::getFacilityCode, facilityCode)
            .ne(excludeId != null, GisHydraulicFacility::getFacilityId, excludeId));
    }

    /**
     * 按河道统计水利设施数量。
     *
     * @param riverId 河道ID
     * @return 水利设施数量
     */
    default Long countByRiverId(Long riverId) {
        return selectCount(Wrappers.lambdaQuery(GisHydraulicFacility.class)
            .eq(GisHydraulicFacility::getRiverId, riverId));
    }
}
