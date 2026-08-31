package org.dromara.gis.util;

import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.geotools.api.referencing.crs.CoordinateReferenceSystem;
import org.geotools.api.referencing.operation.MathTransform;
import org.geotools.geometry.jts.JTS;
import org.geotools.referencing.CRS;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;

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

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip);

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

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip);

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

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip);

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

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip);

        assertThat(result.getSkippedNoCode()).isEqualTo(1);
        assertThat(result.getNodes()).hasSize(1);
        assertThat(result.getNodes().get(0).getNodeType()).isEqualTo("新型井");
        assertThat(result.getWarnings()).anyMatch(w -> w.contains("新型井"));
    }

    @Test
    void rejectsZipWithoutShpFile() throws Exception {
        Path emptyDir = Files.createDirectories(workDir.resolve("empty"));
        java.io.File zip = workDir.resolve("empty.zip").toFile();
        cn.hutool.core.util.ZipUtil.zip(zip, true, emptyDir.toFile());

        assertThatThrownBy(() -> ShpFileParser.parse(zip))
            .isInstanceOf(org.dromara.common.core.exception.ServiceException.class)
            .hasMessageContaining("未找到 .shp 文件");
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

        assertThatThrownBy(() -> ShpFileParser.parse(zip))
            .isInstanceOf(org.dromara.common.core.exception.ServiceException.class)
            .hasMessageContaining("2 个 .shp");
    }
}
