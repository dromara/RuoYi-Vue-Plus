package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisPipelineOperationRecordController;
import org.dromara.gis.domain.GisPipelineOperationRecord;
import org.dromara.gis.domain.bo.GisPipelineOperationRecordBo;
import org.dromara.gis.domain.vo.GisPipelineOperationRecordVo;
import org.dromara.gis.mapper.GisPipelineOperationRecordMapper;
import org.dromara.gis.service.IGisPipelineOperationRecordService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS管网运维记录接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPipelineOperationRecordPolicyTest {

    @Test
    void controllerUsesExpectedRoutesAndPermissions() throws Exception {
        assertThat(GisPipelineOperationRecordController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/pipeline");

        Method list = GisPipelineOperationRecordController.class.getDeclaredMethod(
            "list", Long.class, GisPipelineOperationRecordBo.class);
        assertThat(list.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:pipeline:operationRecord:list");
        assertThat(list.getAnnotation(GetMapping.class).value())
            .containsExactly("/{pipelineId}/operation-records");

        Method add = GisPipelineOperationRecordController.class.getDeclaredMethod(
            "add", Long.class, GisPipelineOperationRecordBo.class);
        assertThat(add.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:pipeline:operationRecord:add");
        assertThat(add.getAnnotation(PostMapping.class).value())
            .containsExactly("/{pipelineId}/operation-record");
    }

    @Test
    void modelsExposeRequiredFields() throws Exception {
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("recordId").getType()).isEqualTo(Long.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("pipelineId").getType()).isEqualTo(Long.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("operationTime").getType()).isEqualTo(LocalDateTime.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("operationContent").getType()).isEqualTo(String.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("operationUnit").getType()).isEqualTo(String.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("principal").getType()).isEqualTo(String.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("siteImageOssIds").getType()).isEqualTo(String.class);
        assertThat(GisPipelineOperationRecordBo.class.getDeclaredField("params").getType()).isEqualTo(Map.class);
        assertThat(GisPipelineOperationRecordVo.class.getDeclaredField("operationTime").getType()).isEqualTo(LocalDateTime.class);
    }

    @Test
    void serviceAndMapperExposeExpectedContracts() throws Exception {
        assertThat(GisPipelineOperationRecordMapper.class.getInterfaces()[0].getSimpleName()).isEqualTo("BaseMapperPlus");
        assertThat(IGisPipelineOperationRecordService.class
            .getDeclaredMethod("queryListByPipelineId", Long.class, GisPipelineOperationRecordBo.class)
            .getReturnType()).isEqualTo(List.class);
        assertThat(IGisPipelineOperationRecordService.class
            .getDeclaredMethod("insertByBo", GisPipelineOperationRecordBo.class)
            .getReturnType()).isEqualTo(Boolean.class);
    }

    @Test
    void sqlDeclaresTableAndMenuPermissions() throws Exception {
        Path root = repositoryRoot();
        String initSql = Files.readString(root.resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(root.resolve("script/sql/update/2026-07-14-gis-pipeline-operation-record.sql"));

        assertThat(initSql).contains("create table gis_pipeline_operation_record");
        assertThat(initSql).contains("comment = 'GIS管网运维记录表'");
        assertThat(initSql).contains("operation_content  varchar(1000) not null comment '运维内容'");
        assertThat(initSql).contains("gis:pipeline:operationRecord:list");
        assertThat(initSql).contains("gis:pipeline:operationRecord:add");
        assertThat(updateSql).contains("create table if not exists gis_pipeline_operation_record");
        assertThat(updateSql).contains("gis:pipeline:operationRecord:list");
        assertThat(updateSql).contains("gis:pipeline:operationRecord:add");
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
