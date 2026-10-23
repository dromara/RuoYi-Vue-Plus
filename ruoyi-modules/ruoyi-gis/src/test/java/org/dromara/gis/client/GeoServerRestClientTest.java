package org.dromara.gis.client;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.config.GeoServerProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GeoServer REST 客户端发布校验测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GeoServerRestClientTest {

    @TempDir
    Path workDir;

    private GeoServerRestClient client;
    private RestTemplate restTemplate;

    @BeforeEach
    void setUp() {
        GeoServerProperties properties = mock(GeoServerProperties.class);
        when(properties.getUrl()).thenReturn("http://localhost:8080/geoserver");
        when(properties.getUsername()).thenReturn("admin");
        when(properties.getPassword()).thenReturn("geoserver");
        restTemplate = mock(RestTemplate.class);
        client = new GeoServerRestClient(properties, restTemplate);
    }

    @Test
    void createShapefileDataStoreThrowsWhenFeatureTypeNotPublished() throws Exception {
        File zip = tempZip("layer1");
        // datastore 不存在（跳过删除），上传成功，但 FeatureType 未发布（持续 404）
        when(restTemplate.exchange(contains("/datastores/layer1.json"), eq(HttpMethod.GET), any(), eq(String.class)))
            .thenThrow(new HttpClientErrorException(HttpStatus.NOT_FOUND));
        when(restTemplate.exchange(contains("/file.shp"), eq(HttpMethod.PUT), any(HttpEntity.class), eq(String.class)))
            .thenReturn(new ResponseEntity<>("created", HttpStatus.CREATED));
        when(restTemplate.exchange(contains("/featuretypes/layer1.json"), eq(HttpMethod.GET), any(), eq(String.class)))
            .thenThrow(new HttpClientErrorException(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.createShapefileDataStore("nandaGIS", "layer1", zip))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("发布校验失败");
        // 上传 URL 须携带 configure=all 与 charset=UTF-8（中文字符集）
        org.mockito.ArgumentCaptor<String> urlCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(restTemplate).exchange(urlCaptor.capture(), eq(HttpMethod.PUT), any(HttpEntity.class), eq(String.class));
        assertThat(urlCaptor.getValue()).contains("/file.shp?configure=all&charset=UTF-8");
    }

    @Test
    void createShapefileDataStoreSucceedsWhenFeatureTypePublished() throws Exception {
        File zip = tempZip("layer2");
        when(restTemplate.exchange(contains("/datastores/layer2.json"), eq(HttpMethod.GET), any(), eq(String.class)))
            .thenThrow(new HttpClientErrorException(HttpStatus.NOT_FOUND));
        when(restTemplate.exchange(contains("/file.shp"), eq(HttpMethod.PUT), any(HttpEntity.class), eq(String.class)))
            .thenReturn(new ResponseEntity<>("created", HttpStatus.CREATED));
        when(restTemplate.exchange(contains("/featuretypes/layer2.json"), eq(HttpMethod.GET), any(), eq(String.class)))
            .thenReturn(new ResponseEntity<>("{}", HttpStatus.OK));

        assertThatCode(() -> client.createShapefileDataStore("nandaGIS", "layer2", zip))
            .doesNotThrowAnyException();
    }

    @Test
    void fetchLatLonBoundingBoxParsesWgs84Box() {
        when(restTemplate.exchange(contains("/featuretypes/layer3.json"), eq(HttpMethod.GET), any(), eq(String.class)))
            .thenReturn(new ResponseEntity<>("{\"featureType\":{\"name\":\"layer3\","
                + "\"latLonBoundingBox\":{\"minx\":118.2474857,\"maxx\":118.3283287,"
                + "\"miny\":32.1120721,\"maxy\":32.1867547,\"crs\":\"EPSG:4326\"}}}", HttpStatus.OK));

        double[] bbox = client.fetchLatLonBoundingBox("nandaGIS", "layer3");

        assertThat(bbox).containsExactly(118.2474857D, 32.1120721D, 118.3283287D, 32.1867547D);
    }

    @Test
    void fetchLatLonBoundingBoxThrowsWhenLayerMissing() {
        when(restTemplate.exchange(contains("/featuretypes/layer4.json"), eq(HttpMethod.GET), any(), eq(String.class)))
            .thenThrow(new HttpClientErrorException(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.fetchLatLonBoundingBox("nandaGIS", "layer4"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("layer4");
    }

    @Test
    void buildPreviewUrlEmbedsRealBboxAndEpsg4326() {
        String url = client.buildPreviewUrl("nandaGIS", "qj_hd",
            new double[]{118.247486D, 32.112072D, 118.328329D, 32.186755D});

        // bbox 为真实图层范围（WMS 1.1.0 顺序 minx,miny,maxx,maxy），不再是占位符
        assertThat(url).contains("layers=nandaGIS:qj_hd");
        assertThat(url).contains("bbox=118.247486,32.112072,118.328329,32.186755");
        assertThat(url).contains("srs=EPSG:4326");
        assertThat(url).doesNotContain("{bbox}");
        assertThat(url).startsWith("http://localhost:8080/geoserver/wms?");
    }

    @Test
    void buildPreviewUrlUsesPublicAddressInsteadOfInternalDockerHost() {
        GeoServerProperties properties = new GeoServerProperties();
        properties.setUrl("http://geoserver:8080/geoserver");
        properties.setPublicUrl("/geoserver/");
        GeoServerRestClient publicClient = new GeoServerRestClient(properties, restTemplate);

        String url = publicClient.buildPreviewUrl("nandaGIS", "layer",
            new double[]{118, 32, 119, 33});

        assertThat(url).startsWith("/geoserver/wms?");
        assertThat(url).doesNotContain("geoserver:8080");
    }

    private File tempZip(String name) throws Exception {
        File zip = workDir.resolve(name + ".zip").toFile();
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zip.toPath()))) {
            zos.putNextEntry(new ZipEntry(name + ".shp"));
            zos.write(new byte[10]);
            zos.closeEntry();
        }
        return zip;
    }
}
