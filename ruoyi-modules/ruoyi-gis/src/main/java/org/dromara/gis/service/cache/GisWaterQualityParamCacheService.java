package org.dromara.gis.service.cache;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.redis.utils.CacheUtils;
import org.dromara.gis.constant.GisCacheNames;
import org.dromara.gis.domain.GisWaterQualityWarningParam;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.mapper.GisWaterQualityWarningParamMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 水质报警规则算法参数缓存服务。
 *
 * <p>参数在评估链路里被高频读取，走缓存；改参数后由
 * {@link #clearAll()} 清理，即改即生效，不需要重启。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisWaterQualityParamCacheService {

    private final GisWaterQualityWarningParamMapper paramMapper;

    /**
     * 取生效的算法参数。
     *
     * @return 参数对象，永不返回null
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_WATER_QUALITY_PARAM, key = "'effective'")
    public GisWaterQualityAlgorithmParams selectEffectiveParams() {
        return GisWaterQualityAlgorithmParams.of(loadStoredValues());
    }

    /**
     * 从数据库加载参数取值。
     *
     * <p>三类脏数据都被跳过而不是抛异常，保证「表里有一行写坏」不会让整条评估链路停摆：
     * 未声明的参数键、无法解析为数值的值、以及作用域与键不匹配的行（例如把
     * {@code COD.tolerance_floor} 写成了全局行）。</p>
     *
     * @return 参数键到取值的映射
     */
    private Map<String, Double> loadStoredValues() {
        Map<String, Double> values = new LinkedHashMap<>();
        for (GisWaterQualityWarningParam param : paramMapper.selectAllParams()) {
            String key = composeKey(param);
            if (StringUtils.isBlank(key)) {
                continue;
            }
            if (!GisWaterQualityAlgorithmParams.isKnownKey(key)) {
                log.warn("水质报警算法参数表存在未声明的参数键，已忽略：{}", key);
                continue;
            }
            try {
                values.put(key, Double.valueOf(param.getParamValue().trim()));
            } catch (NumberFormatException | NullPointerException e) {
                log.warn("水质报警算法参数取值无法解析为数值，已回落默认值：{} = {}", key, param.getParamValue());
            }
        }
        return values;
    }

    /**
     * 组合参数键：全局参数直接用键，按指标参数加上指标前缀。
     *
     * @param param 参数记录
     * @return 组合键；作用域非法时返回null
     */
    private String composeKey(GisWaterQualityWarningParam param) {
        String metricCode = param.getMetricCode();
        String paramKey = param.getParamKey();
        if (StringUtils.isBlank(metricCode) || StringUtils.isBlank(paramKey)) {
            return null;
        }
        if (GisWaterQualityAlgorithmParams.METRIC_KEY_SEPARATOR.equals(metricCode)) {
            return null;
        }
        return "*".equals(metricCode)
            ? paramKey
            : GisWaterQualityAlgorithmParams.metricKey(metricCode, paramKey);
    }

    /**
     * 清空算法参数缓存。
     *
     * <p>改完参数必须调用本方法，否则最长要等一个缓存 TTL 才生效。</p>
     */
    public void clearAll() {
        CacheUtils.clear(GisCacheNames.GIS_WATER_QUALITY_PARAM);
    }
}
