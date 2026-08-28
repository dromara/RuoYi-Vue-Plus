package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.domain.vo.GisRiverOutfallStatisticsVo;
import org.dromara.gis.domain.vo.GisRiverVo;

import java.util.List;

/**
 * 河道基础信息Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisRiverMapper extends GisDeptDataPermissionMapper<GisRiver, GisRiverVo> {

    /**
     * 按主键更新河道基础信息并应用部门数据权限。
     *
     * @param entity 河道基础信息
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisRiver entity);

    /**
     * 判断河道编号是否存在。
     *
     * @param riverCode 河道编号
     * @param excludeId 排除的河道ID
     * @return true 表示存在
     */
    default boolean existsByRiverCode(String riverCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisRiver.class)
            .eq(GisRiver::getRiverCode, riverCode)
            .ne(excludeId != null, GisRiver::getRiverId, excludeId));
    }

    /**
     * 按河道名称查询河道基础信息，不受当前部门数据权限过滤。
     *
     * @param riverName 河道名称
     * @return 河道基础信息，未找到时返回 {@code null}
     */
    default GisRiver selectByRiverName(String riverName) {
        List<GisRiver> records = selectList(Wrappers.lambdaQuery(GisRiver.class)
            .eq(GisRiver::getRiverName, riverName)
            .orderByAsc(GisRiver::getRiverId));
        return records.isEmpty() ? null : records.get(0);
    }

    /**
     * 统计河道总数（不含已删除数据）。
     *
     * @return 河道总数
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select count(*)
        from gis_river
        where del_flag = '0'
        """)
    Long countTotal();

    /**
     * 统计各河道排口总数（不含已删除数据）。
     *
     * @param targetType 排口所属对象类型
     * @return 各河道排口总数列表，按排口总数降序
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "r.dept_id")
    })
    @Select("""
        select r.river_id as riverId, r.river_name as riverName, r.length as length, count(o.outfall_id) as outfallTotal
        from gis_river r
        left join gis_outfall o
          on o.target_type = #{targetType}
         and o.target_id = r.river_id
         and o.del_flag = '0'
        where r.del_flag = '0'
        group by r.river_id, r.river_name
        order by outfallTotal desc, r.river_id
        """)
    List<GisRiverOutfallStatisticsVo> selectRiverOutfallTotals(@Param("targetType") String targetType);
}
