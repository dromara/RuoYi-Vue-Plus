package org.dromara.gis.service.impl;

import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMapFeatureVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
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
        assertThat(feature.getSummary()).containsEntry("企业名称", "测试企业");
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
        assertThat(feature.getSummary()).containsEntry("排口名称", "测试排口");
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
        assertThat(feature.getSummary()).containsEntry("管网名称", "测试管网");
    }
}
