package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.enums.OssExtBizTypeEnum;
import org.dromara.common.core.enums.OssExtSourceEnum;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.controller.GisAttachmentController;
import org.dromara.gis.domain.GisAttachment;
import org.dromara.gis.domain.bo.GisAttachmentQueryBo;
import org.dromara.gis.domain.vo.GisAttachmentVo;
import org.dromara.gis.enums.GisAttachmentBizTypeEnum;
import org.dromara.gis.enums.GisAttachmentTypeEnum;
import org.dromara.gis.mapper.GisAttachmentMapper;
import org.dromara.gis.service.IGisAttachmentService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * GIS通用附件接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisAttachmentPolicyTest {

    /**
     * 校验通用附件模型字段。
     *
     * @throws Exception 反射异常
     */
    @Test
    void attachmentModelsExposeGeneralBusinessFields() throws Exception {
        assertThat(GisAttachment.class.getAnnotation(TableName.class).value()).isEqualTo("gis_attachment");
        assertThat(GisAttachment.class.getDeclaredField("attachmentId").getType()).isEqualTo(Long.class);
        assertThat(GisAttachment.class.getDeclaredField("bizType").getType()).isEqualTo(String.class);
        assertThat(GisAttachment.class.getDeclaredField("bizId").getType()).isEqualTo(String.class);
        assertThat(GisAttachment.class.getDeclaredField("attachmentType").getType()).isEqualTo(String.class);
        assertThat(GisAttachment.class.getDeclaredField("ossId").getType()).isEqualTo(Long.class);
        assertThat(GisAttachment.class.getDeclaredField("fileExtension").getType()).isEqualTo(String.class);
        assertThat(GisAttachment.class.getDeclaredField("fileSize").getType()).isEqualTo(Long.class);
        assertThat(GisAttachmentVo.class.getDeclaredField("fileUrl").getType()).isEqualTo(String.class);
        assertThat(GisAttachmentVo.class.getDeclaredField("remark").getType()).isEqualTo(String.class);
        assertThat(GisAttachmentVo.class.getDeclaredField("createBy").getType()).isEqualTo(Long.class);
        assertThat(GisAttachmentVo.class.getDeclaredField("createTime").getType()).isEqualTo(java.time.LocalDateTime.class);
        assertThatThrownBy(() -> GisAttachment.class.getDeclaredField("markerId"))
            .isInstanceOf(NoSuchFieldException.class);
        assertThatThrownBy(() -> GisAttachment.class.getDeclaredField("uploadUserId"))
            .isInstanceOf(NoSuchFieldException.class);
        assertThatThrownBy(() -> GisAttachment.class.getDeclaredField("uploadTime"))
            .isInstanceOf(NoSuchFieldException.class);
    }

    /**
     * 校验通用附件控制器路由与权限。
     *
     * @throws Exception 反射异常
     */
    @Test
    void attachmentControllerUsesGeneralRoutesAndPermissions() throws Exception {
        assertThat(GisAttachmentController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/attachment");

        Method list = GisAttachmentController.class.getDeclaredMethod("list", GisAttachmentQueryBo.class);
        assertThat(list.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:attachment:list");
        assertThat(list.getAnnotation(GetMapping.class).value()).containsExactly("/list");

        Method page = GisAttachmentController.class.getDeclaredMethod(
            "page", GisAttachmentQueryBo.class, PageQuery.class);
        assertThat(page.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:attachment:list");
        assertThat(page.getAnnotation(GetMapping.class).value()).containsExactly("/page");
        assertThat(page.getReturnType()).isEqualTo(R.class);

        Method upload = GisAttachmentController.class.getDeclaredMethod(
            "upload", String.class, String.class, String.class, String.class, MultipartFile.class);
        assertThat(upload.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:attachment:upload");
        assertThat(upload.getAnnotation(PostMapping.class).value()).containsExactly("/upload");
        assertThat(upload.getAnnotation(PostMapping.class).consumes())
            .containsExactly(MediaType.MULTIPART_FORM_DATA_VALUE);

        Method download = GisAttachmentController.class.getDeclaredMethod("download", Long.class);
        assertThat(download.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:attachment:download");
        assertThat(download.getAnnotation(GetMapping.class).value()).containsExactly("/{attachmentId}/download");

        Method remove = GisAttachmentController.class.getDeclaredMethod("remove", Long[].class);
        assertThat(remove.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:attachment:remove");
        assertThat(remove.getAnnotation(DeleteMapping.class).value()).containsExactly("/{attachmentIds}");
    }

    /**
     * 校验通用附件服务与Mapper契约。
     *
     * @throws Exception 反射异常
     */
    @Test
    void attachmentServiceAndMapperExposeGeneralContracts() throws Exception {
        assertThat(GisAttachmentMapper.class.getInterfaces()[0].getSimpleName()).isEqualTo("BaseMapperPlus");
        assertThat(IGisAttachmentService.class.getDeclaredMethod(
            "queryList", GisAttachmentQueryBo.class).getReturnType()).isEqualTo(List.class);
        assertThat(IGisAttachmentService.class.getDeclaredMethod(
            "queryPageList", GisAttachmentQueryBo.class, PageQuery.class).getReturnType())
            .isEqualTo(PageResult.class);
        assertThat(IGisAttachmentService.class.getDeclaredMethod(
            "upload", String.class, String.class, String.class, String.class, MultipartFile.class).getReturnType())
            .isEqualTo(GisAttachmentVo.class);
        assertThat(IGisAttachmentService.class.getDeclaredMethod("download", Long.class).getReturnType())
            .isEqualTo(ResponseEntity.class);
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("bizType").getType()).isEqualTo(String.class);
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("bizId").getType()).isEqualTo(String.class);
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("attachmentType").getType())
            .isEqualTo(String.class);
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("beginCreateTime").getType())
            .isEqualTo(LocalDateTime.class);
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("endCreateTime").getType())
            .isEqualTo(LocalDateTime.class);
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("beginCreateTime")
            .getAnnotation(DateTimeFormat.class).pattern()).isEqualTo("yyyy-MM-dd HH:mm:ss");
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("endCreateTime")
            .getAnnotation(DateTimeFormat.class).pattern()).isEqualTo("yyyy-MM-dd HH:mm:ss");

        // 分页查询必须走 MyBatis-Plus 物理分页，不能在内存中对全量列表切片。
        String serviceSource = Files.readString(repositoryRoot().resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisAttachmentServiceImpl.java"));
        assertThat(serviceSource).contains("attachmentMapper.selectVoPage(pageQuery.build()");
        assertThat(serviceSource).contains("PageResult.build(result.getRecords(), result.getTotal())");
    }

    /**
     * 校验初始化和升级SQL声明通用附件结构。
     *
     * @throws Exception 文件读取异常
     */
    @Test
    void attachmentSqlDeclaresGeneralTablePermissionsDictionaryAndUpgrade() throws Exception {
        Path root = repositoryRoot();
        String initSql = Files.readString(root.resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(root.resolve(
            "script/sql/update/2026-07-13-gis-attachment-refactor.sql"));

        assertThat(initSql).contains("create table gis_attachment");
        assertThat(initSql).contains("biz_id          varchar(128)");
        assertThat(initSql).contains("attachment_type varchar(64)");
        assertThat(initSql).contains("file_extension  varchar(32)");
        assertThat(initSql).contains("gis:attachment:list");
        assertThat(initSql).contains("gis:attachment:upload");
        assertThat(initSql).contains("gis:attachment:download");
        assertThat(initSql).contains("gis:attachment:remove");
        assertThat(initSql).contains("gis_attachment_type");
        assertThat(initSql).contains("gis_attachment_biz_type");
        assertThat(initSql).contains("设计图纸", "DESIGN_DRAWING");
        assertThat(initSql).contains("验收报告", "ACCEPTANCE_REPORT");
        assertThat(initSql).contains("现场图片", "SITE_IMAGE");
        assertThat(initSql).contains("检测视频", "DETECTION_VIDEO");
        assertThat(initSql).contains("检测图片", "DETECTION_IMAGE");
        assertThat(initSql).contains("检测报告", "DETECTION_REPORT");
        assertThat(initSql).doesNotContain("'内部资料', 'INTERNAL_MATERIAL', 'gis_attachment_type'");
        assertThat(initSql).contains("运维", "OPERATION_RECORD");
        assertThat(updateSql).contains("设计图纸", "DESIGN_DRAWING");
        assertThat(updateSql).contains("验收报告", "ACCEPTANCE_REPORT");
        assertThat(updateSql).contains("现场图片", "SITE_IMAGE");
        assertThat(updateSql).contains("gis_attachment_biz_type");
        assertThat(updateSql).contains("运维", "OPERATION_RECORD");
        assertThat(initSql).doesNotContain("create table gis_" + "marker_attachment");
        assertThat(initSql).doesNotContain("gis:marker:" + "attachment:");

        assertThat(updateSql).contains("rename table gis_" + "marker_attachment to gis_attachment");
        assertThat(updateSql).contains("signal sqlstate '45000'");
        assertThat(updateSql).contains("a.biz_type = 'MARKER'");
        assertThat(updateSql).contains("a.biz_id = m.marker_code");
        assertThat(updateSql).contains("a.attachment_type = 'MARKER_IMAGE'");
        assertThat(updateSql).contains("drop column upload_user_id");
        assertThat(updateSql).contains("drop column upload_time");
    }

    /**
     * 校验管网资料附件类型被后端枚举接受。
     */
    @Test
    void attachmentTypeEnumAcceptsPipelineDocumentTypes() {
        assertThat(GisAttachmentTypeEnum.isValid("DESIGN_DRAWING")).isTrue();
        assertThat(GisAttachmentTypeEnum.isValid("ACCEPTANCE_REPORT")).isTrue();
        assertThat(GisAttachmentTypeEnum.isValid("SITE_IMAGE")).isTrue();
        assertThat(GisAttachmentTypeEnum.isValid("DETECTION_VIDEO")).isTrue();
        assertThat(GisAttachmentTypeEnum.isValid("DETECTION_IMAGE")).isTrue();
        assertThat(GisAttachmentTypeEnum.isValid("DETECTION_REPORT")).isTrue();
        assertThat(GisAttachmentTypeEnum.isValid("INTERNAL_MATERIAL")).isFalse();
        assertThat(GisAttachmentTypeEnum.isValid("OPERATION_RECORD")).isFalse();
    }

    /**
     * 校验附件业务类型枚举包含 GIS 对象和运维业务。
     */
    @Test
    void attachmentBizTypeEnumAcceptsGisObjectsAndOperationRecord() {
        assertThat(GisAttachmentBizTypeEnum.fromCode("PIPELINE")).contains(GisAttachmentBizTypeEnum.PIPELINE);
        assertThat(GisAttachmentBizTypeEnum.fromCode("MARKER")).contains(GisAttachmentBizTypeEnum.MARKER);
        assertThat(GisAttachmentBizTypeEnum.fromCode("OPERATION_RECORD"))
            .contains(GisAttachmentBizTypeEnum.OPERATION_RECORD);
        assertThat(GisAttachmentBizTypeEnum.OPERATION_RECORD.getInfo()).isEqualTo("运维");
    }

    /**
     * 校验OSS扩展信息的业务类型和来源通过枚举维护。
     *
     * @throws Exception 文件读取异常
     */
    @Test
    void ossExtBizTypeAndSourceUseEnumsInsteadOfInlineStrings() throws Exception {
        assertThat(OssExtBizTypeEnum.GIS_ATTACHMENT.getCode()).isEqualTo("gis_attachment");
        assertThat(OssExtSourceEnum.GIS.getCode()).isEqualTo("gis");

        Path root = repositoryRoot();
        String attachmentService = Files.readString(root.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisAttachmentServiceImpl.java"));

        assertThat(attachmentService).contains(
            "OssExtBizTypeEnum.GIS_ATTACHMENT.getCode()",
            "OssExtSourceEnum.GIS.getCode()"
        );
        assertThat(attachmentService).doesNotContain(
            "setBizType(\"gis_attachment\")",
            "setSource(\"gis\")"
        );
    }

    /**
     * 校验附件删除走物理删除而非逻辑删除。
     *
     * @throws Exception 文件读取异常
     */
    @Test
    void attachmentRemoveIsPhysicalDeleteNotLogical() throws Exception {
        Path root = repositoryRoot();
        String serviceSource = Files.readString(root.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisAttachmentServiceImpl.java"));
        String mapperSource = Files.readString(root.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisAttachmentMapper.java"));

        // 服务删除直接调用 Mapper 物理删除方法，不再走 MyBatis-Plus 逻辑删除的 deleteByIds。
        assertThat(serviceSource).contains("attachmentMapper.physicalDeleteByIds(attachmentIds)");
        assertThat(serviceSource).doesNotContain("attachmentMapper.deleteByIds(attachmentIds)");
        // Mapper 以原生 delete 语句移除记录行，不更新删除标志。
        assertThat(mapperSource).contains("delete from gis_attachment");
        assertThat(mapperSource).contains("int physicalDeleteByIds");
        assertThat(mapperSource).doesNotContain("update gis_attachment");
    }

    /**
     * 获取仓库根目录。
     *
     * @return 仓库根目录
     */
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
