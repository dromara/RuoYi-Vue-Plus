package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.gis.domain.GisWaterQualityThreshold;
import org.dromara.gis.domain.vo.GisWaterQualityThresholdVo;

import java.time.LocalDateTime;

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
