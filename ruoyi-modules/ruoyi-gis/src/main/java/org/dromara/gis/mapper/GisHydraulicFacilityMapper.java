package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;

import java.util.List;

/**
 * 河道水利设施Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisHydraulicFacilityMapper extends GisDeptDataPermissionMapper<GisHydraulicFacility, GisHydraulicFacilityVo> {

    /**
     * 按主键更新河道水利设施并应用部门数据权限。
     *
     * @param entity 河道水利设施
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisHydraulicFacility entity);

    /**
     * 按设施类型统计水利设施数量（不含已删除数据）。
     *
     * @param facilityType 设施类型
     * @return 设施数量
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select count(*)
        from gis_hydraulic_facility
        where facility_type = #{facilityType}
          and del_flag = '0'
        """)
    Long countByFacilityType(@Param("facilityType") String facilityType);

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
     * 按水利设施名称查询水利设施基础信息，不受当前部门数据权限过滤。
     *
     * @param facilityName 水利设施名称
     * @return 水利设施基础信息，未找到时返回 {@code null}
     */
    default GisHydraulicFacility selectByFacilityName(String facilityName) {
        List<GisHydraulicFacility> records = selectList(Wrappers.lambdaQuery(GisHydraulicFacility.class)
            .eq(GisHydraulicFacility::getFacilityName, facilityName)
            .orderByAsc(GisHydraulicFacility::getFacilityId));
        return records.isEmpty() ? null : records.get(0);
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

    /**
     * 按河道查询水利设施列表。
     *
     * @param riverId 河道ID
     * @return 水利设施列表
     */
    default List<GisHydraulicFacilityVo> selectByRiverId(Long riverId) {
        if (riverId == null) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisHydraulicFacility.class)
            .eq(GisHydraulicFacility::getRiverId, riverId));
    }
}
