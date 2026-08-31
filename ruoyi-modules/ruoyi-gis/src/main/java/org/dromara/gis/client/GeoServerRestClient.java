package org.dromara.gis.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.config.GeoServerProperties;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Base64;

/**
 * GeoServer REST API 客户端。
 * <p>
 * 提供工作区管理、DataStore 创建、图层发布等 REST API 调用封装。
 * </p>
 *
 * @author Liu Hao
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GeoServerRestClient {

    private final GeoServerProperties properties;
    private final RestTemplate restTemplate;

    /**
     * 检查工作区是否存在。
     *
     * @param workspace 工作区名称
     * @return true 表示存在
     */
    public boolean existsWorkspace(String workspace) {
        String url = buildUrl("/rest/workspaces/" + workspace + ".json");
        try {
            HttpHeaders headers = createAuthHeaders();
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (RestClientException e) {
            log.debug("工作区 {} 不存在或查询失败: {}", workspace, e.getMessage());
            return false;
        }
    }

    /**
     * 创建工作区。
     *
     * @param workspace 工作区名称
     * @throws ServiceException 创建失败时抛出
     */
    public void createWorkspace(String workspace) {
        String url = buildUrl("/rest/workspaces");
        String body = "<workspace><name>" + workspace + "</name></workspace>";
        HttpHeaders headers = createAuthHeaders(MediaType.APPLICATION_XML);
        HttpEntity<String> entity = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new ServiceException("创建工作区失败: " + workspace + ", 状态码: " + response.getStatusCode());
            }
            log.info("工作区创建成功: {}", workspace);
        } catch (RestClientException e) {
            throw new ServiceException("创建工作区异常: " + workspace + ", " + e.getMessage(), e);
        }
    }

    /**
     * 确保工作区存在，不存在则创建。
     *
     * @param workspace 工作区名称
     */
    public void ensureWorkspaceExists(String workspace) {
        if (!existsWorkspace(workspace)) {
            log.info("工作区不存在，自动创建: {}", workspace);
            createWorkspace(workspace);
        }
    }

    /**
     * 上传 Shapefile ZIP 并创建 DataStore。
     * <p>
     * GeoServer 会自动解压 ZIP 并识别其中的 .shp 文件。
     * 如果 DataStore 已存在，会先删除再创建。
     * </p>
     *
     * @param workspace     工作区名称
     * @param datastoreName DataStore 名称（通常与图层名相同）
     * @param zipFile       Shapefile ZIP 文件
     * @throws ServiceException 上传失败时抛出
     */
    public void createShapefileDataStore(String workspace, String datastoreName, File zipFile) {
        // 先删除已存在的 DataStore（避免残留数据导致错误）
        deleteDataStoreIfExists(workspace, datastoreName);

        // 添加 configure=all 参数，让 GeoServer 自动配置 FeatureType 并发布图层
        String url = buildUrl("/rest/workspaces/" + workspace + "/datastores/" + datastoreName + "/file.shp?configure=all");
        try {
            log.info("上传 Shapefile: url={}, zipFile={}, size={} bytes", url, zipFile.getAbsolutePath(), zipFile.length());
            HttpHeaders headers = createAuthHeaders(MediaType.parseMediaType("application/zip"));
            byte[] fileContent = Files.readAllBytes(zipFile.toPath());
            HttpEntity<byte[]> entity = new HttpEntity<>(fileContent, headers);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.PUT, entity, String.class);
            if (!response.getStatusCode().is2xxSuccessful()) {
                String errorBody = response.getBody();
                log.error("创建 DataStore 失败: datastore={}, status={}, body={}", datastoreName, response.getStatusCode(), errorBody);
                throw new ServiceException("创建 DataStore 失败: " + datastoreName + ", 状态码: " + response.getStatusCode() + ", 错误: " + errorBody);
            }
            log.info("DataStore 创建成功: workspace={}, datastore={}", workspace, datastoreName);
        } catch (IOException e) {
            throw new ServiceException("读取 ZIP 文件失败: " + zipFile.getAbsolutePath(), e);
        } catch (RestClientException e) {
            log.error("创建 DataStore 异常: datastore={}, error={}", datastoreName, e.getMessage());
            throw new ServiceException("创建 DataStore 异常: " + datastoreName + ", " + e.getMessage(), e);
        }
    }

    /**
     * 检查 DataStore 是否存在。
     *
     * @param workspace     工作区名称
     * @param datastoreName DataStore 名称
     * @return true 表示存在
     */
    public boolean existsDataStore(String workspace, String datastoreName) {
        String url = buildUrl("/rest/workspaces/" + workspace + "/datastores/" + datastoreName + ".json");
        try {
            HttpHeaders headers = createAuthHeaders();
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (RestClientException e) {
            log.debug("DataStore {}:{} 不存在", workspace, datastoreName);
            return false;
        }
    }

    /**
     * 删除 DataStore（如果存在）。
     *
     * @param workspace     工作区名称
     * @param datastoreName DataStore 名称
     */
    public void deleteDataStoreIfExists(String workspace, String datastoreName) {
        if (existsDataStore(workspace, datastoreName)) {
            log.info("删除已存在的 DataStore: {}:{}", workspace, datastoreName);
            // 先删除关联的图层
            deleteLayer(workspace, datastoreName);
            // 再删除 DataStore（recurse=true 会递归删除关联资源）
            String url = buildUrl("/rest/workspaces/" + workspace + "/datastores/" + datastoreName + "?recurse=true");
            try {
                HttpHeaders headers = createAuthHeaders();
                HttpEntity<Void> entity = new HttpEntity<>(headers);
                ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.DELETE, entity, String.class);
                if (response.getStatusCode().is2xxSuccessful() || response.getStatusCode() == HttpStatus.NOT_FOUND) {
                    log.info("DataStore 删除成功: {}:{}", workspace, datastoreName);
                } else {
                    throw new ServiceException("删除 DataStore 失败: " + datastoreName
                        + ", 状态码: " + response.getStatusCode());
                }
            } catch (RestClientException e) {
                throw new ServiceException("删除 DataStore 异常: " + datastoreName + ", " + e.getMessage(), e);
            }
        }
    }

    /**
     * 检查图层是否存在。
     *
     * @param workspace 工作区名称
     * @param layerName 图层名称
     * @return true 表示存在
     */
    public boolean existsLayer(String workspace, String layerName) {
        String url = buildUrl("/rest/layers/" + workspace + ":" + layerName + ".json");
        try {
            HttpHeaders headers = createAuthHeaders();
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (RestClientException e) {
            log.debug("图层 {}:{} 不存在", workspace, layerName);
            return false;
        }
    }

    /**
     * 删除图层。
     *
     * @param workspace 工作区名称
     * @param layerName 图层名称
     * @throws ServiceException 删除失败时抛出
     */
    public void deleteLayer(String workspace, String layerName) {
        String url = buildUrl("/rest/layers/" + workspace + ":" + layerName);
        try {
            HttpHeaders headers = createAuthHeaders();
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.DELETE, entity, String.class);
            if (response.getStatusCode().is2xxSuccessful() || response.getStatusCode() == HttpStatus.NOT_FOUND) {
                log.info("图层删除成功或不存在: {}:{}", workspace, layerName);
            } else {
                throw new ServiceException("删除图层失败: " + layerName);
            }
        } catch (RestClientException e) {
            throw new ServiceException("删除图层异常: " + layerName + ", " + e.getMessage(), e);
        }
    }

    /**
     * 生成 WMS 预览 URL。
     *
     * @param workspace 工作区名称
     * @param layerName 图层名称
     * @param srs       坐标系（如 EPSG:4548）
     * @return 预览 URL（前端需替换 {bbox} 为实际范围）
     */
    public String buildPreviewUrl(String workspace, String layerName, String srs) {
        return String.format("%s/wms?service=WMS&version=1.1.0&request=GetMap" +
            "&layers=%s:%s&styles=&bbox={bbox}" +
            "&width=%d&height=%d&srs=%s&format=image/png&transparent=%b",
            properties.getUrl(),
            workspace,
            layerName,
            properties.getPreviewWidth() != null ? properties.getPreviewWidth() : 256,
            properties.getPreviewHeight() != null ? properties.getPreviewHeight() : 256,
            srs,
            properties.getPreviewTransparent() != null ? properties.getPreviewTransparent() : true
        );
    }

    /**
     * 构建完整 URL。
     *
     * @param path API 路径
     * @return 完整 URL
     */
    private String buildUrl(String path) {
        String baseUrl = properties.getUrl();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl + path;
    }

    /**
     * 创建带认证的请求头（默认 JSON Content-Type）。
     *
     * @return HttpHeaders
     */
    private HttpHeaders createAuthHeaders() {
        return createAuthHeaders(MediaType.APPLICATION_JSON);
    }

    /**
     * 创建带认证的请求头。
     *
     * @param contentType Content-Type
     * @return HttpHeaders
     */
    private HttpHeaders createAuthHeaders(MediaType contentType) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(contentType);
        String auth = properties.getUsername() + ":" + properties.getPassword();
        headers.set("Authorization", "Basic " + Base64.getEncoder().encodeToString(auth.getBytes()));
        return headers;
    }
}