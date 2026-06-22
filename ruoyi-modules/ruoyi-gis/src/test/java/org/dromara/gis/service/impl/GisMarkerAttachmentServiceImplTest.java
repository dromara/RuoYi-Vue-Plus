package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisMarkerAttachment;
import org.dromara.gis.domain.vo.GisMarkerAttachmentVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.mapper.GisMarkerAttachmentMapper;
import org.dromara.gis.service.IGisMarkerService;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS标注图片服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisMarkerAttachmentServiceImplTest.TestConfig.class)
class GisMarkerAttachmentServiceImplTest {

    @jakarta.annotation.Resource
    private GisMarkerAttachmentMapper attachmentMapper;

    @jakarta.annotation.Resource
    private IGisMarkerService markerService;

    @jakarta.annotation.Resource
    private ISysOssService ossService;

    @jakarta.annotation.Resource
    private GisMarkerAttachmentServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(attachmentMapper, markerService, ossService);
    }

    @Test
    void uploadPersistsAttachmentAndReturnsDownloadUrl() {
        when(markerService.queryById(1L)).thenReturn(markerVo());
        when(attachmentMapper.countByMarkerId(1L)).thenReturn(0L);
        when(ossService.upload(any(MultipartFile.class), any(SysOssExt.class))).thenReturn(ossVo());
        when(attachmentMapper.insert(any(GisMarkerAttachment.class))).thenAnswer(invocation -> {
            GisMarkerAttachment attachment = invocation.getArgument(0);
            attachment.setAttachmentId(10L);
            return 1;
        });

        GisMarkerAttachmentVo result = service.upload(1L, imageFile("site.jpg", "image/jpeg", 128));

        assertThat(result.getAttachmentId()).isEqualTo(10L);
        assertThat(result.getMarkerId()).isEqualTo(1L);
        assertThat(result.getOssId()).isEqualTo(99L);
        assertThat(result.getFileName()).isEqualTo("site.jpg");
        assertThat(result.getDownloadUrl()).isEqualTo("/gis/marker/attachments/10/download");
        ArgumentCaptor<SysOssExt> extCaptor = ArgumentCaptor.forClass(SysOssExt.class);
        verify(ossService).upload(any(MultipartFile.class), extCaptor.capture());
        assertThat(extCaptor.getValue().getBizType()).isEqualTo("gis_marker_attachment");
        assertThat(extCaptor.getValue().getRefType()).isEqualTo("GIS_MARKER");
        assertThat(extCaptor.getValue().getRefId()).isEqualTo("1");
    }

    @Test
    void uploadRejectsInvalidInputAndLimits() {
        assertThatThrownBy(() -> service.upload(null, imageFile("site.jpg", "image/jpeg", 128)))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注点ID不能为空");

        assertThatThrownBy(() -> service.upload(1L, null))
            .isInstanceOf(ServiceException.class)
            .hasMessage("上传文件不能为空");

        assertThatThrownBy(() -> service.upload(1L, imageFile("site.gif", "image/gif", 128)))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注图片格式不正确");

        assertThatThrownBy(() -> service.upload(1L, imageFile("site.jpg", "image/jpeg", 2 * 1024 * 1024 + 1)))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注图片大小不能超过2MB");

        when(markerService.queryById(1L)).thenReturn(markerVo());
        when(attachmentMapper.countByMarkerId(1L)).thenReturn(9L);
        assertThatThrownBy(() -> service.upload(1L, imageFile("site.jpg", "image/jpeg", 128)))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注图片数量不能超过9张");
    }

    @Test
    void queryListByMarkerIdFillsDownloadUrl() {
        when(markerService.queryById(1L)).thenReturn(markerVo());
        GisMarkerAttachmentVo attachment = attachmentVo(10L, 1L, 99L);
        when(attachmentMapper.selectVoList(any())).thenReturn(List.of(attachment));

        List<GisMarkerAttachmentVo> result = service.queryListByMarkerId(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getDownloadUrl()).isEqualTo("/gis/marker/attachments/10/download");
        verify(markerService).queryById(1L);
    }

    @Test
    void uploadCleansOssWhenAttachmentSaveFails() {
        when(markerService.queryById(1L)).thenReturn(markerVo());
        when(attachmentMapper.countByMarkerId(1L)).thenReturn(0L);
        when(ossService.upload(any(MultipartFile.class), any(SysOssExt.class))).thenReturn(ossVo());
        when(attachmentMapper.insert(any(GisMarkerAttachment.class))).thenReturn(0);

        assertThatThrownBy(() -> service.upload(1L, imageFile("site.jpg", "image/jpeg", 128)))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注图片保存失败");
        verify(ossService).deleteWithValidByIds(List.of(99L), true);
    }

    @Test
    void downloadChecksAttachmentAndMarkerBeforeDelegatingToOss() {
        GisMarkerAttachmentVo attachment = attachmentVo(10L, 1L, 99L);
        when(attachmentMapper.selectVoById(10L)).thenReturn(attachment);
        when(markerService.queryById(1L)).thenReturn(markerVo());
        ResponseEntity<byte[]> response = ResponseEntity.ok("image".getBytes(StandardCharsets.UTF_8));
        when(ossService.download(99L)).thenReturn(response);

        ResponseEntity<byte[]> result = service.download(10L);

        assertThat(result.getBody()).isEqualTo("image".getBytes(StandardCharsets.UTF_8));
        verify(markerService).queryById(1L);
        verify(ossService).download(99L);
    }

    @Test
    void downloadRejectsMissingAttachment() {
        when(attachmentMapper.selectVoById(10L)).thenReturn(null);

        assertThatThrownBy(() -> service.download(10L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注图片不存在");
    }

    @Test
    void deleteChecksMarkerRemovesAttachmentAndOssObject() {
        GisMarkerAttachmentVo attachment = attachmentVo(10L, 1L, 99L);
        when(attachmentMapper.selectVoById(10L)).thenReturn(attachment);
        when(markerService.queryById(1L)).thenReturn(markerVo());
        when(attachmentMapper.deleteByIds(List.of(10L))).thenReturn(1);
        when(ossService.deleteWithValidByIds(List.of(99L), true)).thenReturn(true);

        Boolean result = service.deleteWithValidByIds(List.of(10L));

        assertThat(result).isTrue();
        verify(attachmentMapper).deleteByIds(List.of(10L));
        verify(ossService).deleteWithValidByIds(List.of(99L), true);
    }

    @Test
    void deleteRejectsEmptyIdsAndMissingAttachment() {
        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of()))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注图片ID不能为空");

        when(attachmentMapper.selectVoById(10L)).thenReturn(null);
        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(10L)))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注图片不存在");
    }

    private MockMultipartFile imageFile(String fileName, String contentType, int size) {
        byte[] content = "x".repeat(size).getBytes(StandardCharsets.UTF_8);
        return new MockMultipartFile("file", fileName, contentType, content);
    }

    private GisMarkerVo markerVo() {
        GisMarkerVo marker = new GisMarkerVo();
        marker.setMarkerId(1L);
        marker.setMarkerName("现场标注");
        marker.setLongitude(120.11);
        marker.setLatitude(30.22);
        return marker;
    }

    private SysOssVo ossVo() {
        SysOssVo oss = new SysOssVo();
        oss.setOssId(99L);
        oss.setOriginalName("site.jpg");
        oss.setFileName("site.jpg");
        oss.setUrl("https://oss.example/site.jpg");
        return oss;
    }

    private GisMarkerAttachmentVo attachmentVo(Long attachmentId, Long markerId, Long ossId) {
        GisMarkerAttachmentVo attachment = new GisMarkerAttachmentVo();
        attachment.setAttachmentId(attachmentId);
        attachment.setMarkerId(markerId);
        attachment.setOssId(ossId);
        return attachment;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisMarkerAttachmentMapper attachmentMapper() {
            return mock(GisMarkerAttachmentMapper.class);
        }

        @Bean
        IGisMarkerService markerService() {
            return mock(IGisMarkerService.class);
        }

        @Bean
        ISysOssService ossService() {
            return mock(ISysOssService.class);
        }

        @Bean
        GisMarkerAttachmentServiceImpl gisMarkerAttachmentService(GisMarkerAttachmentMapper attachmentMapper,
                                                                  IGisMarkerService markerService,
                                                                  ISysOssService ossService) {
            return new GisMarkerAttachmentServiceImpl(attachmentMapper, markerService, ossService);
        }

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        io.github.linpeilie.Converter converter() {
            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
        }
    }
}
