package org.dromara.gis.pull;

import org.dromara.gis.enums.GisDeviceCollectResultStatusEnum;

import java.util.List;

/**
 * 一次主动拉取的结果摘要。
 *
 * @param status         本次采集结果状态，取自 {@link GisDeviceCollectResultStatusEnum}
 * @param writtenCount   成功写入的指标值条数
 * @param unmatchedSites 平台返回但本侧未配置对应设备的站点标识
 * @param message        结果说明，失败时为失败原因
 * @author Liu Hao
 */
public record GisDevicePullResult(String status, int writtenCount, List<String> unmatchedSites, String message) {

    /**
     * 构造结果摘要并冻结站点列表。
     *
     * @param status 采集结果状态
     * @param writtenCount 写入条数
     * @param unmatchedSites 未匹配站点
     * @param message 结果说明
     */
    public GisDevicePullResult {
        unmatchedSites = unmatchedSites == null ? List.of() : List.copyOf(unmatchedSites);
    }

    /**
     * 判断本次采集是否成功。
     *
     * @return true 表示状态为成功
     */
    public boolean success() {
        return GisDeviceCollectResultStatusEnum.SUCCESS.getCode().equals(status);
    }
}
