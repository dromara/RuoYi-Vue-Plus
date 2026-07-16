package org.dromara.gis.service.impl;

import org.dromara.common.core.enums.OssExtBizTypeEnum;
import org.dromara.common.core.enums.OssExtSourceEnum;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisAttachment;
import org.dromara.gis.domain.vo.GisAttachmentVo;
import org.dromara.gis.mapper.GisAttachmentMapper;
import org.dromara.gis.service.GisAttachmentBizContext;
import org.dromara.gis.service.GisAttachmentBizResolver;
import org.dromara.system.domain.SysOssExt;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.service.ISysOssService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS通用附件服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisAttachmentServiceImplTest.TestConfig.class)
class GisAttachmentServiceImplTest {

    @jakarta.annotation.Resource
    private GisAttachmentMapper attachmentMapper;

    @jakarta.annotation.Resource
    private GisAttachmentBizResolver bizResolver;

    @jakarta.annotation.Resource
    private ISysOssService ossService;

    @jakarta.annotation.Resource
    private GisAttachmentServiceImpl service;

    /**
     * 重置Mock对象。
     */
    @BeforeEach
    void resetMock() {
        reset(attachmentMapper, bizResolver, ossService);
    }

    /**
     * 校验通用附件上传保存完整元数据。
     */
    @Test
    void uploadPersistsGeneralAttachmentMetadata() {
        when(bizResolver.resolve("ENTERPRISE", "ENT-001")).thenReturn(enterpriseContext());
        when(attachmentMapper.countByBiz("ENTERPRISE", "ENT-001", "INTERNAL_MATERIAL")).thenReturn(0L);
        when(ossService.upload(any(MultipartFile.class), any(SysOssExt.class))).thenReturn(ossVo("report.pdf", ".pdf"));
        when(attachmentMapper.insert(any(GisAttachment.class))).thenAnswer(invocation -> {
            GisAttachment attachment = invocation.getArgument(0);
            attachment.setAttachmentId(10L);
            return 1;
        });

        GisAttachmentVo result = service.upload(
            "ENTERPRISE", "ENT-001", "INTERNAL_MATERIAL", "年度巡检材料", file("report.pdf", "application/pdf", 128));

        assertThat(result.getAttachmentId()).isEqualTo(10L);
        assertThat(result.getBizType()).isEqualTo("ENTERPRISE");
        assertThat(result.getBizId()).isEqualTo("ENT-001");
        assertThat(result.getAttachmentType()).isEqualTo("INTERNAL_MATERIAL");
        assertThat(result.getOssId()).isEqualTo(99L);
        assertThat(result.getFileName()).isEqualTo("report.pdf");
        assertThat(result.getFileExtension()).isEqualTo(".pdf");
        assertThat(result.getRemark()).isEqualTo("年度巡检材料");
        assertThat(result.getFileUrl()).isNull();
        assertThat(result.getThumbnailUrl()).isNull();
        ArgumentCaptor<SysOssExt> captor = ArgumentCaptor.forClass(SysOssExt.class);
        verify(ossService).upload(any(MultipartFile.class), captor.capture());
        assertThat(captor.getValue().getBizType()).isEqualTo(OssExtBizTypeEnum.GIS_ATTACHMENT.getCode());
        assertThat(captor.getValue().getRefType()).isEqualTo("ENTERPRISE");
        assertThat(captor.getValue().getRefId()).isEqualTo("ENT-001");
        assertThat(captor.getValue().getSource()).isEqualTo(OssExtSourceEnum.GIS.getCode());
        assertThat(captor.getValue().getRemark()).isEqualTo("年度巡检材料");
    }

    /**
     * 校验附件URL字段仅通过OSS ID翻译派生。
     */
    @Test
    void attachmentVoTranslatesUrlsFromOssIds() throws NoSuchFieldException {
        assertThat(GisAttachment.class.getDeclaredField("thumbnailOssId").getType()).isEqualTo(Long.class);
        assertThat(GisAttachmentVo.class.getDeclaredField("thumbnailOssId").getType()).isEqualTo(Long.class);
        assertThatCode(() -> GisAttachment.class.getDeclaredField("fileUrl")).isInstanceOf(NoSuchFieldException.class);
        assertThatCode(() -> GisAttachment.class.getDeclaredField("thumbnailUrl")).isInstanceOf(NoSuchFieldException.class);
        assertThatCode(() -> GisAttachmentVo.class.getDeclaredField("downloadUrl")).isInstanceOf(NoSuchFieldException.class);
        assertThatCode(() -> GisAttachmentVo.class.getDeclaredField("contentType")).isInstanceOf(NoSuchFieldException.class);

        Translation fileUrl = GisAttachmentVo.class.getDeclaredField("fileUrl").getAnnotation(Translation.class);
        Translation thumbnailUrl = GisAttachmentVo.class.getDeclaredField("thumbnailUrl").getAnnotation(Translation.class);
        assertThat(fileUrl.type()).isEqualTo(TransConstant.OSS_ID_TO_URL);
        assertThat(fileUrl.mapper()).isEqualTo("ossId");
        assertThat(thumbnailUrl.type()).isEqualTo(TransConstant.OSS_ID_TO_URL);
        assertThat(thumbnailUrl.mapper()).isEqualTo("thumbnailOssId");
    }

    /**
     * 校验标注图片保留格式、大小和数量限制。
     */
    @Test
    void markerImageKeepsOriginalLimits() {
        when(bizResolver.resolve("MARKER", "MARKER-001")).thenReturn(markerContext());

        assertThatThrownBy(() -> service.upload(
            "MARKER", "MARKER-001", "MARKER_IMAGE", null, file("site.gif", "image/gif", 128)))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注图片格式不正确");

        assertThatThrownBy(() -> service.upload(
            "MARKER", "MARKER-001", "MARKER_IMAGE", null, file("site.jpg", "image/jpeg", 2 * 1024 * 1024 + 1)))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注图片大小不能超过2MB");

        when(attachmentMapper.countByBiz("MARKER", "MARKER-001", "MARKER_IMAGE")).thenReturn(9L);
        assertThatThrownBy(() -> service.upload(
            "MARKER", "MARKER-001", "MARKER_IMAGE", null, file("site.jpg", "image/jpeg", 128)))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注图片数量不能超过9张");
    }

    /**
     * 校验非标注附件不套用图片白名单。
     */
    @Test
    void nonMarkerAttachmentDoesNotUseImageWhitelist() {
        when(bizResolver.resolve("ENTERPRISE", "ENT-001")).thenReturn(enterpriseContext());
        when(attachmentMapper.countByBiz("ENTERPRISE", "ENT-001", "INTERNAL_MATERIAL")).thenReturn(0L);
        when(ossService.upload(any(MultipartFile.class), any(SysOssExt.class))).thenReturn(ossVo("archive.zip", ".zip"));
        when(attachmentMapper.insert(any(GisAttachment.class))).thenReturn(1);

        assertThatCode(() -> service.upload(
            "ENTERPRISE", "ENT-001", "INTERNAL_MATERIAL", null, file("archive.zip", "application/zip", 128)))
            .doesNotThrowAnyException();
    }

    /**
     * 校验非法附件类型和空文件被拒绝。
     */
    @Test
    void uploadRejectsInvalidAttachmentTypeAndEmptyFile() {
        when(bizResolver.resolve("ENTERPRISE", "ENT-001")).thenReturn(enterpriseContext());

        assertThatThrownBy(() -> service.upload("ENTERPRISE", "ENT-001", "UNKNOWN", null, file("a.txt", "text/plain", 1)))
            .isInstanceOf(ServiceException.class)
            .hasMessage("附件类型不正确");

        assertThatThrownBy(() -> service.upload("ENTERPRISE", "ENT-001", "OTHER", null, null))
            .isInstanceOf(ServiceException.class)
            .hasMessage("上传文件不能为空");
    }

    /**
     * 校验附件列表只返回业务附件并校验访问权限。
     */
    @Test
    void queryListChecksBusinessAndReturnsAttachments() {
        when(bizResolver.resolve("ENTERPRISE", "ENT-001")).thenReturn(enterpriseContext());
        GisAttachmentVo attachment = attachmentVo(10L, "ENTERPRISE", "ENT-001", 99L);
        when(attachmentMapper.selectVoList(any())).thenReturn(List.of(attachment));

        List<GisAttachmentVo> result = service.queryList("ENTERPRISE", "ENT-001", "INTERNAL_MATERIAL");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getAttachmentId()).isEqualTo(10L);
        verify(bizResolver).resolve("ENTERPRISE", "ENT-001");
    }

    /**
     * 校验附件保存失败时清理OSS对象。
     */
    @Test
    void uploadCleansOssWhenAttachmentSaveFails() {
        when(bizResolver.resolve("ENTERPRISE", "ENT-001")).thenReturn(enterpriseContext());
        when(attachmentMapper.countByBiz("ENTERPRISE", "ENT-001", "OTHER")).thenReturn(0L);
        when(ossService.upload(any(MultipartFile.class), any(SysOssExt.class))).thenReturn(ossVo("a.txt", ".txt"));
        when(attachmentMapper.insert(any(GisAttachment.class))).thenReturn(0);

        assertThatThrownBy(() -> service.upload(
            "ENTERPRISE", "ENT-001", "OTHER", null, file("a.txt", "text/plain", 128)))
            .isInstanceOf(ServiceException.class)
            .hasMessage("附件保存失败");
        verify(ossService).deleteWithValidByIds(List.of(99L), true);
    }

    /**
     * 校验下载前重新校验关联业务访问权限。
     */
    @Test
    void downloadChecksBusinessBeforeDelegatingToOss() {
        GisAttachmentVo attachment = attachmentVo(10L, "ENTERPRISE", "ENT-001", 99L);
        when(attachmentMapper.selectVoById(10L)).thenReturn(attachment);
        when(bizResolver.resolve("ENTERPRISE", "ENT-001")).thenReturn(enterpriseContext());
        ResponseEntity<byte[]> response = ResponseEntity.ok("file".getBytes(StandardCharsets.UTF_8));
        when(ossService.download(99L)).thenReturn(response);

        ResponseEntity<byte[]> result = service.download(10L);

        assertThat(result.getBody()).isEqualTo("file".getBytes(StandardCharsets.UTF_8));
        verify(bizResolver).resolve("ENTERPRISE", "ENT-001");
        verify(ossService).download(99L);
    }

    /**
     * 校验删除前检查全部业务权限并删除OSS对象。
     */
    @Test
    void deleteChecksAllBusinessReferencesAndRemovesOssObjects() {
        GisAttachmentVo first = attachmentVo(10L, "ENTERPRISE", "ENT-001", 99L);
        GisAttachmentVo second = attachmentVo(11L, "MARKER", "MARKER-001", 100L);
        when(attachmentMapper.selectVoById(10L)).thenReturn(first);
        when(attachmentMapper.selectVoById(11L)).thenReturn(second);
        when(bizResolver.resolve("ENTERPRISE", "ENT-001")).thenReturn(enterpriseContext());
        when(bizResolver.resolve("MARKER", "MARKER-001")).thenReturn(markerContext());
        when(attachmentMapper.deleteByIds(List.of(10L, 11L))).thenReturn(2);
        when(ossService.deleteWithValidByIds(List.of(99L, 100L), true)).thenReturn(true);

        Boolean result = service.deleteWithValidByIds(List.of(10L, 11L));

        assertThat(result).isTrue();
        verify(bizResolver).resolve("ENTERPRISE", "ENT-001");
        verify(bizResolver).resolve("MARKER", "MARKER-001");
        verify(attachmentMapper).deleteByIds(List.of(10L, 11L));
        verify(ossService).deleteWithValidByIds(List.of(99L, 100L), true);
    }

    /**
     * 构造上传文件。
     *
     * @param fileName    文件名
     * @param contentType MIME类型
     * @param size        文件大小
     * @return 上传文件
     */
    private MockMultipartFile file(String fileName, String contentType, int size) {
        byte[] content = "x".repeat(size).getBytes(StandardCharsets.UTF_8);
        return new MockMultipartFile("file", fileName, contentType, content);
    }

    /**
     * 构造企业上下文。
     *
     * @return 企业上下文
     */
    private GisAttachmentBizContext enterpriseContext() {
        return new GisAttachmentBizContext("ENTERPRISE", "ENT-001", "示例企业", null, null);
    }

    /**
     * 构造标注上下文。
     *
     * @return 标注上下文
     */
    private GisAttachmentBizContext markerContext() {
        return new GisAttachmentBizContext("MARKER", "MARKER-001", "现场标注", 120.11, 30.22);
    }

    /**
     * 构造OSS响应。
     *
     * @param fileName 文件名
     * @param suffix   文件扩展名
     * @return OSS响应
     */
    private SysOssVo ossVo(String fileName, String suffix) {
        SysOssVo oss = new SysOssVo();
        oss.setOssId(99L);
        oss.setOriginalName(fileName);
        oss.setFileName(fileName);
        oss.setFileSuffix(suffix);
        oss.setUrl("https://oss.example/" + fileName);
        return oss;
    }

    /**
     * 构造附件响应。
     *
     * @param attachmentId 附件ID
     * @param bizType      业务类型
     * @param bizId        业务标识
     * @param ossId        OSS对象ID
     * @return 附件响应
     */
    private GisAttachmentVo attachmentVo(Long attachmentId, String bizType, String bizId, Long ossId) {
        GisAttachmentVo attachment = new GisAttachmentVo();
        attachment.setAttachmentId(attachmentId);
        attachment.setBizType(bizType);
        attachment.setBizId(bizId);
        attachment.setOssId(ossId);
        return attachment;
    }

    /**
     * 测试配置。
     *
     * @author Liu Hao
     */
    @Configuration
    static class TestConfig {

        /**
         * 创建附件Mapper Mock。
         *
         * @return 附件Mapper Mock
         */
        @Bean
        GisAttachmentMapper attachmentMapper() {
            return mock(GisAttachmentMapper.class);
        }

        /**
         * 创建业务解析器Mock。
         *
         * @return 业务解析器Mock
         */
        @Bean
        GisAttachmentBizResolver bizResolver() {
            return mock(GisAttachmentBizResolver.class);
        }

        /**
         * 创建OSS服务Mock。
         *
         * @return OSS服务Mock
         */
        @Bean
        ISysOssService ossService() {
            return mock(ISysOssService.class);
        }

        /**
         * 创建附件服务。
         *
         * @param attachmentMapper 附件Mapper
         * @param bizResolver      业务解析器
         * @param ossService       OSS服务
         * @return 附件服务
         */
        @Bean
        GisAttachmentServiceImpl gisAttachmentService(GisAttachmentMapper attachmentMapper,
                                                       GisAttachmentBizResolver bizResolver,
                                                       ISysOssService ossService) {
            return new GisAttachmentServiceImpl(attachmentMapper, bizResolver, ossService);
        }

        /**
         * 创建Spring工具。
         *
         * @return Spring工具
         */
        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        /**
         * 创建测试转换器。
         *
         * @return 测试转换器
         */
        @Bean
        io.github.linpeilie.Converter converter() {
            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
        }
    }
}
