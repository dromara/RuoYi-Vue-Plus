package org.dromara.layer.service;


import org.dromara.layer.domain.GisLayer;

/**
 * GeoServer 发布服务。
 *
 * @author gssong
 */
public interface IGeoServerPublishService {

    /**
     * 发布图层到 GeoServer。
     *
     * @param layer 图层配置
     */
    void publish(GisLayer layer);

    /**
     * 删除 GeoServer 中的图层数据存储。
     *
     * @param layer 图层配置
     */
    void remove(GisLayer layer);
}
