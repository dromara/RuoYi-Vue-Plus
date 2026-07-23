package org.dromara.gis.service.support;

/**
 * GIS监测设备业务归属上下文。
 *
 * @param targetType 业务对象类型
 * @param targetId 业务对象ID
 * @param targetCode 业务对象编码
 * @param targetName 业务对象名称
 * @param enterpriseId 企业ID
 * @param enterpriseName 企业名称
 * @author Liu Hao
 */
public record GisMonitorTargetContext(
    String targetType,
    Long targetId,
    String targetCode,
    String targetName,
    Long enterpriseId,
    String enterpriseName
) {

    /**
     * 空归属上下文。
     *
     * @return 空归属上下文
     */
    public static GisMonitorTargetContext empty() {
        return new GisMonitorTargetContext(null, null, null, null, null, null);
    }
}
