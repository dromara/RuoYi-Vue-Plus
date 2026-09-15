package org.dromara.gis.pull;

/**
 * 平台侧确定性故障异常。
 *
 * <p>用于区分「外部平台自己坏了」与「我们这边配置/网络有问题」：前者重试无意义，
 * 只记 WARN 并把原因落到采集任务备注；后者记 ERROR 以便排查。
 * 例如目标平台的「废气 + 实时数据」组合在服务端就是坏的，会返回错误页而非数据。</p>
 *
 * @author Liu Hao
 */
public class GisDevicePullPlatformException extends GisDevicePullException {

    /**
     * 构造平台故障异常。
     *
     * @param message 平台返回的故障描述
     */
    public GisDevicePullPlatformException(String message) {
        super(message);
    }
}
