package org.dromara.gis;

import org.dromara.gis.domain.GisInspectionRecord;
import org.dromara.gis.domain.bo.GisInspectionRecordBo;
import org.dromara.gis.domain.vo.GisInspectionRecordVo;
import org.dromara.gis.enums.GisInspectionBizTypeEnum;
import org.dromara.gis.enums.GisInspectionNodeDefectTypeEnum;
import org.dromara.gis.mapper.GisInspectionRecordMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS检测记录SQL与领域模型契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisInspectionRecordSqlPolicyTest {

    @Test
    void sqlDefinesInspectionRecordTableAndUpgrade() throws Exception {
        Path root = repositoryRoot();
        String initSql = Files.readString(root.resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(root.resolve("script/sql/update/2026-08-20-gis-inspection-record.sql"));

        assertThat(initSql).contains(
            "create table gis_inspection_record",
            "inspection_id",
            "node_defect_types",
            "structural_defect_names",
            "structural_defect_count",
            "structural_defect_level",
            "functional_defect_names",
            "functional_defect_count",
            "functional_defect_level",
            "inspection_unit",
            "inspection_time",
            "unique key uk_gis_inspection_record_biz (biz_type, biz_id)",
            "comment = 'GIS检测记录表'",
            "'GIS节点检测缺陷类型', 'gis_inspection_node_defect_type'",
            "'漏水', 'LEAK', 'gis_inspection_node_defect_type'",
            "'脱落', 'DETACH', 'gis_inspection_node_defect_type'",
            "'检测记录', 'INSPECTION_RECORD', 'gis_attachment_biz_type'"
        );
        assertThat(updateSql).contains(
            "create table if not exists gis_inspection_record",
            "unique key uk_gis_inspection_record_biz (biz_type, biz_id)",
            "gis_inspection_node_defect_type",
            "'漏水'",
            "'LEAK'",
            "'脱落'",
            "'DETACH'",
            "'检测记录'",
            "'INSPECTION_RECORD'"
        );
        assertThat(initSql).contains(
            "gis:inspectionRecord:query",
            "gis:inspectionRecord:add",
            "gis:inspectionRecord:edit",
            "gis:inspectionRecord:remove"
        );
    }

    @Test
    void enumsAndModelsExposeRequiredContracts() throws Exception {
        assertThat(GisInspectionBizTypeEnum.PIPELINE.getCode()).isEqualTo("PIPELINE");
        assertThat(GisInspectionBizTypeEnum.PIPELINE_NODE.getCode()).isEqualTo("PIPELINE_NODE");
        assertThat(GisInspectionNodeDefectTypeEnum.LEAK.getCode()).isEqualTo("LEAK");
        assertThat(GisInspectionNodeDefectTypeEnum.DETACH.getCode()).isEqualTo("DETACH");

        assertThat(GisInspectionRecord.class.getDeclaredField("inspectionId").getType()).isEqualTo(Long.class);
        assertThat(GisInspectionRecord.class.getDeclaredField("bizType").getType()).isEqualTo(String.class);
        assertThat(GisInspectionRecord.class.getDeclaredField("bizId").getType()).isEqualTo(Long.class);
        assertThat(GisInspectionRecord.class.getDeclaredField("inspectionTime").getType())
            .isEqualTo(LocalDateTime.class);
        assertThat(GisInspectionRecordBo.class.getDeclaredField("inspectionId").getType()).isEqualTo(Long.class);
        assertThat(GisInspectionRecordVo.class.getDeclaredField("inspectionId").getType()).isEqualTo(Long.class);
        assertThat(GisInspectionRecordMapper.class.getInterfaces()[0].getSimpleName()).isEqualTo("BaseMapperPlus");
    }

    private Path repositoryRoot() {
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
