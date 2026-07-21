package org.dromara.gis.service;

import java.util.Map;

/**
 * HTTP设备上传Service接口。
 *
 * @author Liu Hao
 */
public interface IGisHttpDeviceUploadService {

    /**
     * 处理HTTP设备上传原始内容并返回协议响应。
     *
     * @param rawContent 原始内容
     * @return 协议响应
     */
    Map<String, Object> handleUpload(String rawContent);
}
