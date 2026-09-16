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
     *
     * <p>⚠️ 版本号从 v1 升到 v2：v1 时期缓存的值对象是 final 类，写进去不带类型信息、
     * 读不回来（阈值重算与报警评估全线失败）。改类型后必须换键名，否则 Redis 里的旧值
     * 仍会被读到——这也是本仓库各缓存名带版本号的用途。</p>
     *
     * <p>⚠️ 从 v2 升到 v3（新增 {@code device_abnormal_silence_minutes} 时）：缓存的值是整个
     * {@code GisWaterQualityAlgorithmParams} 对象，v2 时期写进去的那份<b>不含新键</b>；
     * 新代码把它读出来后，取值会走 {@code value()} 的兜底分支返回 0，于是静默窗口被当成
     * 「关闭」，新规则静默失效且不报任何错。凡「新增/重命名参数键」都必须同时升版本号。</p>
     */
    public static final String GIS_WATER_QUALITY_PARAM = "gis:water_quality_warning_param_v3#30m#10m#100";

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
