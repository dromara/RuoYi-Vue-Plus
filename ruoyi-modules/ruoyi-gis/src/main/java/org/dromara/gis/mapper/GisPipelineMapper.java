package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.vo.GisPipelineVo;

/**
 * 管网基础信息Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisPipelineMapper extends GisDeptDataPermissionMapper<GisPipeline, GisPipelineVo> {

    /**
     * 按主键更新管网基础信息并应用部门数据权限。
     *
     * @param entity 管网基础信息
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisPipeline entity);

    /**
     * 判断管网编号是否存在。
     *
     * @param pipelineCode 管网编号
     * @param excludeId    排除的管网ID
     * @return true 表示存在
     */
    default boolean existsByPipelineCode(String pipelineCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisPipeline.class)
            .eq(GisPipeline::getPipelineCode, pipelineCode)
            .ne(excludeId != null, GisPipeline::getPipelineId, excludeId));
    }
}
