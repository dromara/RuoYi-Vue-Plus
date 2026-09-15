package org.dromara.gis.pull;

/**
 * 设备主动拉取异常。
 *
 * <p>表示一次抓取整体失败，导致同一接入配置下的全部采集任务都置为失败。</p>
 *
 * @author Liu Hao
 */
public class GisDevicePullException extends RuntimeException {

    /**
     * 构造拉取异常。
     *
     * @param message 失败原因，会写入采集任务备注
     */
    public GisDevicePullException(String message) {
        super(message);
    }

    /**
     * 构造拉取异常。
     *
     * @param message 失败原因
     * @param cause   原始异常
     */
    public GisDevicePullException(String message, Throwable cause) {
        super(message, cause);
    }
}
