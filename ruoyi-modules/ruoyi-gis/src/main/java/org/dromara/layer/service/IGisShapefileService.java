package org.dromara.layer.service;


import org.dromara.layer.domain.GisLayer;

import java.nio.file.Path;

/**
 * Shapefile 转换服务。
 *
 * @author gssong
 */
public interface IGisShapefileService {

    /**
     * 将图层源 GeoJSON 转换为 Shapefile。
     *
     * @param layer 图层配置
     * @param geoJsonPath 源 GeoJSON 物理路径
     */
    void convert(GisLayer layer, Path geoJsonPath);
}
