package org.dromara.gis.service;

import java.util.Map;

/**
 * SCJ-RTU01设备上传Service接口。
 *
 * @author Liu Hao
 */
public interface IGisScjRtu01UploadService {

    /**
     * 处理设备上传原始JSON并返回设备协议响应。
     *
     * @param rawContent 原始JSON内容
     * @return 设备协议响应
     */
    Map<String, Object> handleUpload(String rawContent);
}
