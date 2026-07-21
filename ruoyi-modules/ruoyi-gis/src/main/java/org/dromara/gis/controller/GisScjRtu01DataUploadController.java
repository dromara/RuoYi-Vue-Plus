package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import lombok.RequiredArgsConstructor;
import org.dromara.gis.service.IGisHttpDeviceUploadService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * SCJ-RTU01设备数据上传控制器。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/data")
public class GisScjRtu01DataUploadController {

    private final IGisHttpDeviceUploadService uploadService;

    /**
     * 接收SCJ-RTU01设备上传数据。
     *
     * @param rawContent 原始JSON内容
     * @return 设备协议响应
     */
    @SaIgnore
    @PostMapping("/upload")
    public Map<String, Object> upload(@RequestBody String rawContent) {
        return uploadService.handleUpload(rawContent);
    }
}
