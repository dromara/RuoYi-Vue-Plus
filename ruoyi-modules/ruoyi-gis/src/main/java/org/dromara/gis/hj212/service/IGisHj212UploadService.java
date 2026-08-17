package org.dromara.gis.hj212.service;

import org.dromara.gis.hj212.protocol.GisHj212Frame;

import java.time.LocalDateTime;

/**
 * HJ212设备上传业务服务。
 *
 * @author Liu Hao
 */
public interface IGisHj212UploadService {

    /**
     * 处理一帧HJ212设备报文。
     *
     * @param frame 完整报文帧
     * @return 处理结果
     */
    GisHj212HandleResult handle(GisHj212Frame frame);

    /**
     * 记录网络层无法解码的失败帧。
     *
     * @param rawContent 原始报文
     * @param errorMessage 错误信息
     * @param receiveTime 接收时间
     */
    void recordFrameFailure(String rawContent, String errorMessage, LocalDateTime receiveTime);
}
