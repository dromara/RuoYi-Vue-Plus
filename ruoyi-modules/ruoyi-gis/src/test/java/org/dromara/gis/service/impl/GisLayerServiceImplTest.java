package org.dromara.gis.service.impl;

import cn.hutool.core.io.FileUtil;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.client.GeoServerRestClient;
import org.dromara.gis.config.GeoServerProperties;
import org.dromara.gis.domain.GisLayer;
import org.dromara.gis.domain.GisUserLayerPreference;
import org.dromara.gis.domain.bo.PipelineNodeExcelBo;
import org.dromara.gis.domain.bo.GisMapLayerPreferenceBo;
import org.dromara.gis.domain.bo.GisShpImportBo;
import org.dromara.gis.domain.vo.GisLayerVo;
import org.dromara.gis.domain.vo.GisUserLayerPreferenceVo;
import org.dromara.gis.domain.vo.ShpImportResultVo;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisLayerMapper;
import org.dromara.gis.mapper.GisMarkerMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisUserLayerPreferenceMapper;
import org.dromara.gis.service.IGisPipelineNodeService;
import org.dromara.gis.service.IGisPipelineService;
import org.dromara.gis.service.IGisRiverService;
import org.dromara.gis.service.cache.GisCacheListValue;
import org.dromara.gis.service.cache.GisLayerCacheService;
import org.dromara.gis.util.ShapefileTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS图层服务偏好测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisLayerServiceImplTest.TestConfig.class)
class GisLayerServiceImplTest {

    @jakarta.annotation.Resource
    private GisLayerMapper layerMapper;

    @jakarta.annotation.Resource
    private GisUserLayerPreferenceMapper preferenceMapper;

    @jakarta.annotation.Resource
    private GisLayerServiceImpl service;

    @jakarta.annotation.Resource
    private GisLayerCacheService layerCacheService;

    @jakarta.annotation.Resource
    private GeoServerRestClient geoServerClient;

    @jakarta.annotation.Resource
    private GeoServerProperties geoServerProperties;

    @jakarta.annotation.Resource
    private IGisPipelineService pipelineService;

    @jakarta.annotation.Resource
    private IGisPipelineNodeService pipelineNodeService;

    @jakarta.annotation.Resource
    private IGisRiverService riverService;

    @BeforeEach
    void setUp() {
        reset(layerMapper, preferenceMapper, layerCacheService,
            geoServerClient, geoServerProperties, pipelineService, pipelineNodeService);
    }

    @Test
    void queryPublishedLayersMergesCurrentUserPreferenceState() {
        GisLayerVo layer = layer(10L, "pipe_main", "主干管网");
        GisUserLayerPreferenceVo preference = new GisUserLayerPreferenceVo();
        preference.setLayerCode("pipe_main");
        preference.setVisible("0");

        when(layerCacheService.selectPublishedBaseLayers()).thenReturn(GisCacheListValue.of(List.of(layer)));
        when(preferenceMapper.selectByUserId(1001L)).thenReturn(List.of(preference));

        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(1001L);

            List<GisLayerVo> result = service.queryPublishedLayers();

            assertThat(result).hasSize(1);
            assertThat(result.getFirst().getPreferenceVisible()).isEqualTo("0");
            assertThat(layer.getPreferenceVisible()).isNull();
        }
    }

    @Test
    void saveLayerPreferenceUpsertsByCurrentUserAndLayerCode() {
        GisMapLayerPreferenceBo bo = new GisMapLayerPreferenceBo();
        bo.setLayerCode("pipe_main");
        bo.setVisible("0");
        GisLayerVo layer = layer(10L, "pipe_main", "主干管网");

        when(layerMapper.selectByLayerCode("pipe_main")).thenReturn(layer);
        when(preferenceMapper.selectByUserIdAndLayerCode(1001L, "pipe_main")).thenReturn(null);
        when(preferenceMapper.insert(any(GisUserLayerPreference.class))).thenReturn(1);

        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(1001L);

            assertThat(service.saveLayerPreference(bo)).isTrue();
        }

        verify(preferenceMapper).insert(any(GisUserLayerPreference.class));
    }

    @Test
    void deleteLayerAlsoDeletesPreferences() {
        GisLayerVo layer = layer(10L, "pipe_main", "主干管网");

        when(layerMapper.selectVoByIds(List.of(10L))).thenReturn(List.of(layer));
        when(layerMapper.deleteByIds(List.of(10L))).thenReturn(1);

        assertThat(service.deleteWithValidByIds(List.of(10L), true)).isTrue();

        verify(preferenceMapper).deleteByLayerCodes(List.of("pipe_main"));
    }

    @Test
    void saveValidationAllowsDuplicateLayerCode() {
        // 图层编码允许重复，保存校验不做唯一性判断
        org.dromara.gis.domain.bo.GisLayerBo bo = new org.dromara.gis.domain.bo.GisLayerBo();
        bo.setLayerCode("pipe_main");
        bo.setLayerName("重复编码图层");
        bo.setWorkspace("nandaGIS");

        // 走 updateByBo 校验链路，即使存在同编码记录也不抛“图层编码已存在”
        when(layerMapper.updateById(any(org.dromara.gis.domain.GisLayer.class))).thenReturn(1);
        when(layerMapper.exists(any())).thenReturn(true);

        assertThat(service.updateByBo(bo)).isTrue();
        verify(layerMapper, org.mockito.Mockito.never()).exists(any());
    }

    @Test
    void importShpPublishesFlatRenamedZipAndReturnsStatistics() throws Exception {
        // 构建一个 2 条管点的真实 SHP ZIP（1 条编码已存在）
        Path workDir = Files.createTempDirectory("shp-import-test");
        Map<String, Object> row1 = new HashMap<>();
        row1.put("x", 118.2746);
        row1.put("y", 32.1587);
        row1.put("z", 9.96);
        row1.put("text", "WS501556");
        row1.put("ground_ele", 1.0);
        Map<String, Object> row2 = new HashMap<>();
        row2.put("x", 118.2747);
        row2.put("y", 32.1588);
        row2.put("z", 13.16);
        row2.put("text", "WS501557");
        row2.put("ground_ele", 2.0);
        File zip = ShapefileTestSupport.buildPointZip(workDir, "qj_wsj_import", List.of(row1, row2));
        MockMultipartFile multipartFile = new MockMultipartFile("file", "qj_wsj_import.zip",
            "application/zip", Files.readAllBytes(zip.toPath()));

        when(pipelineNodeService.importShpNodes(anyList())).thenReturn(1);
        when(layerMapper.insert(any(GisLayer.class))).thenReturn(1);
        when(geoServerProperties.getDefaultStyle()).thenReturn("point");
        when(geoServerClient.fetchLatLonBoundingBox(any(), any())).thenReturn(new double[]{118.0, 32.0, 119.0, 33.0});
        when(geoServerClient.buildPreviewUrl(any(), any(), any())).thenReturn(
            "http://localhost:8080/geoserver/nandaGIS/wms?preview=true");
        // 导入结束后临时目录即被清理，需在调用时把上传的 ZIP 拷贝出来再断言
        Path[] capturedZip = new Path[1];
        org.mockito.Mockito.doAnswer(invocation -> {
            File uploaded = invocation.getArgument(2);
            capturedZip[0] = workDir.resolve("captured-publish.zip");
            Files.copy(uploaded.toPath(), capturedZip[0]);
            return null;
        }).when(geoServerClient).createShapefileDataStore(eq("nandaGIS"), eq("qj_wsj_import"), any(File.class));

        GisShpImportBo bo = shpBo("qj_wsj_import", "qj_wsj", null, "全椒县", null, "point");
        ShpImportResultVo result = service.importShpAndPublish(multipartFile, bo);

        assertThat(result.getDataType()).isEqualTo("point");
        assertThat(result.getTotal()).isEqualTo(2);
        assertThat(result.getImported()).isEqualTo(1);
        assertThat(result.getSkippedDuplicate()).isEqualTo(1);
        assertThat(result.getSkippedNoGeometry()).isZero();
        assertThat(result.getSkippedNoCode()).isZero();
        assertThat(result.getPublishUrl()).isNotBlank();
        verify(geoServerClient).ensureWorkspaceExists("nandaGIS");
        // 发布上传的是重打包后的平铺 ZIP：条目以图层名命名（GeoServer 发布图层名与 layerName 一致）
        assertThat(capturedZip[0]).isNotNull();
        try (java.util.zip.ZipFile publishZipFile = new java.util.zip.ZipFile(capturedZip[0].toFile())) {
            assertThat(publishZipFile.stream().map(java.util.zip.ZipEntry::getName))
                .isNotEmpty()
                .allMatch(name -> name.startsWith("qj_wsj_import."));
        }
        verify(layerMapper).insert(any(GisLayer.class));
        verify(layerCacheService).clearAll();

        FileUtil.del(workDir.toFile());
    }

    @Test
    void importShpPublishFailureRecordsLayerUnpublishedAndWarns() throws Exception {
        Path workDir = Files.createTempDirectory("shp-import-pubfail");
        Map<String, Object> row = new HashMap<>();
        row.put("x", 118.2746);
        row.put("y", 32.1587);
        row.put("z", 9.96);
        row.put("text", "WS501556");
        row.put("ground_ele", 1.0);
        File zip = ShapefileTestSupport.buildPointZip(workDir, "qj_wsj_fail", List.of(row));
        MockMultipartFile multipartFile = new MockMultipartFile("file", "qj_wsj_fail.zip",
            "application/zip", Files.readAllBytes(zip.toPath()));

        when(pipelineNodeService.importShpNodes(anyList())).thenReturn(1);
        when(geoServerProperties.getDefaultStyle()).thenReturn("point");
        org.mockito.Mockito.doThrow(new org.dromara.common.core.exception.ServiceException("GeoServer 图层发布校验失败"))
            .when(geoServerClient).createShapefileDataStore(any(), any(), any(File.class));

        ShpImportResultVo result = service.importShpAndPublish(multipartFile,
            shpBo("qj_wsj_fail", "qj_wsj_fail", null, "全椒县", "IMPORT_PUBLISH", "point"));

        // 发布失败不影响已入库数据：结果给出警告、不返回预览地址
        assertThat(result.getImported()).isEqualTo(1);
        assertThat(result.getPublishUrl()).isNull();
        assertThat(result.getWarnings()).anyMatch(w -> w.contains("发布失败"));
        // 图层记录仍落库，标记为未发布
        org.mockito.ArgumentCaptor<GisLayer> layerCaptor = org.mockito.ArgumentCaptor.forClass(GisLayer.class);
        verify(layerMapper).insert(layerCaptor.capture());
        assertThat(layerCaptor.getValue().getPublished()).isFalse();

        FileUtil.del(workDir.toFile());
    }

    @Test
    void importShpPublishOnlyFailsWhenPublishFails() throws Exception {
        Path workDir = Files.createTempDirectory("shp-import-onlyfail");
        Map<String, Object> row = new HashMap<>();
        row.put("x", 118.2746);
        row.put("y", 32.1587);
        row.put("z", 9.96);
        row.put("text", "WS501556");
        row.put("ground_ele", 1.0);
        File zip = ShapefileTestSupport.buildPointZip(workDir, "qj_wsj_onlyfail", List.of(row));
        MockMultipartFile multipartFile = new MockMultipartFile("file", "qj_wsj_onlyfail.zip",
            "application/zip", Files.readAllBytes(zip.toPath()));

        when(geoServerProperties.getDefaultStyle()).thenReturn("point");
        org.mockito.Mockito.doThrow(new org.dromara.common.core.exception.ServiceException("GeoServer 图层发布校验失败"))
            .when(geoServerClient).createShapefileDataStore(any(), any(), any(File.class));

        // 仅发布模式：发布失败直接报错
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.importShpAndPublish(multipartFile,
                shpBo("qj_wsj_onlyfail", "qj_wsj_onlyfail", null, null, "PUBLISH", "point")))
            .isInstanceOf(org.dromara.common.core.exception.ServiceException.class)
            .hasMessageContaining("发布校验失败");
        verify(layerMapper, org.mockito.Mockito.never()).insert(any(GisLayer.class));

        FileUtil.del(workDir.toFile());
    }

    @Test
    void importShpImportOnlySkipsPublishing() throws Exception {
        Path workDir = Files.createTempDirectory("shp-import-only");
        Map<String, Object> row = new HashMap<>();
        row.put("x", 118.2746);
        row.put("y", 32.1587);
        row.put("z", 9.96);
        row.put("text", "WS501556");
        row.put("ground_ele", 1.0);
        File zip = ShapefileTestSupport.buildPointZip(workDir, "qj_wsj_only", List.of(row));
        MockMultipartFile multipartFile = new MockMultipartFile("file", "qj_wsj_only.zip",
            "application/zip", Files.readAllBytes(zip.toPath()));

        when(pipelineNodeService.importShpNodes(anyList())).thenReturn(1);

        ShpImportResultVo result = service.importShpAndPublish(multipartFile,
            shpBo("qj_wsj_only", "qj_wsj_only", null, null, "IMPORT", "point"));

        assertThat(result.getImported()).isEqualTo(1);
        assertThat(result.getPublishUrl()).isNull();
        verify(pipelineNodeService).importShpNodes(anyList());
        verify(geoServerClient, org.mockito.Mockito.never()).createShapefileDataStore(any(), any(), any());
        verify(layerMapper, org.mockito.Mockito.never()).insert(any(GisLayer.class));

        FileUtil.del(workDir.toFile());
    }

    @Test
    void importShpPublishOnlySkipsBusinessImport() throws Exception {
        Path workDir = Files.createTempDirectory("shp-publish-only");
        Map<String, Object> row = new HashMap<>();
        row.put("x", 118.2746);
        row.put("y", 32.1587);
        row.put("z", 9.96);
        row.put("text", "WS501556");
        row.put("ground_ele", 1.0);
        File zip = ShapefileTestSupport.buildPointZip(workDir, "qj_wsj_pub", List.of(row));
        MockMultipartFile multipartFile = new MockMultipartFile("file", "qj_wsj_pub.zip",
            "application/zip", Files.readAllBytes(zip.toPath()));

        when(layerMapper.insert(any(GisLayer.class))).thenReturn(1);
        when(geoServerProperties.getDefaultStyle()).thenReturn("point");
        when(geoServerClient.fetchLatLonBoundingBox(any(), any())).thenReturn(new double[]{118.0, 32.0, 119.0, 33.0});
        when(geoServerClient.buildPreviewUrl(any(), any(), any())).thenReturn(
            "http://localhost:8080/geoserver/nandaGIS/wms?preview=true");

        ShpImportResultVo result = service.importShpAndPublish(multipartFile,
            shpBo("qj_wsj_pub", "qj_wsj_pub", null, null, "PUBLISH", "point"));

        assertThat(result.getPublishUrl()).isNotBlank();
        assertThat(result.getTotal()).isZero();
        assertThat(result.getImported()).isZero();
        verify(geoServerClient).createShapefileDataStore(any(), any(), any(File.class));
        verify(layerMapper).insert(any(GisLayer.class));
        verify(pipelineNodeService, org.mockito.Mockito.never()).importShpNodes(anyList());

        FileUtil.del(workDir.toFile());
    }

    @Test
    void importShpRiverPublishesPolygonLayerAndImportsRivers() throws Exception {
        Path workDir = Files.createTempDirectory("shp-river-test");
        Map<String, Object> river1 = new HashMap<>();
        river1.put("name", "土桥河");
        river1.put("remark", "水系");
        river1.put("x", 118.2500);
        river1.put("y", 32.1200);
        Map<String, Object> river2 = new HashMap<>();
        river2.put("name", "土桥河");
        river2.put("remark", "水系");
        river2.put("x", 118.2600);
        river2.put("y", 32.1300);
        File zip = ShapefileTestSupport.buildRiverZip(workDir, "qj_river_import", List.of(river1, river2));
        MockMultipartFile multipartFile = new MockMultipartFile("file", "qj_river_import.zip",
            "application/zip", Files.readAllBytes(zip.toPath()));

        when(riverService.importShpRivers(anyList())).thenReturn(2);
        when(layerMapper.insert(any(GisLayer.class))).thenReturn(1);
        when(geoServerProperties.getDefaultStyle()).thenReturn("polygon");
        when(geoServerClient.fetchLatLonBoundingBox(any(), any())).thenReturn(new double[]{118.0, 32.0, 119.0, 33.0});
        when(geoServerClient.buildPreviewUrl(any(), any(), any())).thenReturn(
            "http://localhost:8080/geoserver/nandaGIS/wms?preview=true");

        ShpImportResultVo result = service.importShpAndPublish(multipartFile,
            shpBo("qj_river_import", "qj_river", null, null, null, "river"));

        assertThat(result.getDataType()).isEqualTo("river");
        // 两个同名图斑各自入库（不合并），重名加序号区分
        assertThat(result.getTotal()).isEqualTo(2);
        assertThat(result.getImported()).isEqualTo(2);
        assertThat(result.getPublishUrl()).isNotBlank();
        org.mockito.ArgumentCaptor<List<org.dromara.gis.domain.GisRiver>> riverCaptor =
            org.mockito.ArgumentCaptor.forClass(List.class);
        verify(riverService).importShpRivers(riverCaptor.capture());
        assertThat(riverCaptor.getValue())
            .extracting(org.dromara.gis.domain.GisRiver::getRiverName)
            .containsExactlyInAnyOrder("土桥河-1", "土桥河-2");
        // 图层几何类型为 POLYGON
        org.mockito.ArgumentCaptor<GisLayer> layerCaptor = org.mockito.ArgumentCaptor.forClass(GisLayer.class);
        verify(layerMapper).insert(layerCaptor.capture());
        assertThat(layerCaptor.getValue().getGeometryType()).isEqualTo("POLYGON");
        assertThat(layerCaptor.getValue().getDataType()).isEqualTo("river");
        verify(pipelineNodeService, org.mockito.Mockito.never()).importShpNodes(anyList());

        FileUtil.del(workDir.toFile());
    }

    @Test
    void importShpRiverLinePublishesLinestringLayer() throws Exception {
        Path workDir = Files.createTempDirectory("shp-river-line-test");
        Map<String, Object> river = new HashMap<>();
        river.put("name", "海安干河");
        river.put("remark", "河道中心线");
        river.put("x1", 120.4600);
        river.put("y1", 32.5300);
        river.put("x2", 120.4700);
        river.put("y2", 32.5400);
        File zip = ShapefileTestSupport.buildRiverLineZip(workDir, "ha_river_line_import", List.of(river));
        MockMultipartFile multipartFile = new MockMultipartFile("file", "ha_river_line_import.zip",
            "application/zip", Files.readAllBytes(zip.toPath()));

        when(riverService.importShpRivers(anyList())).thenReturn(1);
        when(layerMapper.insert(any(GisLayer.class))).thenReturn(1);
        when(geoServerProperties.getDefaultStyle()).thenReturn("line");
        when(geoServerClient.fetchLatLonBoundingBox(any(), any())).thenReturn(new double[]{120.4, 32.5, 120.5, 32.6});
        when(geoServerClient.buildPreviewUrl(any(), any(), any())).thenReturn(
            "http://localhost:8080/geoserver/nandaGIS/wms?preview=true");

        ShpImportResultVo result = service.importShpAndPublish(multipartFile,
            shpBo("ha_river_line_import", "ha_river_line", null, null, null, "river"));

        assertThat(result.getDataType()).isEqualTo("river");
        assertThat(result.getImported()).isEqualTo(1);
        // 线状河道发布的图层几何类型必须是 LINESTRING，面渲染会看不到
        org.mockito.ArgumentCaptor<GisLayer> layerCaptor = org.mockito.ArgumentCaptor.forClass(GisLayer.class);
        verify(layerMapper).insert(layerCaptor.capture());
        assertThat(layerCaptor.getValue().getGeometryType()).isEqualTo("LINESTRING");
        assertThat(layerCaptor.getValue().getDataType()).isEqualTo("river");

        FileUtil.del(workDir.toFile());
    }

    /**
     * 构建 SHP 导入 BO。
     */
    private GisShpImportBo shpBo(String layerName, String layerCode, String workspace,
                                 String regionName, String importMode, String dataType) {
        GisShpImportBo bo = new GisShpImportBo();
        bo.setLayerName(layerName);
        bo.setLayerCode(layerCode);
        bo.setWorkspace(workspace);
        bo.setRegionName(regionName);
        bo.setImportMode(importMode);
        bo.setDataType(dataType);
        return bo;
    }

    @Test
    void deleteLayerDeletesGeoServerDataStoreBeforeLocalRecord() {
        GisLayerVo gisLayer = layer(10L, "pipe_main", "主干管网");
        gisLayer.setWorkspace("nandaGIS");
        when(layerMapper.selectVoByIds(List.of(10L))).thenReturn(List.of(gisLayer));
        when(layerMapper.deleteByIds(List.of(10L))).thenReturn(1);
        when(preferenceMapper.deleteByLayerCodes(List.of("pipe_main"))).thenReturn(1);

        assertThat(service.deleteWithValidByIds(List.of(10L), true)).isTrue();

        org.mockito.InOrder order = org.mockito.Mockito.inOrder(geoServerClient, layerMapper);
        order.verify(geoServerClient).deleteDataStoreIfExists("nandaGIS", "主干管网");
        order.verify(layerMapper).deleteByIds(List.of(10L));
        verify(layerCacheService).clearAll();
    }

    @Test
    void deleteLayerAbortsWhenGeoServerDeletionFails() {
        GisLayerVo gisLayer = layer(10L, "pipe_main", "主干管网");
        gisLayer.setWorkspace("nandaGIS");
        when(layerMapper.selectVoByIds(List.of(10L))).thenReturn(List.of(gisLayer));
        org.mockito.Mockito.doThrow(new org.dromara.common.core.exception.ServiceException("删除图层失败"))
            .when(geoServerClient).deleteDataStoreIfExists("nandaGIS", "主干管网");

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(10L), true))
            .isInstanceOf(org.dromara.common.core.exception.ServiceException.class);
        verify(layerMapper, org.mockito.Mockito.never()).deleteByIds(any());
        verify(preferenceMapper, org.mockito.Mockito.never()).deleteByLayerCodes(any());
    }

    private static GisLayerVo layer(Long id, String layerCode, String layerName) {
        GisLayerVo layer = new GisLayerVo();
        layer.setId(id);
        layer.setLayerCode(layerCode);
        layer.setLayerName(layerName);
        layer.setVisible(true);
        layer.setPublished(true);
        return layer;
    }

    @Test
    void filterPointsByWellTypeUsesNodeTypeFirstAndFallsBackToAnnex() {
        // 类型显式填写（编码/中文）优先判断
        PipelineNodeExcelBo grateByCode = point("雨水篦01", null, "RAIN_GRATE");
        PipelineNodeExcelBo grateByLabel = point("雨水篦02", null, "雨水篦");
        PipelineNodeExcelBo wellByCode = point("雨水井01", null, "RAIN_WELL");
        PipelineNodeExcelBo wellByLabel = point("雨水井02", null, "雨水井");
        // 类型缺失回退按附属物含不含“篦”判断
        PipelineNodeExcelBo grateByAnnex = point("井01", "雨水篦", null);
        PipelineNodeExcelBo wellByAnnex = point("井02", null, null);
        // 类型与附属物冲突时以类型为准
        PipelineNodeExcelBo conflict = point("井03", "雨水篦", "RAIN_WELL");

        List<PipelineNodeExcelBo> points = List.of(
            grateByCode, grateByLabel, grateByAnnex, wellByCode, wellByLabel, wellByAnnex, conflict
        );

        assertThat(service.filterPointsByWellType(points, "1"))
            .extracting(PipelineNodeExcelBo::getPointNo)
            .containsExactly("雨水篦01", "雨水篦02", "井01");
        assertThat(service.filterPointsByWellType(points, "2"))
            .extracting(PipelineNodeExcelBo::getPointNo)
            .containsExactly("雨水井01", "雨水井02", "井02", "井03");
    }

    private PipelineNodeExcelBo point(String pointNo, String annex, String type) {
        PipelineNodeExcelBo point = new PipelineNodeExcelBo();
        point.setPointNo(pointNo);
        point.setAnnex(annex);
        point.setType(type);
        return point;
    }

    @org.springframework.context.annotation.Configuration
    static class TestConfig {

        @org.springframework.context.annotation.Bean
        GisLayerMapper layerMapper() {
            return mock(GisLayerMapper.class);
        }

        @org.springframework.context.annotation.Bean
        GisUserLayerPreferenceMapper preferenceMapper() {
            return mock(GisUserLayerPreferenceMapper.class);
        }

        @org.springframework.context.annotation.Bean
        GisLayerCacheService layerCacheService() {
            return mock(GisLayerCacheService.class);
        }

        @org.springframework.context.annotation.Bean
        GeoServerRestClient geoServerClient() {
            return mock(GeoServerRestClient.class);
        }

        @org.springframework.context.annotation.Bean
        GeoServerProperties geoServerProperties() {
            return mock(GeoServerProperties.class);
        }

        @org.springframework.context.annotation.Bean
        IGisPipelineService pipelineService() {
            return mock(IGisPipelineService.class);
        }

        @org.springframework.context.annotation.Bean
        IGisPipelineNodeService pipelineNodeService() {
            return mock(IGisPipelineNodeService.class);
        }

        @org.springframework.context.annotation.Bean
        IGisRiverService riverService() {
            return mock(IGisRiverService.class);
        }

        @org.springframework.context.annotation.Bean
        GisLayerServiceImpl service(GisLayerMapper layerMapper,
                                    GisLayerCacheService layerCacheService,
                                    GeoServerRestClient geoServerClient,
                                    GeoServerProperties geoServerProperties,
                                    GisUserLayerPreferenceMapper preferenceMapper,
                                    IGisPipelineService pipelineService,
                                    IGisPipelineNodeService pipelineNodeService,
                                    IGisRiverService riverService) {
            return new GisLayerServiceImpl(
                layerMapper,
                layerCacheService,
                geoServerClient,
                geoServerProperties,
                mock(GisPipelineMapper.class),
                mock(GisPipelineNodeMapper.class),
                mock(GisEnterpriseMapper.class),
                mock(GisOutfallMapper.class),
                mock(GisEmergencyPoolMapper.class),
                mock(GisHydraulicFacilityMapper.class),
                mock(GisMarkerMapper.class),
                preferenceMapper,
                pipelineService,
                pipelineNodeService,
                riverService,
                org.mockito.Mockito.mock(org.dromara.gis.service.IGisEnterpriseService.class)
            );
        }

        @org.springframework.context.annotation.Bean
        static org.dromara.common.core.utils.SpringUtils springUtils() {
            return new org.dromara.common.core.utils.SpringUtils();
        }

        @org.springframework.context.annotation.Bean
        io.github.linpeilie.Converter converter() {
            return new io.github.linpeilie.Converter(new org.dromara.gis.GisTestConverterFactory());
        }
    }
}
