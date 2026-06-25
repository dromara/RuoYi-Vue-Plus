package org.dromara.layer.service;


import org.dromara.layer.domain.GisLayer;

/**
 * GeoJSON 保存和校验服务。
 *
 * @author gssong
 */
public interface IGisGeoJsonService {

    /**
     * 使用已上传的 GeoJSON 虚拟路径并转换为发布文件。
     *
     * @param layer 图层配置
     * @param virtualPath GeoJSON 虚拟访问路径
     */
    void useGeoJsonVirtualPath(GisLayer layer, String virtualPath);

}
