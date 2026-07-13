package org.dromara.gis.util;

/**
 * 墨卡托坐标转换工具类。
 * <p>
 * Web墨卡托 (EPSG:3857) 与 经纬度 (EPSG:4326) 互转。
 * 用于转换 GeoServer WFS 返回的墨卡托坐标。
 * </p>
 *
 * @author Liu Hao
 */
public class MercatorToLonLatUtil {

    /**
     * 地球周长的一半（米）。
     */
    private static final double EARTH_HALF = 20037508.34;

    /**
     * Web墨卡托 (EPSG:3857) 转 经纬度 (EPSG:4326)。
     *
     * @param x 墨卡托 X 坐标（米），如 13164533.25
     * @param y 墨卡托 Y 坐标（米），如 3786369.79
     * @return 经纬度数组 [经度, 纬度]
     */
    public static double[] toLonLat(double x, double y) {
        // 经度：线性转换
        double lon = x * 180.0 / EARTH_HALF;

        // 纬度：墨卡托投影反算
        double lat = 180.0 / Math.PI *
            (2 * Math.atan(Math.exp(y * Math.PI / EARTH_HALF)) - Math.PI / 2);

        return new double[]{lon, lat};
    }

    /**
     * 经纬度 (EPSG:4326) 转 Web墨卡托 (EPSG:3857)。
     *
     * @param lon 经度
     * @param lat 纬度
     * @return 墨卡托坐标数组 [X, Y]
     */
    public static double[] toMercator(double lon, double lat) {
        double x = lon * EARTH_HALF / 180.0;
        double y = EARTH_HALF / Math.PI *
            Math.log(Math.tan((90.0 + lat) * Math.PI / 360.0));

        return new double[]{x, y};
    }

    /**
     * 测试。
     */
    public static void main(String[] args) {
        // GeoServer 返回的墨卡托坐标
        double x = 1.31640701363E7;
        double y = 3786424.2079;

        double[] lonLat = toLonLat(x, y);
        System.out.println(String.format("墨卡托: (%.2f, %.2f)", x, y));
        System.out.println(String.format("经纬度: (%.6f, %.6f)", lonLat[0], lonLat[1]));

        // 反向验证
        double[] mercator = toMercator(lonLat[0], lonLat[1]);
        System.out.println(String.format("反向验证: (%.2f, %.2f)", mercator[0], mercator[1]));
    }
}
