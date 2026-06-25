package org.dromara.layer.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.oss.constant.OssConstant;
import org.dromara.layer.domain.GisLayer;
import org.dromara.layer.mapper.GisLayerMapper;
import org.dromara.layer.service.IGisGeoJsonService;
import org.dromara.layer.service.IGisShapefileService;
import org.dromara.layer.util.GeoJsonValidateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * GeoJSON 保存和校验服务实现。
 *
 * @author gssong
 */
@RequiredArgsConstructor
@Service
public class GisGeoJsonServiceImpl implements IGisGeoJsonService {

    private final GisLayerMapper gisLayerMapper;
    private final IGisShapefileService gisShapefileService;

    /**
     * 使用已上传 GeoJSON 虚拟路径。
     *
     * @param layer 图层配置
     * @param virtualPath GeoJSON 虚拟访问路径
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void useGeoJsonVirtualPath(GisLayer layer, String virtualPath) {
        Path sourcePath = resolveVirtualPath(virtualPath);
        try {
            String geoJson = Files.readString(sourcePath, StandardCharsets.UTF_8);
            GeoJsonValidateUtils.validateFeatureCollection(geoJson, layer.getGeometryType());
            if (StringUtils.isBlank(layer.getPublishShpPath())) {
                layer.setPublishShpPath(sourcePath.resolveSibling(layer.getLayerCode() + ".shp").toString());
            }
            gisShapefileService.convert(layer, sourcePath);
            layer.setPublished(false);
            gisLayerMapper.updateById(layer);
        } catch (Exception e) {
            if (e instanceof ServiceException serviceException) {
                throw serviceException;
            }
            throw new ServiceException("处理GeoJSON虚拟路径失败: " + e.getMessage());
        }
    }

    /**
     * 将本地文件虚拟访问路径解析为物理路径。
     *
     * @param virtualPath 虚拟访问路径
     * @return 本地物理路径
     */
    private Path resolveVirtualPath(String virtualPath) {
        if (StringUtils.isBlank(virtualPath)) {
            throw new ServiceException("GeoJSON虚拟路径不能为空");
        }
        String normalizedPath = virtualPath.replace('\\', '/');
        String resourcePath = OssConstant.LOCAL_RESOURCE_PATH + "/";
        int index = normalizedPath.indexOf(resourcePath);
        if (index < 0) {
            throw new ServiceException("GeoJSON虚拟路径不正确");
        }
        String tail = normalizedPath.substring(index + resourcePath.length());
        Path sourcePath = Path.of(OssConstant.LOCAL_RESOURCE_DIR, tail);
        if (!Files.exists(sourcePath)) {
            throw new ServiceException("GeoJSON文件不存在: " + sourcePath);
        }
        return sourcePath;
    }
}
