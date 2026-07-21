package org.dromara.gis.service.http;

import java.util.Map;

/**
 * HTTP设备上传适配器。
 *
 * @author Liu Hao
 */
public interface IGisHttpDeviceUploadAdapter {

    /**
     * 判断是否支持当前上传内容。
     *
     * @param context 上传上下文
     * @return true表示支持
     */
    boolean supports(GisHttpDeviceUploadContext context);

    /**
     * 处理当前上传内容。
     *
     * @param context 上传上下文
     * @return 协议响应
     */
    Map<String, Object> handle(GisHttpDeviceUploadContext context);
}
