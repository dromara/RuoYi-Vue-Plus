package org.dromara.layer.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 本地文件存储属性
 *
 * @author gssong
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "gis.file")
public class LocalFileProperties {

    /**
     * 文件存储类型 local为本地
     */
    private String storageType;

    /**
     * 网关地址
     */
    private String gatewayAddress;

    /**
     * 普通文件文件夹
     */
    private String filePath;

    /**
     * 成图文件夹
     */
    private String terraPath;

    /**
     * 文件图层文件夹
     */
    private String coveragePath;

    /**
     * GIS 文件夹
     */
    private String gisPath;

    /**
     * 宿主机侧资源根路径（与 Docker 数据卷在主机上映射的目录一致，用于在 ext1 中记录「原始路径」）。
     * 容器内实际读写仍使用 {@link org.dromara.common.oss.constant.OssConstant#LOCAL_RESOURCE_DIR}；
     * 未配置时不写入 ext1 的 originalPath。
     */
    private String originalResourceDir;

}
