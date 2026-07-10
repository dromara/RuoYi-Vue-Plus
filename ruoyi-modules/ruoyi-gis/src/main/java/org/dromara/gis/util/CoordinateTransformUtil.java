package org.dromara.gis.util;

import lombok.extern.slf4j.Slf4j;
import org.geotools.api.referencing.crs.CoordinateReferenceSystem;
import org.geotools.api.referencing.operation.MathTransform;
import org.geotools.geometry.jts.JTS;
import org.geotools.referencing.CRS;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;

import java.util.HashMap;
import java.util.Map;

/**
 * 坐标转换工具类。
 * <p>
 * 提供投影坐标与经纬度之间的转换功能。
 * 支持常见的坐标系如 EPSG:4548（CGCS2000 投影坐标）、EPSG:4326（WGS84 经纬度）等。
 * </p>
 *
 * @author Liu Hao
 */
@Slf4j
public class CoordinateTransformUtil {

    /**
     * 几何工厂。
     */
    private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory();

    /**
     * 坐标转换器缓存（避免重复创建）。
     */
    private static final Map<String, MathTransform> TRANSFORM_CACHE = new HashMap<>();

    /**
     * 将投影坐标转换为经纬度（WGS84）。
     * <p>
     * 例如：将 EPSG:4548（CGCS2000 投影坐标）转换为 EPSG:4326（WGS84 经纬度）。
     * </p>
     *
     * @param x         投影坐标 X（东向/东坐标）
     * @param y         投影坐标 Y（北向/北坐标）
     * @param sourceSrs 源坐标系（如 EPSG:4548）
     * @return 经纬度数组 [经度, 纬度]
     */
    public static double[] projectToLonLat(double x, double y, String sourceSrs) {
        return transform(x, y, sourceSrs, "EPSG:4326");
    }

    /**
     * 将经纬度转换为投影坐标。
     * <p>
     * 例如：将 EPSG:4326（WGS84 经纬度）转换为 EPSG:4548（CGCS2000 投影坐标）。
     * </p>
     *
     * @param lon       经度
     * @param lat       纬度
     * @param targetSrs 目标坐标系（如 EPSG:4548）
     * @return 投影坐标数组 [X, Y]
     */
    public static double[] lonLatToProject(double lon, double lat, String targetSrs) {
        return transform(lon, lat, "EPSG:4326", targetSrs);
    }

    /**
     * 通用坐标转换方法。
     *
     * @param x         源 X 坐标
     * @param y         源 Y 坐标
     * @param sourceSrs 源坐标系
     * @param targetSrs 目标坐标系
     * @return 转换后的坐标数组 [X, Y]
     */
    public static double[] transform(double x, double y, String sourceSrs, String targetSrs) {
        try {
            MathTransform transform = getTransform(sourceSrs, targetSrs);

            // 创建源坐标点
            Point sourcePoint = GEOMETRY_FACTORY.createPoint(new Coordinate(x, y));

            // 使用 JTS 工具类执行转换
            Point targetPoint = (Point) JTS.transform(sourcePoint, transform);

            log.debug("坐标转换: {} -> {}, ({}, {}) -> ({}, {})",
                sourceSrs, targetSrs, x, y, targetPoint.getX(), targetPoint.getY());

            return new double[]{targetPoint.getX(), targetPoint.getY()};
        } catch (Exception e) {
            log.error("坐标转换失败: sourceSrs={}, targetSrs={}, x={}, y={}", sourceSrs, targetSrs, x, y, e);
            throw new RuntimeException("坐标转换失败: " + e.getMessage(), e);
        }
    }

    /**
     * 批量将投影坐标转换为经纬度。
     *
     * @param coords    坐标数组，每个元素为 [x, y]
     * @param sourceSrs 源坐标系
     * @return 经纬度数组，每个元素为 [经度, 纬度]
     */
    public static double[][] batchProjectToLonLat(double[][] coords, String sourceSrs) {
        if (coords == null || coords.length == 0) {
            return new double[0][0];
        }

        double[][] result = new double[coords.length][2];
        for (int i = 0; i < coords.length; i++) {
            result[i] = projectToLonLat(coords[i][0], coords[i][1], sourceSrs);
        }
        return result;
    }

    /**
     * 获取或创建坐标转换器。
     *
     * @param sourceSrs 源坐标系
     * @param targetSrs 目标坐标系
     * @return MathTransform 转换器
     */
    private static MathTransform getTransform(String sourceSrs, String targetSrs) throws Exception {
        String cacheKey = sourceSrs + "->" + targetSrs;

        if (TRANSFORM_CACHE.containsKey(cacheKey)) {
            return TRANSFORM_CACHE.get(cacheKey);
        }

        // 解析坐标系
        CoordinateReferenceSystem sourceCrs = parseCrs(sourceSrs);
        CoordinateReferenceSystem targetCrs = parseCrs(targetSrs);

        // 创建转换器
        MathTransform transform = CRS.findMathTransform(sourceCrs, targetCrs, true);

        // 缓存
        TRANSFORM_CACHE.put(cacheKey, transform);

        log.info("创建坐标转换器: {} -> {}", sourceSrs, targetSrs);
        return transform;
    }

    /**
     * 解析坐标系字符串。
     *
     * @param srs 坐标系字符串（如 EPSG:4548）
     * @return CoordinateReferenceSystem
     */
    private static CoordinateReferenceSystem parseCrs(String srs) throws Exception {
        String epsgCode = srs.toUpperCase().replace("EPSG:", "");
        return CRS.decode("EPSG:" + epsgCode);
    }

    /**
     * 格式化经纬度为字符串。
     *
     * @param lon 经度
     * @param lat 纬度
     * @return 格式化字符串（如 "113.123456, 23.123456"）
     */
    public static String formatLonLat(double lon, double lat) {
        return String.format("%.6f, %.6f", lon, lat);
    }

    /**
     * 计算两点之间的距离（米）。
     * <p>
     * 使用 Haversine 公式计算球面距离。
     * </p>
     *
     * @param lon1 点1经度
     * @param lat1 点1纬度
     * @param lon2 点2经度
     * @param lat2 点2纬度
     * @return 距离（米）
     */
    public static double calculateDistance(double lon1, double lat1, double lon2, double lat2) {
        // 地球半径（米）
        final double EARTH_RADIUS = 6371000;

        // 转换为弧度
        double lat1Rad = Math.toRadians(lat1);
        double lat2Rad = Math.toRadians(lat2);
        double deltaLat = Math.toRadians(lat2 - lat1);
        double deltaLon = Math.toRadians(lon2 - lon1);

        // Haversine 公式
        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
            + Math.cos(lat1Rad) * Math.cos(lat2Rad)
            * Math.sin(deltaLon / 2) * Math.sin(deltaLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS * c;
    }

    /**
     * 度分秒格式转十进制度。
     * <p>
     * 例如：113°30'20" -> 113.505556
     * </p>
     *
     * @param degrees 度
     * @param minutes 分
     * @param seconds 秒
     * @return 十进制度
     */
    public static double dmsToDecimal(int degrees, int minutes, double seconds) {
        return degrees + minutes / 60.0 + seconds / 3600.0;
    }

    /**
     * 十进制度转度分秒格式。
     *
     * @param decimal 十进制度
     * @return 度分秒数组 [度, 分, 秒]
     */
    public static double[] decimalToDms(double decimal) {
        int degrees = (int) decimal;
        double minutesDecimal = (decimal - degrees) * 60;
        int minutes = (int) minutesDecimal;
        double seconds = (minutesDecimal - minutes) * 60;
        return new double[]{degrees, minutes, seconds};
    }

    public static void main(String[] args) {
        double x = 620334.1652;  // 东坐标
        double y = 3562230.804;  // 北坐标
        double[] lonLat = CoordinateTransformUtil.projectToLonLat(x, y, "EPSG:4548");
        System.out.println(lonLat[0]+"---"+lonLat[1]);
    }
}
