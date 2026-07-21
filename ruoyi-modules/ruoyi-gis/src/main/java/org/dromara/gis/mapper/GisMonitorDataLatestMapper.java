package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;

/**
 * GIS最新监测数据Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMonitorDataLatestMapper extends GisDeptDataPermissionMapper<GisMonitorDataLatest, GisMonitorDataLatestVo> {

    /**
     * 按主键更新最新监测数据并应用部门数据权限。
     *
     * @param entity 最新监测数据
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisMonitorDataLatest entity);

    /**
     * 按设备和指标编码查询最新数据。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @return 最新监测数据
     */
    default GisMonitorDataLatest selectByDeviceIdAndMetricCode(Long deviceId, String metricCode) {
        return selectOne(Wrappers.lambdaQuery(GisMonitorDataLatest.class)
            .eq(GisMonitorDataLatest::getDeviceId, deviceId)
            .eq(GisMonitorDataLatest::getMetricCode, metricCode));
    }

    /**
     * 按主键更新最新监测数据，不应用登录用户数据权限。
     *
     * @param entity 最新监测数据
     * @return 更新行数
     */
    default int updateLatestByIdWithoutDataPermission(GisMonitorDataLatest entity) {
        return update(entity, Wrappers.lambdaUpdate(GisMonitorDataLatest.class)
            .eq(GisMonitorDataLatest::getLatestId, entity.getLatestId()));
    }
}
