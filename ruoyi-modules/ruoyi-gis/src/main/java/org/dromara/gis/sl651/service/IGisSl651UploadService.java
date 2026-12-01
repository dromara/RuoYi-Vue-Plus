package org.dromara.gis.sl651.service;

import org.dromara.gis.sl651.protocol.GisSl651Frame;

import java.time.LocalDateTime;

/**
 * SL 651-2014 设备上传业务服务。
 *
 * @author Liu Hao
 */
public interface IGisSl651UploadService {

    /**
     * 处理一帧 SL 651-2014 设备报文。
     *
     * @param frame 完整报文帧
     * @return 处理结果
     */
    GisSl651HandleResult handle(GisSl651Frame frame);

    /**
     * 记录网络层无法解码的失败帧。
     *
     * @param rawContent  原始报文十六进制内容
     * @param errorMessage 错误信息
     * @param receiveTime 接收时间
     */
    void recordFrameFailure(String rawContent, String errorMessage, LocalDateTime receiveTime);
}
