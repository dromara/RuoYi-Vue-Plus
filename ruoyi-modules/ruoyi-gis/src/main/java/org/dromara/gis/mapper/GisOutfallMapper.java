package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.enums.GisCommonStatusEnum;

import java.util.List;

/**
 * 排口信息Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisOutfallMapper extends GisDeptDataPermissionMapper<GisOutfall, GisOutfallVo> {

    /**
     * 按主键更新排口信息并应用部门数据权限。
     *
     * @param entity 排口信息
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisOutfall entity);

    /**
     * 判断排口编号是否存在。
     *
     * @param outfallCode 排口编号
     * @param excludeId   排除的排口ID
     * @return true 表示存在
     */
    default boolean existsByOutfallCode(String outfallCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getOutfallCode, outfallCode)
            .ne(excludeId != null, GisOutfall::getOutfallId, excludeId));
    }

    /**
     * 按企业统计排口数量。
     *
     * @param enterpriseId 企业ID
     * @return 排口数量
     */
    default Long countByEnterpriseId(Long enterpriseId) {
        return selectCount(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getEnterpriseId, enterpriseId));
    }

    /**
     * 按企业查询排口列表。
     *
     * @param enterpriseId 企业ID
     * @return 排口列表
     */
    default List<GisOutfallVo> selectByEnterpriseId(Long enterpriseId) {
        if (enterpriseId == null) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getEnterpriseId, enterpriseId));
    }

    /**
     * 按河道统计排口数量。
     *
     * @param riverId 河道ID
     * @return 排口数量
     */
    default Long countByRiverId(Long riverId) {
        return selectCount(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getRiverId, riverId));
    }

    /**
     * 按河道查询排口列表。
     *
     * @param riverId 河道ID
     * @return 排口列表
     */
    default List<GisOutfallVo> selectByRiverId(Long riverId) {
        if (riverId == null) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getRiverId, riverId)
            .eq(GisOutfall::getStatus, GisCommonStatusEnum.ENABLED.getCode())
            .orderByAsc(GisOutfall::getOutfallCode, GisOutfall::getOutfallId));
    }
}
