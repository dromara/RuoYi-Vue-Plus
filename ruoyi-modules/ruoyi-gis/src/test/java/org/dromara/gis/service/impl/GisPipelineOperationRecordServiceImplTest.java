package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisAttachment;
import org.dromara.gis.domain.GisPipelineOperationRecord;
import org.dromara.gis.domain.bo.GisPipelineOperationRecordBo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.enums.GisAttachmentBizTypeEnum;
import org.dromara.gis.enums.GisAttachmentTypeEnum;
import org.dromara.gis.enums.GisOssExtBizTypeEnum;
import org.dromara.gis.enums.GisOssExtSourceEnum;
import org.dromara.gis.mapper.GisAttachmentMapper;
import org.dromara.gis.mapper.GisPipelineOperationRecordMapper;
import org.dromara.gis.service.IGisPipelineService;
import org.dromara.system.api.OssService;
import org.dromara.system.api.domain.OssDTO;
import org.dromara.system.api.domain.OssExtDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.invocation.InvocationOnMock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS管网运维记录服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisPipelineOperationRecordServiceImplTest.TestConfig.class)
class GisPipelineOperationRecordServiceImplTest {

    @jakarta.annotation.Resource
    private GisPipelineOperationRecordMapper recordMapper;

    @jakarta.annotation.Resource
    private GisAttachmentMapper attachmentMapper;

    @jakarta.annotation.Resource
    private OssService ossService;

    @jakarta.annotation.Resource
    private IGisPipelineService pipelineService;

    @jakarta.annotation.Resource
    private GisPipelineOperationRecordServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(recordMapper, attachmentMapper, ossService, pipelineService);
    }

    @Test
    void insertByBoPersistsRecordWithPipelineIdAndDefaultOperationTime() {
        when(pipelineService.queryById(1L)).thenReturn(pipelineVo());
        when(recordMapper.insert(any(GisPipelineOperationRecord.class))).thenAnswer(this::insertRecordWithId);
        when(ossService.selectByIds("1001,1002"))
            .thenReturn(List.of(ossDtoWithoutRefId(1001L), ossDtoWithoutRefId(1002L)))
            .thenReturn(List.of(ossDtoForRecord(1001L), ossDtoForRecord(1002L)));
        when(ossService.updateExtByIds(any(), any(OssExtDTO.class))).thenReturn(true);
        when(attachmentMapper.insert(any(GisAttachment.class))).thenReturn(1);
        GisPipelineOperationRecordBo bo = buildBo();
        bo.setOperationTime(null);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisPipelineOperationRecord> captor = ArgumentCaptor.forClass(GisPipelineOperationRecord.class);
        verify(recordMapper).insert(captor.capture());
        assertThat(captor.getValue().getPipelineId()).isEqualTo(1L);
        assertThat(captor.getValue().getOperationContent()).isEqualTo("清淤巡检");
        assertThat(captor.getValue().getOperationTime()).isNotNull();
        ArgumentCaptor<GisAttachment> attachmentCaptor = ArgumentCaptor.forClass(GisAttachment.class);
        verify(attachmentMapper, times(2)).insert(attachmentCaptor.capture());
        assertThat(attachmentCaptor.getAllValues()).hasSize(2);
        assertThat(attachmentCaptor.getAllValues())
            .extracting(GisAttachment::getBizType, GisAttachment::getBizId, GisAttachment::getAttachmentType, GisAttachment::getOssId)
            .containsExactly(
                org.assertj.core.groups.Tuple.tuple(
                    GisAttachmentBizTypeEnum.OPERATION_RECORD.getCode(), "2001", GisAttachmentTypeEnum.SITE_IMAGE.getCode(), 1001L),
                org.assertj.core.groups.Tuple.tuple(
                    GisAttachmentBizTypeEnum.OPERATION_RECORD.getCode(), "2001", GisAttachmentTypeEnum.SITE_IMAGE.getCode(), 1002L)
            );
        assertThat(attachmentCaptor.getAllValues())
            .extracting(GisAttachment::getFileSize, GisAttachment::getContentType)
            .containsExactly(
                org.assertj.core.groups.Tuple.tuple(2048L, "image/jpeg"),
                org.assertj.core.groups.Tuple.tuple(2048L, "image/jpeg")
            );
    }

    @Test
    void insertByBoBackfillsOssRefIdWithRecordIdBeforeSavingAttachments() {
        when(pipelineService.queryById(1L)).thenReturn(pipelineVo());
        when(recordMapper.insert(any(GisPipelineOperationRecord.class))).thenAnswer(this::insertRecordWithId);
        when(ossService.selectByIds("1001,1002"))
            .thenReturn(List.of(ossDtoWithoutRefId(1001L), ossDtoWithoutRefId(1002L)))
            .thenReturn(List.of(ossDtoForRecord(1001L), ossDtoForRecord(1002L)));
        when(ossService.updateExtByIds(any(), any(OssExtDTO.class))).thenReturn(true);
        when(attachmentMapper.insert(any(GisAttachment.class))).thenReturn(1);

        Boolean result = service.insertByBo(buildBo());

        assertThat(result).isTrue();
        ArgumentCaptor<OssExtDTO> extCaptor = ArgumentCaptor.forClass(OssExtDTO.class);
        verify(ossService).updateExtByIds(eq(List.of(1001L, 1002L)), extCaptor.capture());
        assertThat(extCaptor.getValue().getRefId()).isEqualTo("2001");
        assertThat(extCaptor.getValue().getBizType()).isEqualTo(GisOssExtBizTypeEnum.GIS_ATTACHMENT.getCode());
        assertThat(extCaptor.getValue().getRefType()).isEqualTo(GisAttachmentBizTypeEnum.OPERATION_RECORD.getCode());
        assertThat(extCaptor.getValue().getSource()).isEqualTo(GisOssExtSourceEnum.GIS.getCode());
        ArgumentCaptor<GisAttachment> attachmentCaptor = ArgumentCaptor.forClass(GisAttachment.class);
        verify(attachmentMapper, times(2)).insert(attachmentCaptor.capture());
        assertThat(attachmentCaptor.getAllValues())
            .extracting(GisAttachment::getBizType, GisAttachment::getBizId, GisAttachment::getAttachmentType)
            .containsOnly(org.assertj.core.groups.Tuple.tuple(
                GisAttachmentBizTypeEnum.OPERATION_RECORD.getCode(), "2001", GisAttachmentTypeEnum.SITE_IMAGE.getCode()));
    }

    @Test
    void insertByBoRejectsOssAlreadyBoundToAnotherOperationRecord() {
        when(pipelineService.queryById(1L)).thenReturn(pipelineVo());
        when(recordMapper.insert(any(GisPipelineOperationRecord.class))).thenAnswer(this::insertRecordWithId);
        OssDTO oss = ossDtoWithoutRefId(1001L);
        oss.getExt().setRefId("9999");
        when(ossService.selectByIds("1001,1002")).thenReturn(List.of(oss, ossDtoWithoutRefId(1002L)));

        assertThatThrownBy(() -> service.insertByBo(buildBo()))
            .isInstanceOf(ServiceException.class)
            .hasMessage("现场图片OSS已绑定其他运维记录");
        verify(ossService, never()).updateExtByIds(any(), any(OssExtDTO.class));
        verify(attachmentMapper, never()).insert(any(GisAttachment.class));
    }

    @Test
    void deleteWithValidByIdsRejectsMissingRecord() {
        when(recordMapper.selectByIds(List.of(2001L, 2002L))).thenReturn(List.of(record(2001L)));

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(2001L, 2002L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("运维记录不存在或无权访问");
        verify(recordMapper, never()).deleteByIds(any(Collection.class));
    }

    @Test
    void deleteWithValidByIdsDeletesExistingRecords() {
        when(recordMapper.selectByIds(List.of(2001L, 2002L))).thenReturn(List.of(record(2001L), record(2002L)));
        when(recordMapper.deleteByIds(List.of(2001L, 2002L))).thenReturn(2);

        Boolean result = service.deleteWithValidByIds(List.of(2001L, 2002L), true);

        assertThat(result).isTrue();
        verify(recordMapper).deleteByIds(List.of(2001L, 2002L));
    }

    @Test
    void insertByBoRejectsMissingContent() {
        GisPipelineOperationRecordBo bo = buildBo();
        bo.setOperationContent(" ");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("运维内容不能为空");
        verify(recordMapper, never()).insert(any(GisPipelineOperationRecord.class));
    }

    @Test
    void insertByBoRejectsMissingOssRelation() {
        when(pipelineService.queryById(1L)).thenReturn(pipelineVo());
        when(recordMapper.insert(any(GisPipelineOperationRecord.class))).thenAnswer(this::insertRecordWithId);
        when(ossService.selectByIds("1001,1002")).thenReturn(List.of(ossDto(1001L)));
        GisPipelineOperationRecordBo bo = buildBo();

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("现场图片OSS不存在");
        verify(attachmentMapper, never()).insert(any(GisAttachment.class));
    }

    @Test
    void insertByBoRejectsOssWithoutGisAttachmentExt() {
        when(pipelineService.queryById(1L)).thenReturn(pipelineVo());
        when(recordMapper.insert(any(GisPipelineOperationRecord.class))).thenAnswer(this::insertRecordWithId);
        OssDTO oss = ossDto(1001L);
        oss.getExt().setBizType("avatar");
        when(ossService.selectByIds("1001,1002")).thenReturn(List.of(oss, ossDto(1002L)));
        GisPipelineOperationRecordBo bo = buildBo();

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("现场图片OSS业务信息不正确");
        verify(attachmentMapper, never()).insert(any(GisAttachment.class));
    }

    @Test
    void insertByBoRejectsMissingPipeline() {
        when(pipelineService.queryById(1L)).thenReturn(null);
        GisPipelineOperationRecordBo bo = buildBo();

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("管网不存在或无权访问");
    }

    private GisPipelineOperationRecordBo buildBo() {
        GisPipelineOperationRecordBo bo = new GisPipelineOperationRecordBo();
        bo.setPipelineId(1L);
        bo.setOperationTime(LocalDateTime.of(2026, 7, 14, 10, 0));
        bo.setOperationContent("清淤巡检");
        bo.setOperationUnit("运维一队");
        bo.setPrincipal("张三");
        bo.setOssIds(List.of(1001L, 1002L));
        return bo;
    }

    private int insertRecordWithId(InvocationOnMock invocation) {
        GisPipelineOperationRecord record = invocation.getArgument(0);
        record.setRecordId(2001L);
        return 1;
    }

    private OssDTO ossDto(Long ossId) {
        OssExtDTO ext = new OssExtDTO();
        ext.setBizType(GisOssExtBizTypeEnum.GIS_ATTACHMENT.getCode());
        ext.setRefType(GisAttachmentBizTypeEnum.OPERATION_RECORD.getCode());
        ext.setRefId("PIPE-001");
        ext.setSource(GisOssExtSourceEnum.GIS.getCode());
        ext.setIsTemp(false);
        ext.setFileSize(2048L);
        ext.setContentType("image/jpeg");
        OssDTO dto = new OssDTO();
        dto.setOssId(ossId);
        dto.setOriginalName("现场图片" + ossId + ".jpg");
        dto.setFileName("site-image-" + ossId + ".jpg");
        dto.setFileSuffix(".jpg");
        dto.setExt(ext);
        return dto;
    }

    private OssDTO ossDtoWithoutRefId(Long ossId) {
        OssDTO dto = ossDto(ossId);
        dto.getExt().setRefId(null);
        return dto;
    }

    private OssDTO ossDtoForRecord(Long ossId) {
        OssDTO dto = ossDto(ossId);
        dto.getExt().setRefId("2001");
        return dto;
    }

    private GisPipelineOperationRecord record(Long recordId) {
        GisPipelineOperationRecord record = new GisPipelineOperationRecord();
        record.setRecordId(recordId);
        record.setPipelineId(1L);
        return record;
    }

    private GisPipelineVo pipelineVo() {
        GisPipelineVo vo = new GisPipelineVo();
        vo.setPipelineId(1L);
        vo.setPipelineCode("PIPE-001");
        vo.setPipelineName("雨水管网");
        return vo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisPipelineOperationRecordMapper recordMapper() {
            return mock(GisPipelineOperationRecordMapper.class);
        }

        @Bean
        GisAttachmentMapper attachmentMapper() {
            return mock(GisAttachmentMapper.class);
        }

        @Bean
        OssService ossService() {
            return mock(OssService.class);
        }

        @Bean
        IGisPipelineService pipelineService() {
            return mock(IGisPipelineService.class);
        }

        @Bean
        GisPipelineOperationRecordServiceImpl service(GisPipelineOperationRecordMapper recordMapper,
                                                      GisAttachmentMapper attachmentMapper,
                                                      OssService ossService,
                                                      IGisPipelineService pipelineService) {
            return new GisPipelineOperationRecordServiceImpl(recordMapper, attachmentMapper, ossService, pipelineService);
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
