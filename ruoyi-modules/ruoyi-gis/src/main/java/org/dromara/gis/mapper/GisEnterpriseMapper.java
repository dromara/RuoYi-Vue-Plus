package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.vo.GisEnterpriseVo;

import java.util.List;

/**
 * 排水户基础信息Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisEnterpriseMapper extends GisDeptDataPermissionMapper<GisEnterprise, GisEnterpriseVo> {

    /**
     * 按排水户名称查询排水户基础信息，不受当前部门数据权限过滤。
     *
     * @param enterpriseName 排水户名称
     * @return 排水户基础信息，未找到时返回 {@code null}
     */
    default GisEnterprise selectByEnterpriseName(String enterpriseName) {
        List<GisEnterprise> records = selectList(Wrappers.lambdaQuery(GisEnterprise.class)
            .eq(GisEnterprise::getEnterpriseName, enterpriseName)
            .orderByAsc(GisEnterprise::getEnterpriseId));
        return records.isEmpty() ? null : records.get(0);
    }

    /**
     * 按排水户名称和排水户类型查询排水户基础信息，不受当前部门数据权限过滤。
     *
     * @param enterpriseName 排水户名称
     * @param enterpriseType 排水户类型
     * @return 排水户基础信息，未找到时返回 {@code null}
     */
    default GisEnterprise selectByEnterpriseNameAndType(String enterpriseName, String enterpriseType) {
        List<GisEnterprise> records = selectList(Wrappers.lambdaQuery(GisEnterprise.class)
            .eq(GisEnterprise::getEnterpriseName, enterpriseName)
            .eq(StringUtils.isNotBlank(enterpriseType), GisEnterprise::getEnterpriseType, enterpriseType)
            .orderByAsc(GisEnterprise::getEnterpriseId));
        return records.isEmpty() ? null : records.get(0);
    }

    /**
     * 按主键更新排水户基础信息并应用部门数据权限。
     *
     * @param entity 排水户基础信息
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisEnterprise entity);

    /**
     * 判断排水户编号是否存在。
     *
     * @param enterpriseCode 排水户编号
     * @param excludeId      排除的排水户ID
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
     * @param excludeId  排除的排水户ID
     * @return true 表示存在
     */
    default boolean existsByCreditCode(String creditCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisEnterprise.class)
            .eq(GisEnterprise::getCreditCode, creditCode)
            .ne(excludeId != null, GisEnterprise::getEnterpriseId, excludeId));
    }
}
