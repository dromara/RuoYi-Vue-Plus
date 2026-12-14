package org.dromara.gis.util;

import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.GisRiver;
import org.geotools.api.referencing.crs.CoordinateReferenceSystem;
import org.geotools.api.referencing.operation.MathTransform;
import org.geotools.geometry.jts.JTS;
import org.geotools.referencing.CRS;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * SHP 文件解析器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class ShpFileParserTest {

    private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory();

    @TempDir
    Path workDir;

    @Test
    void parsesPointZipWithEnglishAliasesAndNormalizesNodeType() throws Exception {
        Map<String, Object> row1 = new HashMap<>();
        row1.put("x", 118.2746);
        row1.put("y", 32.1587);
        row1.put("z", 9.96);
        row1.put("text", "WS501557");
        row1.put("ground_ele", 0.0);
        row1.put("well_depth", 0.0);
        row1.put("appurtenan", "窨井");
        row1.put("type", "SEWAGE_WELL");

        Map<String, Object> row2 = new HashMap<>();
        row2.put("x", 118.2747);
        row2.put("y", 32.1588);
        row2.put("z", 13.16);
        row2.put("text", "WS501556");
        row2.put("ground_ele", 34.51);
        row2.put("well_depth", 3.19);
        row2.put("appurtenan", "污水井");
        row2.put("type", "雨篦");

        java.io.File zip = ShapefileTestSupport.buildPointZip(workDir, "qj_wsj_test", List.of(row1, row2));

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip, "point");

        assertThat(result.getDataType()).isEqualTo("point");
        assertThat(result.getSrs()).isEqualTo("EPSG:4326");
        assertThat(result.getNodes()).hasSize(2);
        assertThat(result.getSkippedNoGeometry()).isZero();
        assertThat(result.getSkippedNoCode()).isZero();

        GisPipelineNode first = result.getNodes().get(0);
        assertThat(first.getNodeCode()).isEqualTo("WS501557");
        assertThat(first.getNodeType()).isEqualTo("SEWAGE_WELL");
        assertThat(first.getPipelineNodeName()).isEqualTo("窨井");
        assertThat(first.getLongitude()).isEqualTo(118.2746);
        assertThat(first.getLatitude()).isEqualTo(32.1587);
        // ground_ele 为 0 时兜底取几何 Z 值
        assertThat(first.getGroundElevation()).isEqualTo(9.96);
        // 脏值 0 埋深置空
        assertThat(first.getWellDepth()).isNull();

        GisPipelineNode second = result.getNodes().get(1);
        assertThat(second.getNodeCode()).isEqualTo("WS501556");
        assertThat(second.getGroundElevation()).isEqualTo(34.51);
        assertThat(second.getWellDepth()).isEqualTo(3.19);
        // 归一：雨篦 → RAIN_GRATE
        assertThat(second.getNodeType()).isEqualTo("RAIN_GRATE");
    }

    @Test
    void parsesPipelineZipWithChineseAliasesAndDirtyValues() throws Exception {
        Map<String, Object> row = new HashMap<>();
        row.put("x1", 118.27471);
        row.put("y1", 32.15888);
        row.put("x2", 118.27439);
        row.put("y2", 32.15903);
        row.put("起点", "WS501556");
        row.put("终点", "WS501554");
        row.put("材质_1", "砼");
        row.put("管径_1", 250.0);
        row.put("起点埋", 0.0);
        row.put("终点埋", 1.2);
        row.put("流向", "顺");
        row.put("埋设类", "直埋");

        java.io.File zip = ShapefileTestSupport.buildPipelineZip(workDir, "qj_wsx_test", List.of(row));

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip, "pipeline");

        assertThat(result.getDataType()).isEqualTo("pipeline");
        assertThat(result.getPipelines()).hasSize(1);

        GisPipeline pipeline = result.getPipelines().get(0);
        assertThat(pipeline.getPipelineCode()).isEqualTo("WS501556_WS501554");
        assertThat(pipeline.getPipelineName()).isEqualTo("WS501556-WS501554");
        assertThat(pipeline.getStartNodeId()).isEqualTo("WS501556");
        assertThat(pipeline.getEndNodeId()).isEqualTo("WS501554");
        assertThat(pipeline.getPipelineType()).isEqualTo("SEWAGE");
        assertThat(pipeline.getPipeMaterial()).isEqualTo("砼");
        assertThat(pipeline.getPipeDiameter()).isEqualTo(250.0);
        assertThat(pipeline.getStartBurialDepth()).isNull();
        assertThat(pipeline.getEndBurialDepth()).isEqualTo(1.2);
        assertThat(pipeline.getFlowDirection()).isEqualTo("1");
        assertThat(pipeline.getConstructionMethod()).isEqualTo("OPEN_CUT");
        // 约 30-50 米的测地线长度
        assertThat(pipeline.getTotalLength()).isBetween(20.0, 60.0);
    }

    @Test
    void reprojectsNonWgs84GeometryToWgs84() throws Exception {
        CoordinateReferenceSystem sourceCrs = CRS.decode("EPSG:4548");
        MathTransform forward = CRS.findMathTransform(CRS.decode("EPSG:4326", true), sourceCrs, true);
        org.locationtech.jts.geom.Geometry projected = JTS.transform(GEOMETRY_FACTORY.createLineString(new Coordinate[]{
            new Coordinate(118.27471, 32.15888), new Coordinate(118.27439, 32.15903)}), forward);

        Map<String, Object> row = new HashMap<>();
        row.put("起点", "WS501556");
        row.put("终点", "WS501554");
        row.put("材质_1", "HDPE");
        row.put("管径_1", 200.0);
        row.put("终点埋", 1.0);

        java.io.File zip = ShapefileTestSupport.buildPipelineZip(workDir, "qj_wsx_4548", List.of(row), sourceCrs, List.of(projected));

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip, "pipeline");

        assertThat(result.getPipelines()).hasSize(1);
        assertThat(result.getSrs()).isEqualTo("EPSG:4548");
        assertThat(result.getPipelines().get(0).getTotalLength()).isBetween(20.0, 60.0);
    }

    @Test
    void skipsNullGeometryAndMissingCodeAndRecordsWarnings() throws Exception {
        Map<String, Object> noCode = new HashMap<>();
        noCode.put("x", 118.2746);
        noCode.put("y", 32.1587);
        noCode.put("z", 9.96);
        noCode.put("ground_ele", 1.0);

        Map<String, Object> unmappedType = new HashMap<>();
        unmappedType.put("x", 118.2747);
        unmappedType.put("y", 32.1588);
        unmappedType.put("z", 13.16);
        unmappedType.put("text", "WS501555");
        unmappedType.put("ground_ele", 2.0);
        unmappedType.put("type", "新型井");

        java.io.File zip = ShapefileTestSupport.buildPointZip(workDir, "qj_wsj_skip", List.of(noCode, unmappedType));

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip, "point");

        assertThat(result.getSkippedNoCode()).isEqualTo(1);
        assertThat(result.getNodes()).hasSize(1);
        assertThat(result.getNodes().get(0).getNodeType()).isEqualTo("新型井");
        assertThat(result.getWarnings()).anyMatch(w -> w.contains("新型井"));
    }

    @Test
    void repackShapefileZipFlattensRenamesAndPreservesUtf8Cst() throws Exception {
        Map<String, Object> row = new HashMap<>();
        row.put("name", "土桥河");
        row.put("remark", "水系");
        row.put("x", 118.2500);
        row.put("y", 32.1200);
        File flatZip = ShapefileTestSupport.buildRiverZip(workDir, "全椒河道", List.of(row));
        // 构造带子目录的 ZIP（模拟 GeoServer shape-zip 导出结构）
        File nestedZip = workDir.resolve("nested.zip").toFile();
        try (java.util.zip.ZipFile src = new java.util.zip.ZipFile(flatZip);
             java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(
                 Files.newOutputStream(nestedZip.toPath()))) {
            src.stream().forEach(entry -> {
                try {
                    zos.putNextEntry(new java.util.zip.ZipEntry("河道/" + entry.getName()));
                    src.getInputStream(entry).transferTo(zos);
                    zos.closeEntry();
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            });
        }

        File repacked = ShpFileParser.repackShapefileZip(nestedZip, "test_layer", workDir);

        // 输出平铺且以图层名命名（GeoServer 发布出的图层名 = layerName）
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(repacked)) {
            assertThat(zip.stream().map(java.util.zip.ZipEntry::getName).sorted().toList())
                .containsExactly("test_layer.cst", "test_layer.dbf", "test_layer.fix",
                    "test_layer.prj", "test_layer.shp", "test_layer.shx");
            assertThat(new String(zip.getInputStream(new java.util.zip.ZipEntry("test_layer.cst")).readAllBytes()))
                .isEqualTo("UTF-8");
        }
        // 重打包后仍可正常解析
        ShpFileParser.ParseResult result = ShpFileParser.parse(repacked, "river");
        assertThat(result.getRivers()).hasSize(1);
    }

    @Test
    void repackShapefileZipAddsMissingUtf8CstDeclaration() throws Exception {
        Map<String, Object> row = new HashMap<>();
        row.put("name", "土桥河");
        row.put("remark", "水系");
        row.put("x", 118.2500);
        row.put("y", 32.1200);
        File flatZip = ShapefileTestSupport.buildRiverZip(workDir, "全椒河道_nocst", List.of(row));
        // 去掉 .cst 的 ZIP
        File noCstZip = workDir.resolve("nocst.zip").toFile();
        try (java.util.zip.ZipFile src = new java.util.zip.ZipFile(flatZip);
             java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(
                 Files.newOutputStream(noCstZip.toPath()))) {
            src.stream().filter(entry -> !entry.getName().endsWith(".cst")).forEach(entry -> {
                try {
                    zos.putNextEntry(new java.util.zip.ZipEntry(entry.getName()));
                    src.getInputStream(entry).transferTo(zos);
                    zos.closeEntry();
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            });
        }

        File repacked = ShpFileParser.repackShapefileZip(noCstZip, "test_nocst", workDir);

        // 缺失 .cst 时补写 UTF-8 声明（DBF 中文属性依赖）
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(repacked)) {
            assertThat(new String(zip.getInputStream(new java.util.zip.ZipEntry("test_nocst.cst")).readAllBytes()))
                .isEqualTo("UTF-8");
        }
    }

    @Test
    void rejectsZipWithoutShpFile() throws Exception {
        Path emptyDir = Files.createDirectories(workDir.resolve("empty"));
        java.io.File zip = workDir.resolve("empty.zip").toFile();
        cn.hutool.core.util.ZipUtil.zip(zip, true, emptyDir.toFile());

        assertThatThrownBy(() -> ShpFileParser.parse(zip, "point"))
            .isInstanceOf(org.dromara.common.core.exception.ServiceException.class)
            .hasMessageContaining("未找到 .shp 文件");
    }

    @Test
    void parsesRiverZipKeepingEachPolygonWithDuplicateNameSequence() throws Exception {
        Map<String, Object> tuqiao1 = new HashMap<>();
        tuqiao1.put("name", "土桥河");
        tuqiao1.put("remark", "水系");
        tuqiao1.put("x", 118.2500);
        tuqiao1.put("y", 32.1200);
        Map<String, Object> tuqiao2 = new HashMap<>();
        tuqiao2.put("name", "土桥河");
        tuqiao2.put("remark", "水系");
        tuqiao2.put("x", 118.2600);
        tuqiao2.put("y", 32.1300);
        Map<String, Object> pieHong = new HashMap<>();
        pieHong.put("name", "撇洪河");
        pieHong.put("remark", "水系");
        pieHong.put("x", 118.2700);
        pieHong.put("y", 32.1400);
        Map<String, Object> unnamed1 = new HashMap<>();
        unnamed1.put("name", "");
        unnamed1.put("remark", "水系");
        unnamed1.put("x", 118.2800);
        unnamed1.put("y", 32.1500);
        Map<String, Object> unnamed2 = new HashMap<>();
        unnamed2.put("name", "");
        unnamed2.put("remark", "水系");
        unnamed2.put("x", 118.2900);
        unnamed2.put("y", 32.1600);

        File zip = ShapefileTestSupport.buildRiverZip(workDir, "qj_river_test",
            List.of(tuqiao1, tuqiao2, pieHong, unnamed1, unnamed2));

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip, "river");

        assertThat(result.getDataType()).isEqualTo("river");
        // 每个图斑独立一条河道，不按名称合并
        assertThat(result.getRivers()).hasSize(5);
        // 重名图斑全部加序号区分，唯一名称保持原名
        assertThat(result.getRivers())
            .extracting(GisRiver::getRiverName)
            .containsExactlyInAnyOrder("土桥河-1", "土桥河-2", "撇洪河", "未命名水系-1", "未命名水系-2");
        // 每条河道边界均为自身图斑几何（测试数据为单面 MultiPolygon）
        assertThat(result.getRivers())
            .allSatisfy(river -> {
                assertThat(river.getBoundaryJson()).startsWith("{\"type\":\"MultiPolygon\"");
                assertThat(river.getBasinArea()).isGreaterThan(0D);
                assertThat(river.getRemark()).isEqualTo("水系");
            });
        // 河道 ID 互不相同
        assertThat(result.getRivers())
            .extracting(GisRiver::getRiverId)
            .doesNotHaveDuplicates();
    }

    @Test
    void parsesRiverLineGeometryAsLength() throws Exception {
        Map<String, Object> row = new HashMap<>();
        row.put("name", "海安干河");
        row.put("remark", "河道中心线");
        row.put("x1", 120.4600);
        row.put("y1", 32.5300);
        row.put("x2", 120.4700);
        row.put("y2", 32.5400);
        File zip = ShapefileTestSupport.buildRiverLineZip(workDir, "ha_river_line", List.of(row));

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip, "river");

        assertThat(result.getDataType()).isEqualTo("river");
        assertThat(result.getGeometryType()).isEqualTo("LINESTRING");
        assertThat(result.getRivers()).hasSize(1);
        GisRiver river = result.getRivers().getFirst();
        assertThat(river.getRiverName()).isEqualTo("海安干河");
        // SHP 线要素经 GeoTools 读入可能为 MultiLineString，二者都属于线状几何
        assertThat(GisGeoJsonUtil.isLine(river.getBoundaryJson())).isTrue();
        assertThat(river.getBoundaryJson()).contains("LineString");
        // 线几何记录测地长度（米），不记面积
        assertThat(river.getLength()).isGreaterThan(0D);
        assertThat(river.getBasinArea()).isNull();
    }

    @Test
    void rejectsDataTypeMismatchingFileGeometry() throws Exception {
        Map<String, Object> row = new HashMap<>();
        row.put("name", "土桥河");
        row.put("remark", "水系");
        row.put("x", 118.2500);
        row.put("y", 32.1200);
        File zip = ShapefileTestSupport.buildRiverZip(workDir, "qj_river_mismatch", List.of(row));

        // 面数据选了管点类型 → 报错
        assertThatThrownBy(() -> ShpFileParser.parse(zip, "point"))
            .isInstanceOf(org.dromara.common.core.exception.ServiceException.class)
            .hasMessageContaining("数据类型与文件几何类型不匹配");
        // 非法类型值 → 报错
        assertThatThrownBy(() -> ShpFileParser.parse(zip, "lake"))
            .isInstanceOf(org.dromara.common.core.exception.ServiceException.class)
            .hasMessageContaining("数据类型不合法");
        // 大小写不敏感归一
        assertThat(ShpFileParser.parse(zip, "RIVER").getDataType()).isEqualTo("river");
    }

    @Test
    void rejectsZipContainingMultipleShpFiles() throws Exception {
        Map<String, Object> row = new HashMap<>();
        row.put("x1", 118.27471);
        row.put("y1", 32.15888);
        row.put("x2", 118.27439);
        row.put("y2", 32.15903);
        row.put("起点", "WS501556");
        row.put("终点", "WS501554");

        // 两个独立图层目录各含一个 .shp，再合并打成一个 zip
        ShapefileTestSupport.buildPipelineZip(workDir, "qj_wsx_layer1", List.of(row));
        ShapefileTestSupport.buildPipelineZip(workDir, "qj_wsx_layer2", List.of(row));
        Path multiDir = Files.createDirectories(workDir.resolve("multi"));
        Files.move(workDir.resolve("qj_wsx_layer1"), multiDir.resolve("qj_wsx_layer1"));
        Files.move(workDir.resolve("qj_wsx_layer2"), multiDir.resolve("qj_wsx_layer2"));
        java.io.File zip = workDir.resolve("multi.zip").toFile();
        cn.hutool.core.util.ZipUtil.zip(zip, true, multiDir.toFile());

        assertThatThrownBy(() -> ShpFileParser.parse(zip, "pipeline"))
            .isInstanceOf(org.dromara.common.core.exception.ServiceException.class)
            .hasMessageContaining("2 个 .shp");
    }
}
