package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisMarkerProcessRecordController;
import org.dromara.gis.domain.GisMarkerProcessRecord;
import org.dromara.gis.domain.bo.GisMarkerProcessRecordBo;
import org.dromara.gis.domain.vo.GisMarkerProcessRecordVo;
import org.dromara.gis.mapper.GisMarkerProcessRecordMapper;
import org.dromara.gis.service.IGisMarkerProcessRecordService;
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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS标注处理记录接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMarkerProcessRecordPolicyTest {

    @Test
    void processRecordControllerUsesExpectedRoutesAndPermissions() throws Exception {
        assertThat(GisMarkerProcessRecordController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/marker");

        Method list = GisMarkerProcessRecordController.class.getDeclaredMethod("list", Long.class);
        assertThat(list.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:marker:processRecord:list");
        assertThat(list.getAnnotation(GetMapping.class).value())
            .containsExactly("/{markerId}/process-records");

        Method add = GisMarkerProcessRecordController.class.getDeclaredMethod(
            "add",
            Long.class,
            GisMarkerProcessRecordBo.class
        );
        assertThat(add.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:marker:processRecord:add");
        assertThat(add.getAnnotation(PostMapping.class).value())
            .containsExactly("/{markerId}/process-record");
    }

    @Test
    void processRecordModelsExposeRequiredFields() throws Exception {
        assertThat(GisMarkerProcessRecord.class.getDeclaredField("recordId").getType()).isEqualTo(Long.class);
        assertThat(GisMarkerProcessRecord.class.getDeclaredField("markerId").getType()).isEqualTo(Long.class);
        assertThat(GisMarkerProcessRecord.class.getDeclaredField("processUserId").getType()).isEqualTo(Long.class);
        assertThat(GisMarkerProcessRecord.class.getDeclaredField("processTime").getType()).isEqualTo(LocalDateTime.class);
        assertThat(GisMarkerProcessRecord.class.getDeclaredField("processContent").getType()).isEqualTo(String.class);
        assertThat(GisMarkerProcessRecord.class.getDeclaredField("processResult").getType()).isEqualTo(String.class);
        assertThat(GisMarkerProcessRecord.class.getDeclaredField("beforeStatus").getType()).isEqualTo(String.class);
        assertThat(GisMarkerProcessRecord.class.getDeclaredField("afterStatus").getType()).isEqualTo(String.class);
        assertThat(GisMarkerProcessRecordBo.class.getDeclaredField("recordId").getType()).isEqualTo(Long.class);
        assertThat(GisMarkerProcessRecordVo.class.getDeclaredField("recordId").getType()).isEqualTo(Long.class);
    }

    @Test
    void processRecordServiceAndMapperExposeExpectedContracts() throws Exception {
        assertThat(GisMarkerProcessRecordMapper.class.getInterfaces()[0].getSimpleName()).isEqualTo("BaseMapperPlus");
        assertThat(IGisMarkerProcessRecordService.class.getDeclaredMethod("queryListByMarkerId", Long.class).getReturnType())
            .isEqualTo(List.class);
        assertThat(IGisMarkerProcessRecordService.class.getDeclaredMethod("insertByBo", GisMarkerProcessRecordBo.class).getReturnType())
            .isEqualTo(Boolean.class);
    }

    @Test
    void processRecordSqlDeclaresTableAndMenuPermissions() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("create table gis_marker_process_record");
        assertThat(sql).contains("comment = 'GIS标注处理记录表'");
        assertThat(sql).contains("comment '处理内容'");
        assertThat(sql).contains("gis:marker:processRecord:list");
        assertThat(sql).contains("gis:marker:processRecord:add");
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
