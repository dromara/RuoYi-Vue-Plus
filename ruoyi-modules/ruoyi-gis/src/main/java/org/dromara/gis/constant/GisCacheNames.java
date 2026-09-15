package org.dromara.gis.constant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * GIS缓存名称常量。
 *
 * @author Liu Hao
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class GisCacheNames {

    /**
     * 设备接入配置缓存。
     */
    public static final String GIS_DEVICE_ACCESS_CONFIG = "gis:device_access_config#30m#10m#200";

    /**
     * 设备指标配置缓存。
     */
    public static final String GIS_DEVICE_METRIC_CONFIG = "gis:device_metric_config_v2#30m#10m#1000";

    /**
     * 预警规则缓存。
     */
    public static final String GIS_WARNING_RULE = "gis:warning_rule_v2#10m#5m#1000";

    /**
     * 水质报警规则算法参数缓存。
     *
     * <p>参数在评估链路里被高频读取（每个采样点每条规则都要取值），必须缓存；
     * 同时提供显式清理入口，改完参数清缓存即生效，不需要重启。</p>
     */
    public static final String GIS_WATER_QUALITY_PARAM = "gis:water_quality_warning_param_v1#30m#10m#100";

    /**
     * MQTT Topic规则缓存。
     */
    public static final String GIS_MQTT_TOPIC_RULE = "gis:mqtt_topic_rule_v1#10m#0#100#1";

    /**
     * 图层基础数据缓存。
     */
    public static final String GIS_LAYER_BASE = "gis:layer_base_v2#10m#5m#100";

    /**
     * 看板短时缓存。
     */
    public static final String GIS_DASHBOARD_SHORT = "gis:dashboard_short_v2#30s#0#500#0";

    /**
     * 地图周边候选池缓存。
     */
    public static final String GIS_MAP_NEARBY_CANDIDATE = "gis:map_nearby_candidate_v2#2m#0#500#0";
}
