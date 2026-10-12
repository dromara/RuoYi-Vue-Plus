package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.gis.domain.GisWaterQualityThreshold;
import org.dromara.gis.domain.vo.GisWaterQualityThresholdVo;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 水质自适应阈值Mapper接口。
 *
 * <p>继承 {@link GisDeptDataPermissionMapper} 而非 {@code BaseMapperPlus}：
 * 阈值核查页是面向登录用户的查询页，必须按部门数据权限过滤，
 * 否则园区管理员会看到其他园区的设备阈值。</p>
 *
 * <p>⚠️ 数据权限只作用于 {@code selectVoPage} / {@code selectVoList} /
 * {@code selectById} / {@code selectByIds}。定时任务与判定链走的
 * {@link #selectByDeviceAndMetric} 用的是 {@code selectOne}，
 * <b>不带</b>数据权限——任务里没有登录上下文，带权限会静默漏设备。</p>
 *
 * @author Liu Hao
 */
@Mapper
public interface GisWaterQualityThresholdMapper
    extends GisDeptDataPermissionMapper<GisWaterQualityThreshold, GisWaterQualityThresholdVo> {

    /**
     * 按设备与指标查询当前有效阈值。
     *
     * <p>唯一键 {@code (device_id, metric_code)} 保证至多一条。</p>
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @return 阈值记录，不存在时返回null
     */
    default GisWaterQualityThreshold selectByDeviceAndMetric(Long deviceId, String metricCode) {
        if (deviceId == null || metricCode == null) {
            return null;
        }
        return selectOne(Wrappers.lambdaQuery(GisWaterQualityThreshold.class)
            .eq(GisWaterQualityThreshold::getDeviceId, deviceId)
            .eq(GisWaterQualityThreshold::getMetricCode, metricCode)
            .last("limit 1"));
    }

    /**
     * 按「设备ID + 指标编码」批量查询当前有效阈值的二级阈值 T2。
     *
     * <p>历史监测数据落在 TDengine、阈值在主库，两者无法联表；历史列表与导出需要按行回填 T2，
     * 逐行查询会产生 N+1 次查询，因此这里一次性按设备与指标取回后再在内存里对齐。</p>
     *
     * <p>用 {@code selectList} 而非 {@code selectVoList}：后者带部门数据权限，
     * 而历史数据存放在 TDengine、不受数据权限过滤，若回填走带权限的查询，
     * 同一条历史数据是否有 T2 会随登录用户的可见园区变化，语义不一致。</p>
     *
     * <p>只取设备ID、指标编码与 T2 三列；返回结果可能缺少某些组合，调用方应以「查不到」为 null。</p>
     *
     * @param deviceIds   设备ID集合
     * @param metricCodes 指标编码集合
     * @return 阈值记录列表
     */
    default List<GisWaterQualityThreshold> selectT2ByDeviceMetricPairs(Collection<Long> deviceIds,
                                                                        Collection<String> metricCodes) {
        if (deviceIds == null || deviceIds.isEmpty() || metricCodes == null || metricCodes.isEmpty()) {
            return List.of();
        }
        return selectList(Wrappers.lambdaQuery(GisWaterQualityThreshold.class)
            .select(
                GisWaterQualityThreshold::getDeviceId,
                GisWaterQualityThreshold::getMetricCode,
                GisWaterQualityThreshold::getT2
            )
            .in(GisWaterQualityThreshold::getDeviceId, deviceIds)
            .in(GisWaterQualityThreshold::getMetricCode, metricCodes));
    }

    /**
     * 判断某设备某指标是否已到重算时刻。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @param now 当前时刻
     * @return true 表示需要重算
     */
    default boolean isDue(Long deviceId, String metricCode, LocalDateTime now) {
        GisWaterQualityThreshold current = selectByDeviceAndMetric(deviceId, metricCode);
        return current == null
            || current.getNextCalcTime() == null
            || !current.getNextCalcTime().isAfter(now);
    }
}
