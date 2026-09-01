package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.vo.GisEmergencyPoolItemVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolOwnerTypeStatisticsVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;

import java.util.List;

/**
 * 应急池信息Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisEmergencyPoolMapper extends GisDeptDataPermissionMapper<GisEmergencyPool, GisEmergencyPoolVo> {

    /**
     * 按主键更新应急池信息并应用部门数据权限。
     *
     * @param entity 应急池信息
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisEmergencyPool entity);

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
     * 按应急池名称查询应急池基础信息，不受当前部门数据权限过滤。
     *
     * @param poolName 应急池名称
     * @return 应急池基础信息，未找到时返回 {@code null}
     */
    default GisEmergencyPool selectByPoolName(String poolName) {
        List<GisEmergencyPool> records = selectList(Wrappers.lambdaQuery(GisEmergencyPool.class)
            .eq(GisEmergencyPool::getPoolName, poolName)
            .orderByAsc(GisEmergencyPool::getPoolId));
        return records.isEmpty() ? null : records.get(0);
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

    /**
     * 按企业查询应急池列表。
     *
     * @param enterpriseId 企业ID
     * @return 应急池列表
     */
    default List<GisEmergencyPoolVo> selectByEnterpriseId(Long enterpriseId) {
        if (enterpriseId == null) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisEmergencyPool.class)
            .eq(GisEmergencyPool::getEnterpriseId, enterpriseId));
    }

    /**
     * 按归属类型统计应急池数量与容量（不含已删除数据）。
     *
     * @return 各归属类型统计列表
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select pool_owner_type as ownerType,
               count(*) as poolTotal,
               coalesce(sum(total_capacity), 0) as totalCapacity,
               coalesce(sum(available_capacity), 0) as availableCapacity
        from gis_emergency_pool
        where del_flag = '0'
        group by pool_owner_type
        """)
    List<GisEmergencyPoolOwnerTypeStatisticsVo> selectOwnerTypeStatistics();

    /**
     * 查询各应急池的名称、归属类型与容量明细（不含已删除数据）。
     *
     * @return 应急池明细列表
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select pool_name as poolName,
               pool_owner_type as ownerType,
               total_capacity as totalCapacity,
               available_capacity as availableCapacity
        from gis_emergency_pool
        where del_flag = '0'
        order by pool_owner_type, pool_id
        """)
    List<GisEmergencyPoolItemVo> selectPoolCapacityList();

    /**
     * 汇总应急池可用容量。
     *
     * @param bo 查询条件
     * @return 可用容量合计
     */
    default Double sumAvailableCapacity(GisDashboardQueryBo bo) {
        GisDashboardQueryBo query = bo == null ? new GisDashboardQueryBo() : bo;
        return selectList(Wrappers.lambdaQuery(GisEmergencyPool.class)
                .eq(query.getDeptId() != null, GisEmergencyPool::getDeptId, query.getDeptId())
                .eq(query.getEnterpriseId() != null, GisEmergencyPool::getEnterpriseId, query.getEnterpriseId()))
            .stream()
            .map(GisEmergencyPool::getAvailableCapacity)
            .filter(java.util.Objects::nonNull)
            .mapToDouble(Double::doubleValue)
            .sum();
    }
}
