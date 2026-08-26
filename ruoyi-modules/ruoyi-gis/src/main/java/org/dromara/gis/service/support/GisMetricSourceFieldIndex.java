package org.dromara.gis.service.support;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * 指标配置来源字段索引构建器。
 *
 * <p>将指标配置按来源字段归一化后建立唯一映射；同一来源字段存在多条配置时，
 * 按展示顺序优先、同序按配置ID选择首条，规则与SQL返回顺序解耦。</p>
 *
 * @author Liu Hao
 */
public final class GisMetricSourceFieldIndex {

    private GisMetricSourceFieldIndex() {
    }

    /**
     * 构建来源字段到指标配置的映射。
     *
     * @param metrics   设备指标配置列表
     * @param normalize 来源字段归一化函数（如转大写、转小写）
     * @return 归一化来源字段到指标配置的有序映射，来源字段为空的配置不参与
     */
    public static Map<String, GisDeviceMetricConfigVo> build(List<GisDeviceMetricConfigVo> metrics,
                                                             UnaryOperator<String> normalize) {
        Map<String, GisDeviceMetricConfigVo> index = new LinkedHashMap<>();
        if (metrics == null || metrics.isEmpty()) {
            return index;
        }
        metrics.stream()
            .filter(metric -> metric != null && StringUtils.isNotBlank(metric.getSourceField()))
            .sorted(Comparator
                .comparing(GisDeviceMetricConfigVo::getDisplayOrder, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(GisDeviceMetricConfigVo::getMetricConfigId, Comparator.nullsLast(Comparator.naturalOrder())))
            .forEach(metric -> index.putIfAbsent(normalize.apply(metric.getSourceField()), metric));
        return index;
    }
}
