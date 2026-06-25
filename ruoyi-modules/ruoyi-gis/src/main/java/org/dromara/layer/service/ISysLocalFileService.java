package org.dromara.layer.service;

import org.dromara.system.domain.vo.SysOssVo;
import org.springframework.web.multipart.MultipartFile;

public interface ISysLocalFileService {
    /**
     * 上传文件到固定目录。
     * <p>
     * 该方法不会追加日期目录，也不会重命名文件；服务会在固定目录下追加一级 UUID 目录，
     * 适用于 GIS 等需要前后端、GeoServer 共享确定文件路径的场景。
     *
     * @param file 文件
     * @param folderPath 固定根目录，相对租户资源目录，例如 /gis；为空时使用 GIS 默认目录
     * @return 上传结果
     */
    SysOssVo uploadFixedPath(MultipartFile file, String folderPath);
}
