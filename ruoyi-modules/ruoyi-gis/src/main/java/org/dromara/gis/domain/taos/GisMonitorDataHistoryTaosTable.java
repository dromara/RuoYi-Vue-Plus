package org.dromara.gis.domain.taos;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * GIS历史监测数据TDengine子表命名工具。
 *
 * @author Liu Hao
 */
public final class GisMonitorDataHistoryTaosTable {

    /** 禁止实例化子表命名工具。 */
    private GisMonitorDataHistoryTaosTable() {
    }

    /**
     * 根据设备编号和指标编码生成稳定的子表名称。
     *
     * @param deviceCode 设备编号
     * @param metricCode 指标编码
     * @return TDengine子表名称
     */
    public static String childTable(String deviceCode, String metricCode) {
        return "gis_mh_" + hash(deviceCode + "\u0000" + metricCode);
    }

    /** 计算子表名称哈希值。 */
    private static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 12);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256不可用", e);
        }
    }
}
