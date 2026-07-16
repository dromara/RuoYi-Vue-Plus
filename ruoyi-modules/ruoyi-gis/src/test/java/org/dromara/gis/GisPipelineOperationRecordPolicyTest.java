package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.common.core.enums.OssExtBizTypeEnum;
import org.dromara.common.core.enums.OssExtSourceEnum;
import org.dromara.gis.controller.GisPipelineOperationRecordController;
import org.dromara.gis.domain.GisPipelineOperationRecord;
import org.dromara.gis.domain.bo.GisPipelineOperationRecordBo;
import org.dromara.gis.domain.vo.GisAttachmentVo;
import org.dromara.gis.domain.vo.GisPipelineOperationRecordVo;
import org.dromara.gis.enums.GisAttachmentBizTypeEnum;
import org.dromara.gis.enums.GisAttachmentTypeEnum;
import org.dromara.gis.mapper.GisPipelineOperationRecordMapper;
import org.dromara.gis.service.IGisPipelineOperationRecordService;
import org.dromara.system.api.OssService;
import org.dromara.system.api.domain.OssDTO;
import org.dromara.system.api.domain.OssExtDTO;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.DeleteMapping;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

        Method remove = GisPipelineOperationRecordController.class.getDeclaredMethod(
            "remove", Long[].class);
        assertThat(remove.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:pipeline:operationRecord:remove");
        assertThat(remove.getAnnotation(DeleteMapping.class).value())
            .containsExactly("/operation-record/{recordIds}");
    }

    @Test
    void modelsExposeRequiredFields() throws Exception {
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("recordId").getType()).isEqualTo(Long.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("pipelineId").getType()).isEqualTo(Long.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("operationTime").getType()).isEqualTo(LocalDateTime.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("operationContent").getType()).isEqualTo(String.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("operationUnit").getType()).isEqualTo(String.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("principal").getType()).isEqualTo(String.class);
        assertThatThrownBy(() -> GisPipelineOperationRecord.class.getDeclaredField("siteImageOssIds"))
            .isInstanceOf(NoSuchFieldException.class);
        assertThatThrownBy(() -> GisPipelineOperationRecordVo.class.getDeclaredField("siteImageOssIds"))
            .isInstanceOf(NoSuchFieldException.class);
        assertThat(GisPipelineOperationRecordBo.class.getDeclaredField("ossIds").getType()).isEqualTo(List.class);
        assertThat(GisPipelineOperationRecordBo.class.getDeclaredField("params").getType()).isEqualTo(Map.class);
        assertThat(GisPipelineOperationRecordVo.class.getDeclaredField("operationTime").getType()).isEqualTo(LocalDateTime.class);
        assertThat(GisPipelineOperationRecordVo.class.getDeclaredField("siteImages").getType()).isEqualTo(List.class);
        assertThat(GisAttachmentVo.class.getDeclaredField("fileUrl").getType()).isEqualTo(String.class);
        assertThat(GisAttachmentVo.class.getDeclaredField("thumbnailUrl").getType()).isEqualTo(String.class);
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
        assertThat(IGisPipelineOperationRecordService.class
            .getDeclaredMethod("deleteWithValidByIds", java.util.Collection.class, Boolean.class)
            .getReturnType()).isEqualTo(Boolean.class);
    }

    @Test
    void operationRecordAttachmentUsesApiOssContractAndBizTypeEnum() throws Exception {
        assertThat(GisAttachmentBizTypeEnum.OPERATION_RECORD.getCode()).isEqualTo("OPERATION_RECORD");
        assertThat(GisAttachmentTypeEnum.SITE_IMAGE.getCode()).isEqualTo("SITE_IMAGE");
        assertThat(OssExtBizTypeEnum.GIS_ATTACHMENT.getCode()).isEqualTo("gis_attachment");
        assertThat(OssExtSourceEnum.GIS.getCode()).isEqualTo("gis");
        assertThat(OssDTO.class.getDeclaredField("ext").getType()).isEqualTo(OssExtDTO.class);
        assertThatThrownBy(() -> OssDTO.class.getDeclaredField("ext1"))
            .isInstanceOf(NoSuchFieldException.class);
        assertThatThrownBy(() -> OssDTO.class.getDeclaredField("fileSize"))
            .isInstanceOf(NoSuchFieldException.class);
        assertThatThrownBy(() -> OssDTO.class.getDeclaredField("contentType"))
            .isInstanceOf(NoSuchFieldException.class);
        assertThat(OssExtDTO.class.getDeclaredField("fileSize").getType()).isEqualTo(Long.class);
        assertThat(OssExtDTO.class.getDeclaredField("contentType").getType()).isEqualTo(String.class);

        String serviceSource = Files.readString(Path.of("").toAbsolutePath()
            .resolve("src/main/java/org/dromara/gis/service/impl/GisPipelineOperationRecordServiceImpl.java"));
        assertThat(serviceSource).contains(
            "org.dromara.system.api.OssService",
            "org.dromara.system.api.domain.OssDTO",
            "ossService.updateExtByIds",
            "GisAttachmentBizTypeEnum.OPERATION_RECORD.getCode()",
            "GisAttachmentTypeEnum.SITE_IMAGE.getCode()",
            "OssExtBizTypeEnum.GIS_ATTACHMENT.getCode()",
            "OssExtSourceEnum.GIS.getCode()"
        );
        assertThat(serviceSource).doesNotContain(
            "PIPELINE_OPERATION_RECORD_BIZ_TYPE",
            "GisMapBizTypeEnum.PIPELINE.getCode()",
            "org.dromara.system.service.ISysOssService",
            "org.dromara.system.domain.vo.SysOssVo",
            "setBizType(\"gis_attachment\")",
            "setSource(\"gis\")",
            "StringUtils.equals(\"gis_attachment\"",
            "StringUtils.equals(\"gis\""
        );

        assertThat(OssService.class.getDeclaredMethod("selectByIds", String.class).getReturnType())
            .isEqualTo(List.class);
    }

    @Test
    void sqlDeclaresTableAndMenuPermissions() throws Exception {
        Path root = repositoryRoot();
        String initSql = Files.readString(root.resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(root.resolve("script/sql/update/2026-07-14-gis-pipeline-operation-record.sql"));

        assertThat(initSql).contains("create table gis_pipeline_operation_record");
        assertThat(initSql).contains("comment = 'GIS管网运维记录表'");
        assertThat(initSql).contains("operation_content  varchar(1000) not null comment '运维内容'");
        assertThat(initSql).doesNotContain("site_image_oss_ids");
        assertThat(initSql).contains("gis:pipeline:operationRecord:list");
        assertThat(initSql).contains("gis:pipeline:operationRecord:add");
        assertThat(initSql).contains("gis:pipeline:operationRecord:remove");
        assertThat(updateSql).contains("create table if not exists gis_pipeline_operation_record");
        assertThat(updateSql).contains("drop column site_image_oss_ids");
        assertThat(updateSql).contains("gis:pipeline:operationRecord:list");
        assertThat(updateSql).contains("gis:pipeline:operationRecord:add");
        assertThat(updateSql).contains("gis:pipeline:operationRecord:remove");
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
