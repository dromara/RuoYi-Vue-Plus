package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisMarker;
import org.dromara.gis.domain.vo.GisMarkerVo;

/**
 * GIS用户标注点Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMarkerMapper extends GisDeptDataPermissionMapper<GisMarker, GisMarkerVo> {

    /**
     * 按主键更新GIS用户标注点并应用部门数据权限。
     *
     * @param entity GIS用户标注点
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisMarker entity);

    /**
     * 判断标注编号是否存在。
     *
     * @param markerCode 标注编号
     * @param excludeId  排除的标注点ID
     * @return true 表示存在
     */
    default boolean existsByMarkerCode(String markerCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisMarker.class)
            .eq(GisMarker::getMarkerCode, markerCode)
            .ne(excludeId != null, GisMarker::getMarkerId, excludeId));
    }
}
