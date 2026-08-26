package org.dromara.gis;

import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.convert.ExcelDictConvert;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.bo.GisPipelineNodeBo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.enums.GisPipelineChamberTypeEnum;
import org.dromara.gis.enums.GisPipelineConstructionMethodEnum;
import org.dromara.gis.enums.GisPipelineFullWaterEnum;
import org.dromara.gis.enums.GisPipelineNodeTypeEnum;
import org.dromara.gis.enums.GisPipelineOwnerTypeEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS管网与节点基础信息字段补充策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPipelineBasicFieldsPolicyTest {

    @Test
    void nodeModelsContainNewBasicFields() {
        for (Class<?> clazz : new Class<?>[]{GisPipelineNode.class, GisPipelineNodeBo.class, GisPipelineNodeVo.class}) {
            assertThat(clazz).hasDeclaredFields(
                "ownerType", "material", "chamberType", "fullWater", "surveyUnit", "surveyDate");
        }
    }

    @Test
    void pipelineModelsContainNewBasicFields() {
        for (Class<?> clazz : new Class<?>[]{GisPipeline.class, GisPipelineBo.class, GisPipelineVo.class}) {
            assertThat(clazz).hasDeclaredFields("ownerType", "constructionMethod");
        }
    }

    @Test
    void nodeVoEnumFieldsUseDedicatedDictionaryConvert() throws NoSuchFieldException {
        assertDictField(GisPipelineNodeVo.class, "ownerType", "gis_pipeline_owner_type");
        assertDictField(GisPipelineNodeVo.class, "material", "gis_pipeline_material");
        assertDictField(GisPipelineNodeVo.class, "chamberType", "gis_pipeline_chamber_type");
        assertDictField(GisPipelineNodeVo.class, "fullWater", "gis_pipeline_full_water");
    }

    @Test
    void pipelineVoEnumFieldsUseDedicatedDictionaryConvert() throws NoSuchFieldException {
        assertDictField(GisPipelineVo.class, "ownerType", "gis_pipeline_owner_type");
        assertDictField(GisPipelineVo.class, "constructionMethod", "gis_pipeline_construction_method");
    }

    @Test
    void newEnumsKeepContractAndCoverRequiredValues() {
        assertThat(GisPipelineOwnerTypeEnum.values())
            .extracting(GisPipelineOwnerTypeEnum::getCode)
            .containsExactly("MUNICIPAL");
        assertThat(GisPipelineChamberTypeEnum.values())
            .extracting(GisPipelineChamberTypeEnum::getCode)
            .containsExactly("THREE_WAY_WELL");
        assertThat(GisPipelineFullWaterEnum.values())
            .extracting(GisPipelineFullWaterEnum::getCode)
            .containsExactly("FULL", "NOT_FULL");
        assertThat(GisPipelineConstructionMethodEnum.values())
            .extracting(GisPipelineConstructionMethodEnum::getCode)
            .containsExactly("OPEN_CUT", "PIPE_JACKING", "DIRECTIONAL_DRILLING");
        assertThat(GisPipelineNodeTypeEnum.THREE_WAY_WELL.getCode()).isEqualTo("THREE_WAY_WELL");
        assertThat(GisPipelineNodeTypeEnum.THREE_WAY_WELL.getInfo()).isEqualTo("三通井");
    }

    @Test
    void gisSqlInitializesNewColumnsAndDictionaries() throws IOException {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("owner_type        varchar(32)  null comment '归属信息'");
        assertThat(sql).contains("material         varchar(64)  null comment '材质'");
        assertThat(sql).contains("chamber_type     varchar(32)  null comment '井室类型'");
        assertThat(sql).contains("full_water       varchar(32)  null comment '是否满水'");
        assertThat(sql).contains("survey_unit      varchar(128) null comment '探测单位'");
        assertThat(sql).contains("survey_date      date         null comment '探测日期'");
        assertThat(sql).contains("construction_method varchar(32) null comment '施工方式'");

        for (String dictType : Arrays.asList(
            "gis_pipeline_owner_type",
            "gis_pipeline_chamber_type",
            "gis_pipeline_full_water",
            "gis_pipeline_construction_method")) {
            assertThat(sql).contains("'" + dictType + "'");
        }
        assertThat(sql).contains("'THREE_WAY_WELL', 'gis_pipeline_node_type'");
        assertThat(sql).contains("'MUNICIPAL', 'gis_pipeline_owner_type'");
        assertThat(sql).contains("'THREE_WAY_WELL', 'gis_pipeline_chamber_type'");
        assertThat(sql).contains("'FULL', 'gis_pipeline_full_water'");
        assertThat(sql).contains("'NOT_FULL', 'gis_pipeline_full_water'");
        assertThat(sql).contains("'OPEN_CUT', 'gis_pipeline_construction_method'");
        assertThat(sql).contains("'PIPE_JACKING', 'gis_pipeline_construction_method'");
        assertThat(sql).contains("'DIRECTIONAL_DRILLING', 'gis_pipeline_construction_method'");
    }

    @Test
    void updateSqlAddsColumnsAndDictionariesIdempotently() throws IOException {
        String sql = Files.readString(repositoryRoot()
            .resolve("script/sql/update/2026-08-26-gis-pipeline-basic-fields.sql"));

        for (String column : Arrays.asList(
            "owner_type", "material", "chamber_type", "full_water", "survey_unit", "survey_date",
            "construction_method")) {
            assertThat(sql).contains("add column " + column);
        }
        assertThat(sql).contains("table_name = 'gis_pipeline_node'");
        assertThat(sql).contains("table_name = 'gis_pipeline'");
        assertThat(sql).contains("where not exists (select 1 from sys_dict_type");
        assertThat(sql).contains("where not exists (select 1 from sys_dict_data");
        assertThat(sql).contains("'THREE_WAY_WELL'");
    }

    private static void assertDictField(Class<?> clazz, String fieldName, String dictType) throws NoSuchFieldException {
        var field = clazz.getDeclaredField(fieldName);
        var excelProperty = field.getAnnotation(ExcelProperty.class);
        var dictFormat = field.getAnnotation(ExcelDictFormat.class);

        assertThat(excelProperty).isNotNull();
        assertThat(excelProperty.converter()).isEqualTo(ExcelDictConvert.class);
        assertThat(dictFormat).isNotNull();
        assertThat(dictFormat.dictType()).isEqualTo(dictType);
    }

    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/gis.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录 script/sql/gis.sql");
    }
}
