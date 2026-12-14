package org.dromara.gis.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.dromara.common.core.utils.StringUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GeoJSON 工具类。
 *
 * <p>用于从边界 GeoJSON 字符串中识别几何类型，供河道（支持线/面两种几何）等
 * 需要在运行期区分几何形态的业务使用。仅做类型识别，不解析坐标，避免大边界串反复反序列化。</p>
 *
 * @author Liu Hao
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class GisGeoJsonUtil {

    /**
     * GeoJSON 类型字段提取表达式：优先匹配对象首字段，避免命中 properties 内的同名键。
     */
    private static final Pattern LEADING_TYPE_PATTERN =
        Pattern.compile("^\\s*\\{\\s*\"type\"\\s*:\\s*\"([A-Za-z]+)\"");

    /**
     * GeoJSON 类型字段提取表达式：兜底匹配任意位置的 type 键。
     */
    private static final Pattern ANY_TYPE_PATTERN = Pattern.compile("\"type\"\\s*:\\s*\"([A-Za-z]+)\"");

    /**
     * 从 GeoJSON 字符串中识别几何类型。
     *
     * @param geoJson 边界 GeoJSON 字符串
     * @return GeoJSON 几何类型（如 Point、LineString、MultiPolygon、GeometryCollection），无法识别返回 null
     */
    public static String resolveGeometryType(String geoJson) {
        if (StringUtils.isBlank(geoJson)) {
            return null;
        }
        Matcher leading = LEADING_TYPE_PATTERN.matcher(geoJson);
        if (leading.find()) {
            return leading.group(1);
        }
        Matcher any = ANY_TYPE_PATTERN.matcher(geoJson);
        return any.find() ? any.group(1) : null;
    }

    /**
     * 判断 GeoJSON 是否为线状几何。
     *
     * @param geoJson 边界 GeoJSON 字符串
     * @return 线状几何返回 true
     */
    public static boolean isLine(String geoJson) {
        String type = resolveGeometryType(geoJson);
        return "LineString".equals(type) || "MultiLineString".equals(type);
    }

    /**
     * 判断 GeoJSON 是否为面状几何。
     *
     * @param geoJson 边界 GeoJSON 字符串
     * @return 面状几何返回 true
     */
    public static boolean isPolygon(String geoJson) {
        String type = resolveGeometryType(geoJson);
        return "Polygon".equals(type) || "MultiPolygon".equals(type);
    }
}
