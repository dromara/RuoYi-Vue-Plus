package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.vo.GisEnterpriseVo;

/**
 * 企业基础信息Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisEnterpriseMapper extends BaseMapperPlus<GisEnterprise, GisEnterpriseVo> {

    /**
     * 判断企业编号是否存在。
     *
     * @param enterpriseCode 企业编号
     * @param excludeId      排除的企业ID
     * @return true 表示存在
     */
    default boolean existsByEnterpriseCode(String enterpriseCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisEnterprise.class)
            .eq(GisEnterprise::getEnterpriseCode, enterpriseCode)
            .ne(excludeId != null, GisEnterprise::getEnterpriseId, excludeId));
    }

    /**
     * 判断统一社会信用代码是否存在。
     *
     * @param creditCode 统一社会信用代码
     * @param excludeId  排除的企业ID
     * @return true 表示存在
     */
    default boolean existsByCreditCode(String creditCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisEnterprise.class)
            .eq(GisEnterprise::getCreditCode, creditCode)
            .ne(excludeId != null, GisEnterprise::getEnterpriseId, excludeId));
    }
}
