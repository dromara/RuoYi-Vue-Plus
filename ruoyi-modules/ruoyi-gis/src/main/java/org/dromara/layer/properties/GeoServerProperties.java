package org.dromara.layer.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * GeoServer 配置。
 *
 * @author gssong
 */
@Data
@Component
@ConfigurationProperties(prefix = "gis.geoserver")
public class GeoServerProperties {

    /**
     * GeoServer 服务地址。
     */
    private String url = "http://127.0.0.1:18082/geoserver";

    /**
     * 管理账号。
     */
    private String username = "admin";

    /**
     * 管理密码。
     */
    private String password = "muniu@2022";

    /**
     * 默认工作区。
     */
    private String workspace = "uav";

    /**
     * 默认坐标系。
     */
    private String defaultSrs = "EPSG:4326";

    /**
     * WMS 预览图宽度。
     */
    private Integer previewWidth = 256;

    /**
     * WMS 预览图高度。
     */
    private Integer previewHeight = 256;

    /**
     * WMS 预览图背景是否透明。
     */
    private Boolean previewTransparent = true;
}
