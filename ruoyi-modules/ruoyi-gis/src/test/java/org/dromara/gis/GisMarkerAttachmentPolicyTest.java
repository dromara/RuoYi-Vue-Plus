package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisMarkerAttachmentController;
import org.dromara.gis.domain.GisMarkerAttachment;
import org.dromara.gis.domain.vo.GisMarkerAttachmentVo;
import org.dromara.gis.mapper.GisMarkerAttachmentMapper;
import org.dromara.gis.service.IGisMarkerAttachmentService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.multipart.MultipartFile;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS标注图片接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMarkerAttachmentPolicyTest {

    @Test
    void markerAttachmentControllerUsesExpectedRoutesAndPermissions() throws Exception {
        assertThat(GisMarkerAttachmentController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/marker");

        Method list = GisMarkerAttachmentController.class.getDeclaredMethod("list", Long.class);
        assertThat(list.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:marker:attachment:list");
        assertThat(list.getAnnotation(GetMapping.class).value())
            .containsExactly("/{markerId}/attachments");

        Method upload = GisMarkerAttachmentController.class.getDeclaredMethod("upload", Long.class, MultipartFile.class);
        assertThat(upload.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:marker:attachment:upload");
        assertThat(upload.getAnnotation(PostMapping.class).value())
            .containsExactly("/{markerId}/attachments");
        assertThat(upload.getAnnotation(PostMapping.class).consumes())
            .containsExactly(MediaType.MULTIPART_FORM_DATA_VALUE);

        Method download = GisMarkerAttachmentController.class.getDeclaredMethod("download", Long.class);
        assertThat(download.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:marker:attachment:download");
        assertThat(download.getAnnotation(GetMapping.class).value())
            .containsExactly("/attachments/{attachmentId}/download");

        Method remove = GisMarkerAttachmentController.class.getDeclaredMethod("remove", Long[].class);
        assertThat(remove.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:marker:attachment:remove");
        assertThat(remove.getAnnotation(DeleteMapping.class).value())
            .containsExactly("/attachments/{attachmentIds}");
    }

    @Test
    void markerAttachmentModelsExposeRequiredFields() throws Exception {
        assertThat(GisMarkerAttachment.class.getDeclaredField("attachmentId").getType()).isEqualTo(Long.class);
        assertThat(GisMarkerAttachment.class.getDeclaredField("markerId").getType()).isEqualTo(Long.class);
        assertThat(GisMarkerAttachment.class.getDeclaredField("ossId").getType()).isEqualTo(Long.class);
        assertThat(GisMarkerAttachment.class.getDeclaredField("fileSize").getType()).isEqualTo(Long.class);
        assertThat(GisMarkerAttachment.class.getDeclaredField("uploadTime").getType()).isEqualTo(LocalDateTime.class);
        assertThat(GisMarkerAttachmentVo.class.getDeclaredField("downloadUrl").getType()).isEqualTo(String.class);
    }

    @Test
    void markerAttachmentServiceAndMapperExposeExpectedContracts() throws Exception {
        assertThat(GisMarkerAttachmentMapper.class.getInterfaces()[0].getSimpleName()).isEqualTo("BaseMapperPlus");
        assertThat(IGisMarkerAttachmentService.class.getDeclaredMethod("queryListByMarkerId", Long.class).getReturnType())
            .isEqualTo(List.class);
        assertThat(IGisMarkerAttachmentService.class.getDeclaredMethod("upload", Long.class, MultipartFile.class).getReturnType())
            .isEqualTo(GisMarkerAttachmentVo.class);
        assertThat(IGisMarkerAttachmentService.class.getDeclaredMethod("download", Long.class).getReturnType())
            .isEqualTo(ResponseEntity.class);
    }

    @Test
    void markerAttachmentSqlDeclaresTableAndMenuPermissions() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("create table gis_marker_attachment");
        assertThat(sql).contains("comment = 'GIS标注图片表'");
        assertThat(sql).contains("comment 'OSS对象ID'");
        assertThat(sql).contains("gis:marker:attachment:list");
        assertThat(sql).contains("gis:marker:attachment:upload");
        assertThat(sql).contains("gis:marker:attachment:download");
        assertThat(sql).contains("gis:marker:attachment:remove");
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
