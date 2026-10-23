package org.dromara.gis.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * GeoServer 配置属性。
 *
 * @author Liu Hao
 */
@Data
@Component
@ConfigurationProperties(prefix = "gis.geoserver")
public class GeoServerProperties {

    /**
     * GeoServer 服务地址。
     */
    private String url;

    /**
     * 浏览器预览地址，可使用同源路径；未配置时沿用服务地址。
     */
    private String publicUrl;

    /**
     * 管理账号。
     */
    private String username;

    /**
     * 管理密码。
     */
    private String password;

    /**
     * 默认工作区。
     */
    private String workspace;



    /**
     * WMS 预览图宽度。
     */
    private Integer previewWidth;

    /**
     * WMS 预览图高度。
     */
    private Integer previewHeight;

    /**
     * WMS 预览图背景是否透明。
     */
    private Boolean previewTransparent;

    /**
     * 默认样式名称。
     */
    private String defaultStyle = "line";
}
