package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisRiverOutfallTypeStatisticsVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisOutfallTargetTypeEnum;

import java.util.Collection;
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
     * 判断节点编号是否已被占用。
     *
     * @param outfallNodeCode 节点编号
     * @param excludeId       排除的排口ID
     * @return true 表示已存在
     */
    default boolean existsByOutfallNodeCode(String outfallNodeCode, Long excludeId) {
        if (StringUtils.isBlank(outfallNodeCode)) {
            return false;
        }
        return exists(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getOutfallNodeCode, StringUtils.trim(outfallNodeCode))
            .ne(excludeId != null, GisOutfall::getOutfallId, excludeId));
    }

    /**
     * 按排口编号查询排口基础信息，不受当前部门数据权限过滤。
     *
     * @param outfallCode 排口编号
     * @return 排口基础信息，未找到时返回 {@code null}
     */
    default GisOutfall selectByOutfallCode(String outfallCode) {
        List<GisOutfall> records = selectList(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getOutfallCode, outfallCode)
            .orderByAsc(GisOutfall::getOutfallId));
        return records.isEmpty() ? null : records.get(0);
    }

    /**
     * 按排口编号查询排口视图对象。
     *
     * @param outfallCode 排口编号
     * @return 排口视图对象，未找到时返回 {@code null}
     */
    default GisOutfallVo selectVoByOutfallCode(String outfallCode) {
        String code = StringUtils.trim(outfallCode);
        if (StringUtils.isBlank(code)) {
            return null;
        }
        List<GisOutfallVo> records = selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getOutfallCode, code)
            .orderByAsc(GisOutfall::getOutfallId));
        return records.isEmpty() ? null : records.get(0);
    }

    /**
     * 按排口名称查询排口基础信息，不受当前部门数据权限过滤。
     *
     * @param outfallName 排口名称
     * @return 排口基础信息，未找到时返回 {@code null}
     */
    default GisOutfall selectByOutfallName(String outfallName) {
        List<GisOutfall> records = selectList(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getOutfallName, outfallName)
            .orderByAsc(GisOutfall::getOutfallId));
        return records.isEmpty() ? null : records.get(0);
    }

    /**
     * 按所属对象统计排口数量。
     *
     * @param targetType 所属对象类型
     * @param targetId   所属对象ID
     * @return 排口数量
     */
    default Long countByTarget(String targetType, Long targetId) {
        if (targetType == null || targetId == null) {
            return 0L;
        }
        return selectCount(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getTargetType, targetType)
            .eq(GisOutfall::getTargetId, targetId));
    }

    /**
     * 按所属对象查询排口列表。
     *
     * @param targetType 所属对象类型
     * @param targetId   所属对象ID
     * @return 排口列表
     */
    default List<GisOutfallVo> selectByTarget(String targetType, Long targetId) {
        if (targetType == null || targetId == null) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getTargetType, targetType)
            .eq(GisOutfall::getTargetId, targetId));
    }

    /**
     * 按企业类所属对象（企业、公建、小区）查询排口列表。
     *
     * @param targetId 所属对象ID（排水户ID）
     * @return 排口列表
     */
    default List<GisOutfallVo> selectByEnterpriseTarget(Long targetId) {
        if (targetId == null) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
            .in(GisOutfall::getTargetType, GisOutfallTargetTypeEnum.enterpriseCodes())
            .eq(GisOutfall::getTargetId, targetId));
    }

    /**
     * 按企业类所属对象（企业、公建、小区）统计排口数量。
     *
     * @param targetId 所属对象ID（排水户ID）
     * @return 排口数量
     */
    default Long countByEnterpriseTarget(Long targetId) {
        if (targetId == null) {
            return 0L;
        }
        return selectCount(Wrappers.lambdaQuery(GisOutfall.class)
            .in(GisOutfall::getTargetType, GisOutfallTargetTypeEnum.enterpriseCodes())
            .eq(GisOutfall::getTargetId, targetId));
    }

    /**
     * 按所属对象ID查询排口列表，不限制所属对象类型。
     *
     * @param targetId 所属对象ID（排水户ID）
     * @return 排口列表，按排口编号、排口ID升序
     */
    default List<GisOutfallVo> selectByTargetId(Long targetId) {
        if (targetId == null) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getTargetId, targetId)
            .orderByAsc(GisOutfall::getOutfallCode, GisOutfall::getOutfallId));
    }

    /**
     * 按所属对象查询启用状态排口列表。
     *
     * @param targetType 所属对象类型
     * @param targetId   所属对象ID
     * @return 启用排口列表
     */
    default List<GisOutfallVo> selectEnabledByTarget(String targetType, Long targetId) {
        if (targetType == null || targetId == null) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getTargetType, targetType)
            .eq(GisOutfall::getTargetId, targetId)
            .eq(GisOutfall::getStatus, GisCommonStatusEnum.ENABLED.getCode())
            .orderByAsc(GisOutfall::getOutfallCode, GisOutfall::getOutfallId));
    }

    /**
     * 按节点编号集合查询启用且所属对象为企业类的排口列表。
     *
     * @param nodeCodes 节点编号集合
     * @return 启用排口列表，按排口编号、排口ID升序
     */
    default List<GisOutfallVo> selectEnabledDrainageUsersByNodeCodes(Collection<String> nodeCodes) {
        List<String> codes = nodeCodes == null ? List.of() : nodeCodes.stream()
            .filter(StringUtils::isNotBlank)
            .distinct()
            .toList();
        if (codes.isEmpty()) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
            .in(GisOutfall::getOutfallNodeCode, codes)
            .eq(GisOutfall::getStatus, GisCommonStatusEnum.ENABLED.getCode())
            .in(GisOutfall::getTargetType, GisOutfallTargetTypeEnum.enterpriseCodes())
            .orderByAsc(GisOutfall::getOutfallCode, GisOutfall::getOutfallId));
    }

    /**
     * 统计排口总数（不含已删除数据）。
     *
     * @return 排口总数
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select count(*)
        from gis_outfall
        where del_flag = '0'
        """)
    Long countTotal();

    /**
     * 按所属对象类型统计排口数量（不含已删除数据）。
     *
     * @param targetType 所属对象类型
     * @return 排口数量
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select count(*)
        from gis_outfall
        where target_type = #{targetType}
          and del_flag = '0'
        """)
    Long countByTargetType(@Param("targetType") String targetType);

    /**
     * 统计企业类排口按排口类型的数量（不含已删除数据）。
     * 企业类排口指所属对象类型为企业、公建、小区的排口。
     *
     * @param outfallType 排口类型
     * @param targetTypes 企业类所属对象类型编码集合
     * @return 排口数量
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        <script>
        select count(*)
        from gis_outfall
        where outfall_type = #{outfallType}
          and target_type in
          <foreach collection="targetTypes" item="targetType" open="(" separator="," close=")">
          #{targetType}
          </foreach>
          and del_flag = '0'
        </script>
        """)
    Long countEnterpriseOutfallByType(@Param("outfallType") String outfallType,
                                      @Param("targetTypes") Collection<String> targetTypes);

    /**
     * 按所属对象类型统计各排口类型数量（不含已删除数据）。
     *
     * @param targetType 所属对象类型
     * @return 各排口类型数量列表
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select outfall_type as outfallType, count(*) as outfallTotal
        from gis_outfall
        where target_type = #{targetType}
          and del_flag = '0'
        group by outfall_type
        order by outfallTotal desc, outfallType
        """)
    List<GisRiverOutfallTypeStatisticsVo> selectOutfallTypeTotalsByTargetType(@Param("targetType") String targetType);
}
