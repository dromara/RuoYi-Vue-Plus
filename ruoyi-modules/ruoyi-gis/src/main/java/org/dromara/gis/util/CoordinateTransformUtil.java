package org.dromara.gis.util;

import lombok.extern.slf4j.Slf4j;
import org.dromara.gis.domain.bo.GisPipelineExcelBo;
import org.dromara.gis.domain.bo.PipelineNodeExcelBo;

import java.util.List;

/**
 * 坐标转换工具类。
 * <p>
 * CGCS2000 高斯-克吕格投影坐标转经纬度（WGS84）。
 * 使用标准投影反算公式，适用于 CGCS2000 / 3-degree Gauss-Kruger CM 117E（EPSG:4552）。
 * </p>
 *
 * @author Liu Hao
 */
@Slf4j
public class CoordinateTransformUtil {

    /**
     * CGCS2000 椭球参数。
     */
    private static final double A = 6378137.0;                        // 长半轴（米）
    private static final double F = 1.0 / 298.257222101;              // 扁率
    private static final double E2 = 2 * F - F * F;                   // 第一偏心率平方
    private static final double EE = E2 / (1 - E2);                   // 第二偏心率平方

    /**
     * 默认中央经线（117°E，适用于安徽/江苏地区）。
     */
    private static final double DEFAULT_L0 = 117.0;

    /**
     * 东偏移（500km）。
     */
    private static final double OFFSET_X = 500000.0;

    /**
     * 将投影坐标转换为经纬度（默认中央经线117°）。
     *
     * @param x 投影坐标 X（东坐标，米）
     * @param y 投影坐标 Y（北坐标，米）
     * @return 经纬度数组 [经度, 纬度]
     */
    public static double[] projectToLonLat(double x, double y) {
        return projectToLonLat(x, y, DEFAULT_L0);
    }

    /**
     * 将投影坐标转换为经纬度。
     * <p>
     * 高斯-克吕格投影反算公式（CGCS2000椭球）。
     * </p>
     *
     * @param x  投影坐标 X（东坐标，米）
     * @param y  投影坐标 Y（北坐标，米）
     * @param l0 中央经线（度）
     * @return 经纬度数组 [经度, 纬度]
     */
    public static double[] projectToLonLat(double x, double y, double l0) {
        // 去除东偏移
        double yProj = x - OFFSET_X;
        double xProj = y;

        // 计算底点纬度 Bf
        double bf = computeBf(xProj);

        // 计算辅助参数
        double sinBf = Math.sin(bf);
        double cosBf = Math.cos(bf);
        double tanBf = Math.tan(bf);

        double nf = A / Math.sqrt(1 - E2 * sinBf * sinBf);  // 卯酉圈曲率半径
        double mf = A * (1 - E2) / Math.pow(1 - E2 * sinBf * sinBf, 1.5);  // 子午圈曲率半径
        double etaf2 = EE * cosBf * cosBf;  // 第二偏心率平方乘以纬度余弦平方

        // 计算经差 l 和纬度差
        double t = tanBf;
        double t2 = t * t;
        double eta2 = etaf2;

        // 经差 l（弧度）
        double l = yProj / nf
            - yProj * yProj * yProj / (6 * nf * nf * nf) * (1 + 2 * t2 + eta2)
            + yProj * yProj * yProj * yProj * yProj / (120 * nf * nf * nf * nf * nf)
            * (5 + 28 * t2 + 24 * t2 * t2 + 6 * eta2 + 8 * eta2 * t2);

        // 纬度修正
        double db = -yProj * yProj / (2 * mf * nf) * t
            + yProj * yProj * yProj * yProj / (24 * mf * nf * nf * nf) * t * (5 + 3 * t2 + eta2 - 9 * eta2 * t2)
            - yProj * yProj * yProj * yProj * yProj * yProj / (720 * mf * nf * nf * nf * nf * nf)
            * t * (61 + 90 * t2 + 45 * t2 * t2);

        // 最终经纬度（度）
        double lon = Math.toDegrees(l) + l0;
        double lat = Math.toDegrees(bf + db);

        log.debug("坐标转换: x={}, y={}, L0={}° -> lon={}, lat={}", x, y, l0, lon, lat);

        return new double[]{lon, lat};
    }

    /**
     * 计算底点纬度（子午线弧长反算）。
     *
     * @param x 子午线弧长（北坐标）
     * @return 底点纬度（弧度）
     */
    private static double computeBf(double x) {
        // 子午线弧长公式系数
        double a0 = A * (1 - E2 / 4 - 3 * E2 * E2 / 64 - 5 * E2 * E2 * E2 / 256);
        double a2 = A * (3 * E2 / 8 + 3 * E2 * E2 / 32 + 45 * E2 * E2 * E2 / 1024) / 2;
        double a4 = A * (15 * E2 * E2 / 256 + 45 * E2 * E2 * E2 / 1024) / 4;
        double a6 = A * (35 * E2 * E2 * E2 / 3072) / 6;

        // 迭代求底点纬度
        double bf = x / a0;

        for (int i = 0; i < 10; i++) {
            double sin2Bf = Math.sin(2 * bf);
            double sin4Bf = Math.sin(4 * bf);
            double sin6Bf = Math.sin(6 * bf);

            double s = a0 * bf - a2 * sin2Bf + a4 * sin4Bf - a6 * sin6Bf;
            double newBf = bf + (x - s) / a0;

            if (Math.abs(newBf - bf) < 1e-12) {
                break;
            }
            bf = newBf;
        }

        return bf;
    }

    /**
     * 批量转换管点坐标。
     *
     * @param points 管点数据列表
     */
    public static void convertPointCoords(List<PipelineNodeExcelBo> points) {
        if (points == null || points.isEmpty()) {
            return;
        }
        log.info("批量转换管点坐标: count={}", points.size());
        for (PipelineNodeExcelBo point : points) {
            if (point.getX() != null && point.getY() != null) {
                double[] lonLat = projectToLonLat(point.getX(), point.getY());
                point.setX(lonLat[0]);
                point.setY(lonLat[1]);
            }
        }
    }

    /**
     * 批量转换管线坐标。
     *
     * @param pipelines 管线数据列表
     */
    public static void convertPipelineCoords(List<GisPipelineExcelBo> pipelines) {
        if (pipelines == null || pipelines.isEmpty()) {
            return;
        }
        log.info("批量转换管线坐标: count={}", pipelines.size());
        for (GisPipelineExcelBo pipeline : pipelines) {
            if (pipeline.getX1() != null && pipeline.getY1() != null) {
                double[] lonLat1 = projectToLonLat(pipeline.getX1(), pipeline.getY1());
                pipeline.setX1(lonLat1[0]);
                pipeline.setY1(lonLat1[1]);
            }
            if (pipeline.getX2() != null && pipeline.getY2() != null) {
                double[] lonLat2 = projectToLonLat(pipeline.getX2(), pipeline.getY2());
                pipeline.setX2(lonLat2[0]);
                pipeline.setY2(lonLat2[1]);
            }
        }
    }

    /**
     * 格式化经纬度。
     */
    public static String formatLonLat(double lon, double lat) {
        return String.format("%.6f, %.6f", lon, lat);
    }

    /**
     * 计算两点球面距离（米）。
     */
    public static double calculateDistance(double lon1, double lat1, double lon2, double lat2) {
        final double R = 6371000;
        double lat1Rad = Math.toRadians(lat1);
        double lat2Rad = Math.toRadians(lat2);
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(lat1Rad) * Math.cos(lat2Rad) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    /**
     * 度分秒转十进制度。
     */
    public static double dmsToDecimal(int degrees, int minutes, double seconds) {
        return degrees + minutes / 60.0 + seconds / 3600.0;
    }

    /**
     * 十进制度转度分秒。
     */
    public static double[] decimalToDms(double decimal) {
        int degrees = (int) decimal;
        double minutesDecimal = (decimal - degrees) * 60;
        int minutes = (int) minutesDecimal;
        double seconds = (minutesDecimal - minutes) * 60;
        return new double[]{degrees, minutes, seconds};
    }

    public static void main(String[] args) {
        System.out.println("=== CGCS2000 高斯-克吕格投影坐标转换 ===");
        System.out.println("中央经线: 117°E (EPSG:4552)\n");

        // 测试坐标
        double x = 620810.4483;
        double y = 3560053.721;

        double[] result = projectToLonLat(x, y);
        System.out.println(String.format("输入: X=%.4f, Y=%.4f", x, y));
        System.out.println(String.format("输出: 经度=%.6f, 纬度=%.6f", result[0], result[1]));
        System.out.println(String.format("格式: %s", formatLonLat(result[0], result[1])));
    }
}
