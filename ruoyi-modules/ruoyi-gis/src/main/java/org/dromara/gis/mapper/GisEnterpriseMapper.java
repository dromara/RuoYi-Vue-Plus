package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisParkEnterpriseStatisticsVo;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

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

    /**
     * 按排水户ID集合批量查询排水户视图对象。
     *
     * @param enterpriseIds 排水户ID集合
     * @return 排水户视图对象列表，按排水户编号、排水户名称、排水户ID升序
     */
    default List<GisEnterpriseVo> selectEnterpriseVoByIds(Collection<Long> enterpriseIds) {
        List<Long> ids = enterpriseIds == null ? List.of() : enterpriseIds.stream()
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisEnterprise.class)
            .in(GisEnterprise::getEnterpriseId, ids)
            .orderByAsc(GisEnterprise::getEnterpriseCode, GisEnterprise::getEnterpriseName, GisEnterprise::getEnterpriseId));
    }

    /**
     * 统计排水户总数（不含已删除数据）。
     *
     * @return 排水户总数
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select count(*)
        from gis_enterprise
        where del_flag = '0'
        """)
    Long countTotal();

    /**
     * 按排水户类型统计数量（不含已删除数据）。
     *
     * @param enterpriseType 排水户类型
     * @return 数量
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select count(*)
        from gis_enterprise
        where enterprise_type = #{enterpriseType}
          and del_flag = '0'
        """)
    Long countByEnterpriseType(@Param("enterpriseType") String enterpriseType);

    /**
     * 统计指定排水户类型以外的排水户数量（不含已删除数据）。
     *
     * @param enterpriseType 排除的排水户类型
     * @return 数量
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select count(*)
        from gis_enterprise
        where enterprise_type != #{enterpriseType}
          and del_flag = '0'
        """)
    Long countExcludingEnterpriseType(@Param("enterpriseType") String enterpriseType);

    /**
     * 按排水户等级统计指定排水户类型以外的数量（不含已删除数据）。
     *
     * @param drainageUserLevel 排水户等级
     * @param excludeType       排除的排水户类型
     * @return 数量
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select count(*)
        from gis_enterprise
        where drainage_user_level = #{drainageUserLevel}
          and enterprise_type != #{excludeType}
          and del_flag = '0'
        """)
    Long countByDrainageUserLevelExcludingType(@Param("drainageUserLevel") String drainageUserLevel,
                                               @Param("excludeType") String excludeType);

    /**
     * 按园区（部门）统计指定排水户类型的企业总数（不含已删除数据）。
     *
     * @param enterpriseType 排水户类型，空时统计全部类型
     * @return 各园区企业总数列表
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        <script>
        select dept_id as deptId, count(*) as enterpriseTotal
        from gis_enterprise
        where del_flag = '0'
          and dept_id is not null
          <if test="enterpriseType != null and enterpriseType != ''">
          and enterprise_type = #{enterpriseType}
          </if>
        group by dept_id
        order by enterpriseTotal desc, dept_id
        </script>
        """)
    List<GisParkEnterpriseStatisticsVo> selectParkEnterpriseTotals(@Param("enterpriseType") String enterpriseType);
}
