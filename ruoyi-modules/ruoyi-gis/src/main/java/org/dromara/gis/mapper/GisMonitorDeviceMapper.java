package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 监测设备Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMonitorDeviceMapper extends GisDeptDataPermissionMapper<GisMonitorDevice, GisMonitorDeviceVo> {

    /**
     * 按主键更新监测设备并应用部门数据权限。
     *
     * @param entity 监测设备
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisMonitorDevice entity);

    /**
     * 统计监测设备总数（不含已删除数据）。
     *
     * @return 监测设备总数
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select count(*)
        from gis_monitor_device
        where del_flag = '0'
        """)
    Long countAll();

    /**
     * 按设备类型查询设备编号。
     *
     * <p>历史数据存放在 TDengine，无法与 MySQL 的 {@code gis_monitor_device} 关联查询，
     * 因此设备类型过滤先在主库解析成设备编号列表，再带到 TDengine 查询里做 {@code in} 匹配。</p>
     *
     * @param deviceType 设备类型，对应 {@code device_type} 中以英文逗号分隔的取值之一
     * @return 设备编号列表，按设备ID升序
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select device_code
        from gis_monitor_device
        where del_flag = '0'
          and device_code is not null
          and find_in_set(#{deviceType}, device_type)
        order by device_id
        """)
    List<String> selectDeviceCodesByDeviceType(@Param("deviceType") String deviceType);

    /**
     * 判断设备编号是否存在。
     *
     * @param deviceCode 设备编号
     * @param excludeId  排除的设备ID
     * @return true 表示存在
     */
    default boolean existsByDeviceCode(String deviceCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisMonitorDevice.class)
            .eq(GisMonitorDevice::getDeviceCode, deviceCode)
            .ne(excludeId != null, GisMonitorDevice::getDeviceId, excludeId));
    }

    /**
     * 按设备编号查询监测设备。
     *
     * @param deviceCode 设备编号
     * @return 监测设备
     */
    default GisMonitorDeviceVo selectByDeviceCode(String deviceCode) {
        return selectVoOne(Wrappers.lambdaQuery(GisMonitorDevice.class)
            .eq(GisMonitorDevice::getDeviceCode, deviceCode));
    }

    /**
     * 按设备编号批量查询监测设备。
     *
     * @param deviceCodes 设备编号集合
     * @return 监测设备列表
     */
    default List<GisMonitorDeviceVo> selectByDeviceCodes(Collection<String> deviceCodes) {
        if (deviceCodes == null || deviceCodes.isEmpty()) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisMonitorDevice.class)
            .in(GisMonitorDevice::getDeviceCode, deviceCodes)
            .orderByAsc(GisMonitorDevice::getDeviceId));
    }

    /**
     * 按设备名称 / 设备编码模糊匹配设备，用于把非表字段的筛选条件解析成设备ID集合。
     *
     * <p>两个条件都给出时为「与」关系。返回值可能为空——调用方必须把空集合
     * 当作「无命中」处理，<b>不能</b>退化成不加条件，否则筛选会静默失效并返回全量数据。</p>
     *
     * @param deviceName 设备名称，模糊匹配
     * @param deviceCode 设备编码，模糊匹配
     * @return 命中的监测设备列表
     */
    default List<GisMonitorDeviceVo> selectByDeviceNameOrCode(String deviceName, String deviceCode) {
        return selectVoList(Wrappers.lambdaQuery(GisMonitorDevice.class)
            .like(StringUtils.isNotBlank(deviceName), GisMonitorDevice::getDeviceName, deviceName)
            .like(StringUtils.isNotBlank(deviceCode), GisMonitorDevice::getDeviceCode, deviceCode)
            .orderByAsc(GisMonitorDevice::getDeviceId));
    }

    /**
     * 按设备ID批量查询监测设备的评估必需字段，且不应用数据权限。
     *
     * <p>刻意用 {@code selectList} 而非 {@code selectByIds}／{@code selectVoList}：
     * 后两者在 {@code GisDeptDataPermissionMapper} 上声明了 {@code @DataPermission}，
     * 会按当前登录用户的部门过滤。水质评估跑在定时任务里，没有登录用户，
     * 一旦走数据权限就会以「无上下文」的形态静默漏掉设备。</p>
     *
     * @param deviceIds 设备ID集合
     * @return 监测设备列表
     */
    default List<GisMonitorDevice> selectMonitorDevicesByIds(Collection<Long> deviceIds) {
        if (deviceIds == null || deviceIds.isEmpty()) {
            return List.of();
        }
        return selectList(Wrappers.lambdaQuery(GisMonitorDevice.class)
            .select(
                GisMonitorDevice::getDeviceId,
                GisMonitorDevice::getDeviceCode,
                GisMonitorDevice::getDeviceName,
                GisMonitorDevice::getDeviceBrand,
                GisMonitorDevice::getDeviceModel,
                GisMonitorDevice::getDeptId
            )
            .in(GisMonitorDevice::getDeviceId, deviceIds)
            .orderByAsc(GisMonitorDevice::getDeviceId));
    }

    /**
     * 采集时间不早于当前记录时更新设备最新采集时间。
     *
     * @param deviceId 设备ID
     * @param collectTime 采集时间
     * @return 更新行数
     */
    default int updateLastCollectTimeIfNewer(Long deviceId, LocalDateTime collectTime) {
        GisMonitorDevice update = new GisMonitorDevice();
        update.setLastCollectTime(collectTime);
        return update(update, Wrappers.lambdaUpdate(GisMonitorDevice.class)
            .eq(GisMonitorDevice::getDeviceId, deviceId)
            .and(wrapper -> wrapper
                .isNull(GisMonitorDevice::getLastCollectTime)
                .or()
                .le(GisMonitorDevice::getLastCollectTime, collectTime)));
    }

    /**
     * 查询用于健康状态刷新的设备字段。
     *
     * <p><b>刻意排除视频设备</b>：视频设备的在线与否由星流通道列表决定（见
     * {@link #selectVideoDevicesForStatusRefresh()}），它本来就不会有采集数据，
     * 若仍按「最新采集时间」判定，会在每次刷新时被反复打回离线，与视频扫描互相打架。</p>
     *
     * <p>排除条件必须带上 {@code device_type is null} 分支：{@code find_in_set} 遇到 NULL
     * 返回 NULL，而 {@code NULL = 0} 也不成立，直接写 {@code find_in_set(...) = 0}
     * 会把类型为空的设备一起漏掉。</p>
     *
     * @return 监测设备列表
     */
    default List<GisMonitorDevice> selectAllForHealthStatusRefresh() {
        return selectList(Wrappers.lambdaQuery(GisMonitorDevice.class)
            .select(
                GisMonitorDevice::getDeviceId,
                GisMonitorDevice::getHealthStatus,
                GisMonitorDevice::getLastCollectTime
            )
            .and(wrapper -> wrapper
                .isNull(GisMonitorDevice::getDeviceType)
                .or()
                .apply("find_in_set('VIDEO', device_type) = 0"))
            .orderByAsc(GisMonitorDevice::getDeviceId));
    }

    /**
     * 查询需要按星流通道刷新在线状态的视频设备。
     *
     * <p>只取启用且未删除的设备，返回整行是因为离线预警需要设备实体（名称、园区等）。
     * 用 {@code selectList} 而不是带 {@code @DataPermission} 的 VO 方法：
     * 定时任务没有登录上下文，走数据权限会拿不到任何行。</p>
     *
     * @return 视频设备列表
     */
    default List<GisMonitorDevice> selectVideoDevicesForStatusRefresh() {
        return selectList(Wrappers.lambdaQuery(GisMonitorDevice.class)
            .eq(GisMonitorDevice::getStatus, "0")
            .apply("find_in_set('VIDEO', device_type)")
            .orderByAsc(GisMonitorDevice::getDeviceId));
    }

    /**
     * 查询超过指定采集时间的启用设备。
     *
     * @param thresholdTime 离线阈值时间
     * @return 设备列表
     */
    default List<GisMonitorDeviceVo> selectDevicesLastCollectBefore(LocalDateTime thresholdTime) {
        return selectVoList(Wrappers.lambdaQuery(GisMonitorDevice.class)
            .eq(GisMonitorDevice::getStatus, "0")
            .and(wrapper -> wrapper
                .isNull(GisMonitorDevice::getLastCollectTime)
                .or()
                .lt(GisMonitorDevice::getLastCollectTime, thresholdTime))
            .orderByAsc(GisMonitorDevice::getDeviceId));
    }

    /**
     * 无数据权限上下文按设备ID更新健康状态。
     *
     * @param deviceId 设备ID
     * @param healthStatus 健康状态
     * @return 更新行数
     */
    default int updateHealthStatusByIdWithoutDataPermission(Long deviceId, String healthStatus) {
        GisMonitorDevice update = new GisMonitorDevice();
        update.setHealthStatus(healthStatus);
        return update(update, Wrappers.lambdaUpdate(GisMonitorDevice.class)
            .eq(GisMonitorDevice::getDeviceId, deviceId));
    }

    /**
     * 按看板条件统计设备总数。
     *
     * @param bo 查询条件
     * @return 设备总数
     */
    default Long countTotal(GisDashboardQueryBo bo) {
        return selectCount(buildDashboardWrapper(bo));
    }

    /**
     * 按健康状态统计设备数量。
     *
     * @param healthStatus 健康状态
     * @param bo 查询条件
     * @return 设备数量
     */
    default Long countByHealthStatus(String healthStatus, GisDashboardQueryBo bo) {
        return selectCount(buildDashboardWrapper(bo)
            .eq(StringUtils.isNotBlank(healthStatus), GisMonitorDevice::getHealthStatus, healthStatus));
    }

    /**
     * 统计异常设备数量。
     *
     * @param bo 查询条件
     * @return 异常设备数量
     */
    default Long countAbnormal(GisDashboardQueryBo bo) {
        return selectCount(buildDashboardWrapper(bo)
            .in(GisMonitorDevice::getHealthStatus, "OFFLINE", "FAULT"));
    }

    /**
     * 构建看板设备查询条件。
     *
     * @param bo 查询条件
     * @return 查询条件
     */
    default LambdaQueryWrapper<GisMonitorDevice> buildDashboardWrapper(GisDashboardQueryBo bo) {
        GisDashboardQueryBo query = bo == null ? new GisDashboardQueryBo() : bo;
        return Wrappers.lambdaQuery(GisMonitorDevice.class)
            .eq(query.getDeptId() != null, GisMonitorDevice::getDeptId, query.getDeptId())
            .apply(StringUtils.isNotBlank(query.getDeviceType()), "find_in_set({0}, device_type)", query.getDeviceType());
    }
}
