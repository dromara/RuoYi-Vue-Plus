package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;

import java.util.Collection;
import java.util.List;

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

    /**
     * 查询存在水质指标数据的最新增量，作为水质报警评估的候选 (设备, 指标) 组合。
     *
     * <p>用「有最新数据」而不是「设备类型为水质」来界定候选集合：指标配置由品牌与型号决定，
     * 而最新数据表直接反映「这台设备实际在上报这个指标」，不会把配了指标但从未上报的设备拉进来做空跑。</p>
     *
     * <p>用 {@code selectList} 而非 {@code selectVoList}：后者带部门数据权限，
     * 定时任务里没有登录用户，走数据权限会静默漏设备。</p>
     *
     * @param metricCodes 指标编码集合
     * @return 最新监测数据列表，只含设备与指标两个字段
     */
    default List<GisMonitorDataLatest> selectMetricPairs(Collection<String> metricCodes) {
        if (metricCodes == null || metricCodes.isEmpty()) {
            return List.of();
        }
        return selectList(Wrappers.lambdaQuery(GisMonitorDataLatest.class)
            .select(
                GisMonitorDataLatest::getDeviceId,
                GisMonitorDataLatest::getMetricCode
            )
            .in(GisMonitorDataLatest::getMetricCode, metricCodes)
            .orderByAsc(GisMonitorDataLatest::getDeviceId));
    }
}
