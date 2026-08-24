package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisRiver;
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
}
