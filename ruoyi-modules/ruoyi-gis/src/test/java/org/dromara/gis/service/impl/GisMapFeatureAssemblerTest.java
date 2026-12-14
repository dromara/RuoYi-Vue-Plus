package org.dromara.gis.service.impl;

import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMapFeatureVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.service.GisMapFeatureAssembler;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS地图要素组装器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMapFeatureAssemblerTest {

    private static final String LEGACY_REGION_LABEL = "所属" + "区域";

    @Test
    void enterpriseWithCoordinateBecomesPointFeature() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseCode("ENT-001");
        enterprise.setEnterpriseName("测试企业");
        enterprise.setLongitude(118.796877D);
        enterprise.setLatitude(32.060255D);
        enterprise.setStatus("0");

        GisMapFeatureVo feature = GisMapFeatureAssembler.fromEnterprise(enterprise, "enterprise");

        assertThat(feature.getFeatureId()).isEqualTo("ENTERPRISE:1");
        assertThat(feature.getBizType()).isEqualTo("ENTERPRISE");
        assertThat(feature.getBizId()).isEqualTo(1L);
        assertThat(feature.getLayerCode()).isEqualTo("enterprise");
        assertThat(feature.getGeometryType()).isEqualTo("POINT");
        assertThat(feature.getLongitude()).isEqualTo(118.796877D);
        assertThat(feature.getLatitude()).isEqualTo(32.060255D);
        assertThat(feature.getSummary()).containsEntry("enterpriseName", "测试企业");
        assertThat(feature.getSummary()).containsEntry("deptName", null);
        assertThat(feature.getSummary()).doesNotContainKey(LEGACY_REGION_LABEL);
    }

    @Test
    void enterpriseSummaryUsesDeptNameAsParkDisplay() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseName("测试企业");
        enterprise.setLongitude(118.796877D);
        enterprise.setLatitude(32.060255D);
        enterprise.setDeptId(1761000000000000101L);
        enterprise.setDeptName("江北园区");

        GisMapFeatureVo feature = GisMapFeatureAssembler.fromEnterprise(enterprise, "enterprise");

        assertThat(feature.getSummary()).containsEntry("deptName", "江北园区");
        assertThat(feature.getSummary()).doesNotContainKey(LEGACY_REGION_LABEL);
    }

    @Test
    void enterpriseWithoutCoordinateIsSkipped() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseName("缺坐标企业");

        assertThat(GisMapFeatureAssembler.fromEnterpriseOrNull(enterprise, "enterprise")).isNull();
    }

    @Test
    void outfallWithCoordinateBecomesPointFeature() {
        GisOutfallVo outfall = new GisOutfallVo();
        outfall.setOutfallId(2L);
        outfall.setOutfallCode("OF-001");
        outfall.setOutfallName("测试排口");
        outfall.setLongitude(118.8D);
        outfall.setLatitude(32.06D);
        outfall.setStatus("0");

        GisMapFeatureVo feature = GisMapFeatureAssembler.fromOutfallOrNull(outfall, "outfall");

        assertThat(feature).isNotNull();
        assertThat(feature.getFeatureId()).isEqualTo("OUTFALL:2");
        assertThat(feature.getGeometryType()).isEqualTo("POINT");
        assertThat(feature.getSummary()).containsEntry("outfallName", "测试排口");
    }

    @Test
    void riverSummaryFallsBackToDeptIdAsParkDisplay() {
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(4L);
        river.setRiverCode("RIVER-001");
        river.setRiverName("测试河道");
        river.setBoundaryJson("{\"type\":\"LineString\",\"coordinates\":[[118.8,32.06],[118.81,32.07]]}");
        river.setDeptId(1761000000000000101L);

        GisMapFeatureVo feature = GisMapFeatureAssembler.fromRiverOrNull(river, "river");

        assertThat(feature).isNotNull();
        assertThat(feature.getSummary()).containsEntry("deptName", "1761000000000000101");
        assertThat(feature.getSummary()).doesNotContainKey(LEGACY_REGION_LABEL);
    }

    @Test
    void riverWithBoundaryJsonBecomesPolygonFeature() {
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(5L);
        river.setRiverCode("RIVER-002");
        river.setRiverName("测试河道");
        river.setBoundaryJson("{\"type\":\"Polygon\",\"coordinates\":[[118.8,32.06],[118.81,32.06],[118.81,32.07],[118.8,32.06]]}");
        river.setDeptId(1761000000000000101L);

        GisMapFeatureVo feature = GisMapFeatureAssembler.fromRiverOrNull(river, "river");

        assertThat(feature).isNotNull();
        assertThat(feature.getFeatureId()).isEqualTo("RIVER:5");
        // 边界为面要素（中心线时代遗留的 LINE 已修正）
        assertThat(feature.getGeometryType()).isEqualTo("POLYGON");
        assertThat(feature.getGeometry()).contains("Polygon");
    }

    @Test
    void riverWithLineBoundaryJsonBecomesLineFeature() {
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(6L);
        river.setRiverCode("RIVER-003");
        river.setRiverName("线状河道");
        river.setBoundaryJson("{\"type\":\"LineString\",\"coordinates\":[[120.46,32.53],[120.47,32.54]]}");
        river.setLength(1500.0D);

        GisMapFeatureVo feature = GisMapFeatureAssembler.fromRiverOrNull(river, "river");

        assertThat(feature).isNotNull();
        assertThat(feature.getFeatureId()).isEqualTo("RIVER:6");
        // 中心线河道按线要素输出，供前端线渲染
        assertThat(feature.getGeometryType()).isEqualTo("LINE");
        assertThat(feature.getGeometry()).contains("LineString");
        assertThat(feature.getSummary()).containsEntry("length", 1500.0D);
    }

    @Test
    void pipelineWithLineJsonBecomesLineFeature() {
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineId(3L);
        pipeline.setPipelineCode("PIPE-001");
        pipeline.setPipelineName("测试管网");
        pipeline.setLineJson("{\"type\":\"LineString\",\"coordinates\":[[118.8,32.06],[118.81,32.07]]}");
        pipeline.setStatus("0");

        GisMapFeatureVo feature = GisMapFeatureAssembler.fromPipelineOrNull(pipeline, "pipeline");

        assertThat(feature).isNotNull();
        assertThat(feature.getFeatureId()).isEqualTo("PIPELINE:3");
        assertThat(feature.getGeometryType()).isEqualTo("LINE");
        assertThat(feature.getGeometry()).contains("LineString");
        assertThat(feature.getSummary()).containsEntry("pipelineName", "测试管网");
    }

    @Test
    void pipelineNodeSummaryUsesEnglishKeys() {
        GisPipelineNodeVo node = new GisPipelineNodeVo();
        node.setNodeId(6L);
        node.setNodeCode("NODE-001");
        node.setPipelineNodeName("一号节点");
        node.setNodeType("INSPECTION_WELL");
        node.setLongitude(118.8D);
        node.setLatitude(32.06D);

        GisMapFeatureVo feature = GisMapFeatureAssembler.fromPipelineNodeOrNull(node, "pipeline_node");

        assertThat(feature).isNotNull();
        assertThat(feature.getSummary())
            .containsEntry("pipelineNodeName", "一号节点")
            .containsEntry("nodeType", "INSPECTION_WELL")
            .doesNotContainKeys("节点名称", "节点类型");
    }

    @Test
    void markerSummaryUsesParkLabel() {
        GisMarkerVo marker = new GisMarkerVo();
        marker.setMarkerId(5L);
        marker.setMarkerCode("MARKER-001");
        marker.setMarkerName("测试标注");
        marker.setLongitude(118.8D);
        marker.setLatitude(32.06D);
        marker.setDeptId(1761000000000000101L);
        marker.setDeptName("江北园区");

        GisMapFeatureVo feature = GisMapFeatureAssembler.fromMarkerOrNull(marker, "marker");

        assertThat(feature).isNotNull();
        assertThat(feature.getSummary()).containsEntry("deptName", "江北园区");
        assertThat(feature.getSummary()).doesNotContainKey(LEGACY_REGION_LABEL);
    }
}
