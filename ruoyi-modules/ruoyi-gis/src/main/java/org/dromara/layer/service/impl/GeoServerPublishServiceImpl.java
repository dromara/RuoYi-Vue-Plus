package org.dromara.layer.service.impl;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.Header;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.json.utils.JsonUtils;

import org.dromara.layer.domain.GisLayer;
import org.dromara.layer.mapper.GisLayerMapper;
import org.dromara.layer.properties.GeoServerProperties;
import org.dromara.layer.service.IGeoServerPublishService;
import org.geotools.data.shapefile.ShapefileDataStore;
import org.geotools.geometry.jts.ReferencedEnvelope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * GeoServer 发布服务实现。
 *
 * @author gssong
 */
@RequiredArgsConstructor
@Service
public class GeoServerPublishServiceImpl implements IGeoServerPublishService {

    private final GeoServerProperties geoServerProperties;
    private final GisLayerMapper gisLayerMapper;

    /**
     * 发布图层到 GeoServer。
     *
     * @param layer 图层配置
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(GisLayer layer) {
        Path shpPath = Path.of(layer.getPublishShpPath());
        if (!Files.exists(shpPath)) {
            throw new ServiceException("发布用Shapefile不存在");
        }
        String datastore = datastore(layer);
        ensureWorkspace(layer.getWorkspace());
        if (isHostOnlyPath(shpPath)) {
            publishZipShp(layer, shpPath, datastore, null);
        } else {
            String errorMessage = publishExternalShp(layer, shpPath, datastore);
            if (StrUtil.isNotBlank(errorMessage)) {
                publishZipShp(layer, shpPath, datastore, errorMessage);
            }
        }
        layer.setPublished(true);
        layer.setPreviewUrl(buildPreviewUrl(layer, shpPath));
        gisLayerMapper.updateById(layer);
    }

    /**
     * 删除 GeoServer 中的图层数据存储。
     *
     * @param layer 图层配置
     */
    @Override
    public void remove(GisLayer layer) {
        if (layer == null || StrUtil.isBlank(layer.getWorkspace()) || StrUtil.isBlank(layer.getLayerCode())) {
            return;
        }
        String url = baseUrl() + "/rest/workspaces/" + layer.getWorkspace()
            + "/datastores/" + datastore(layer) + "?recurse=true";
        try (HttpResponse response = request(url)
            .method(cn.hutool.http.Method.DELETE)
            .execute()) {
            if (response.getStatus() == 404) {
                return;
            }
            if (response.getStatus() < 200 || response.getStatus() >= 300) {
                throw new ServiceException("删除GeoServer图层失败: " + response.body());
            }
        }
    }

    /**
     * 判断 Shapefile 是否为 GeoServer 容器无法直接读取的宿主机本地路径。
     *
     * @param shpPath shp 文件路径
     * @return true 表示直接使用 ZIP 上传
     */
    private boolean isHostOnlyPath(Path shpPath) {
        String path = shpPath.toAbsolutePath().normalize().toString().replace('\\', '/');
        return path.startsWith("/Users/");
    }

    /**
     * 确保 GeoServer 工作区存在。
     *
     * @param workspace 工作区名称
     */
    private void ensureWorkspace(String workspace) {
        String url = baseUrl() + "/rest/workspaces.json";
        try (HttpResponse response = request(url).method(cn.hutool.http.Method.GET).execute()) {
            if (response.getStatus() < 200 || response.getStatus() >= 300) {
                throw new ServiceException("查询GeoServer工作区列表失败: " + response.body());
            }
            if (workspaceExists(response.body(), workspace)) {
                return;
            }
        }

        String body = """
            <workspace>
              <name>%s</name>
            </workspace>
            """.formatted(workspace);
        try (HttpResponse response = request(baseUrl() + "/rest/workspaces")
            .header(Header.CONTENT_TYPE, "application/xml")
            .body(body)
            .method(cn.hutool.http.Method.POST)
            .execute()) {
            if (response.getStatus() < 200 || response.getStatus() >= 300) {
                throw new ServiceException("创建GeoServer工作区失败: " + response.body());
            }
        }
    }

    /**
     * 判断工作区列表中是否存在指定工作区。
     *
     * @param body GeoServer 工作区列表 JSON
     * @param workspace 工作区名称
     * @return 是否存在
     */
    @SuppressWarnings("unchecked")
    private boolean workspaceExists(String body, String workspace) {
        Map<String, Object> result = JsonUtils.parseMap(body);
        Object workspacesObject = result.get("workspaces");
        if (!(workspacesObject instanceof Map<?, ?> workspacesMap)) {
            return false;
        }
        Object workspaceObject = workspacesMap.get("workspace");
        if (!(workspaceObject instanceof List<?> workspaceList)) {
            return false;
        }
        for (Object item : workspaceList) {
            if (item instanceof Map<?, ?> workspaceMap && workspace.equals(workspaceMap.get("name"))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 通过 GeoServer external.shp 接口发布已有 Shapefile。
     *
     * @param layer 图层配置
     * @param shpPath shp 文件路径
     */
    private String publishExternalShp(GisLayer layer, Path shpPath, String datastore) {
        String url = baseUrl() + "/rest/workspaces/" + layer.getWorkspace()
            + "/datastores/" + datastore + "/external.shp?configure=all";
        String fileUri = shpPath.toUri().toString();
        try (HttpResponse response = request(url)
            .header(Header.CONTENT_TYPE, "text/plain")
            .body(fileUri)
            .method(cn.hutool.http.Method.PUT)
            .execute()) {
            if (response.getStatus() < 200 || response.getStatus() >= 300) {
                return response.body();
            }
        }
        return null;
    }

    /**
     * 通过 GeoServer file.shp 接口上传 Shapefile ZIP。
     *
     * @param layer 图层配置
     * @param shpPath shp 文件路径
     * @param externalError external.shp 发布失败信息
     */
    private void publishZipShp(GisLayer layer, Path shpPath, String datastore, String externalError) {
        String url = baseUrl() + "/rest/workspaces/" + layer.getWorkspace()
            + "/datastores/" + datastore + "/file.shp?configure=all";
        try (HttpResponse response = request(url)
            .header(Header.CONTENT_TYPE, "application/zip")
            .body(zipShapefile(shpPath))
            .method(cn.hutool.http.Method.PUT)
            .execute()) {
            if (response.getStatus() < 200 || response.getStatus() >= 300) {
                String message = StrUtil.isBlank(externalError)
                    ? "发布GeoServer图层失败，file.shp失败: " + response.body()
                    : "发布GeoServer图层失败，external.shp失败: " + externalError + "，file.shp失败: " + response.body();
                throw new ServiceException(message);
            }
        }
    }

    /**
     * 压缩 Shapefile 文件组。
     *
     * @param shpPath shp 文件路径
     * @return ZIP 字节
     */
    private byte[] zipShapefile(Path shpPath) {
        String baseName = shpPath.getFileName().toString().replaceFirst("(?i)\\.shp$", "");
        List<String> suffixes = List.of(".shp", ".shx", ".dbf", ".prj");
        try (ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
             ZipOutputStream zipOutputStream = new ZipOutputStream(byteArrayOutputStream)) {
            for (String suffix : suffixes) {
                Path file = shpPath.resolveSibling(baseName + suffix);
                if (!Files.exists(file)) {
                    throw new ServiceException("Shapefile文件不存在: " + file);
                }
                zipOutputStream.putNextEntry(new ZipEntry(file.getFileName().toString()));
                Files.copy(file, zipOutputStream);
                zipOutputStream.closeEntry();
            }
            zipOutputStream.finish();
            return byteArrayOutputStream.toByteArray();
        } catch (IOException e) {
            throw new ServiceException("压缩Shapefile失败: " + e.getMessage());
        }
    }

    /**
     * 生成可直接打开的 WMS GetMap 预览地址。
     *
     * @param layer 图层配置
     * @param shpPath shp 文件路径
     * @return 预览地址
     */
    private String buildPreviewUrl(GisLayer layer, Path shpPath) {
        ReferencedEnvelope bounds = readBounds(shpPath);
        double minX = bounds.getMinX();
        double minY = bounds.getMinY();
        double maxX = bounds.getMaxX();
        double maxY = bounds.getMaxY();
        double paddingX = Math.max((maxX - minX) * 0.2, 0.01);
        double paddingY = Math.max((maxY - minY) * 0.2, 0.01);
        String bbox = format(minX - paddingX) + "," + format(minY - paddingY) + ","
            + format(maxX + paddingX) + "," + format(maxY + paddingY);
        return baseUrl() + "/" + layer.getWorkspace() + "/wms"
            + "?service=WMS"
            + "&version=1.1.0"
            + "&request=GetMap"
            + "&layers=" + typeName(layer)
            + "&bbox=" + bbox
            + "&width=" + previewWidth()
            + "&height=" + previewHeight()
            + "&srs=" + layer.getSrs()
            + "&format=image/png"
            + "&transparent=" + previewTransparent();
    }

    /**
     * 读取 Shapefile 边界。
     *
     * @param shpPath shp 文件路径
     * @return 边界
     */
    private ReferencedEnvelope readBounds(Path shpPath) {
        try {
            ShapefileDataStore dataStore = new ShapefileDataStore(shpPath.toUri().toURL());
            try {
                String typeName = dataStore.getTypeNames()[0];
                ReferencedEnvelope bounds = dataStore.getFeatureSource(typeName).getBounds();
                if (bounds == null || bounds.isEmpty()) {
                    throw new ServiceException("Shapefile边界为空，无法生成预览地址");
                }
                return bounds;
            } finally {
                dataStore.dispose();
            }
        } catch (Exception e) {
            if (e instanceof ServiceException serviceException) {
                throw serviceException;
            }
            throw new ServiceException("读取Shapefile边界失败: " + e.getMessage());
        }
    }

    private String format(double value) {
        return String.format(Locale.ROOT, "%.6f", value);
    }

    /**
     * 创建带 Basic Auth 的 HTTP 请求。
     *
     * @param url 请求地址
     * @return HTTP 请求对象
     */
    private HttpRequest request(String url) {
        String token = geoServerProperties.getUsername() + ":" + geoServerProperties.getPassword();
        return HttpRequest.of(url)
            .header(Header.AUTHORIZATION, "Basic " + Base64.encode(token, StandardCharsets.UTF_8))
            .timeout(30000);
    }

    /**
     * 获取标准化 GeoServer 根地址。
     *
     * @return GeoServer 根地址
     */
    private String baseUrl() {
        return StrUtil.removeSuffix(geoServerProperties.getUrl(), "/");
    }

    private String datastore(GisLayer layer) {
        return layer.getLayerCode() + "_store";
    }

    private String typeName(GisLayer layer) {
        return layer.getWorkspace() + ":" + layer.getLayerCode();
    }

    private Integer previewWidth() {
        return geoServerProperties.getPreviewWidth() == null ? 256 : geoServerProperties.getPreviewWidth();
    }

    private Integer previewHeight() {
        return geoServerProperties.getPreviewHeight() == null ? 256 : geoServerProperties.getPreviewHeight();
    }

    private Boolean previewTransparent() {
        return geoServerProperties.getPreviewTransparent() == null || geoServerProperties.getPreviewTransparent();
    }
}
