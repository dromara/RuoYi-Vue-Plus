package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;

/**
 * GIS历史监测数据Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMonitorDataHistoryMapper extends GisDeptDataPermissionMapper<GisMonitorDataHistory, GisMonitorDataHistoryVo> {

    /**
     * 按主键更新历史监测数据并应用部门数据权限。
     *
     * @param entity 历史监测数据
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisMonitorDataHistory entity);

}
