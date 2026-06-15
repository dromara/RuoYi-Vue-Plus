package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisMarkerAttachment;
import org.dromara.gis.domain.GisUserMarker;
import org.dromara.gis.domain.bo.GisMarkerAttachmentBo;
import org.dromara.gis.domain.bo.GisMarkerAttachmentBoToGisMarkerAttachmentMapperImpl;
import org.dromara.gis.domain.bo.GisMarkerHandleBoToGisMarkerHandleMapperImpl;
import org.dromara.gis.domain.bo.GisUserMarkerBoToGisUserMarkerMapperImpl;
import org.dromara.gis.domain.vo.GisMarkerAttachmentVoToGisMarkerAttachmentMapperImpl;
import org.dromara.gis.domain.vo.GisMarkerHandleVoToGisMarkerHandleMapperImpl;
import org.dromara.gis.domain.vo.GisUserMarkerVoToGisUserMarkerMapperImpl;
import org.dromara.gis.mapper.GisMarkerAttachmentMapper;
import org.dromara.gis.mapper.GisUserMarkerMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS标注附件服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisMarkerAttachmentServiceImplTest.TestConfig.class)
public class GisMarkerAttachmentServiceImplTest {

    @Autowired
    private GisMarkerAttachmentMapper attachmentMapper;

    @Autowired
    private GisUserMarkerMapper markerMapper;

    @Autowired
    private GisMarkerAttachmentServiceImpl service;

    @BeforeEach
    public void resetMock() {
        reset(attachmentMapper, markerMapper);
    }

    @Test
    public void insertByBoRejectsMissingMarker() {
        GisMarkerAttachmentBo bo = buildBo();
        when(markerMapper.selectById(30L)).thenReturn(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注不存在");

        verify(attachmentMapper, never()).insert(any(GisMarkerAttachment.class));
    }

    @Test
    public void insertByBoRejectsInvalidAttachmentType() {
        GisMarkerAttachmentBo bo = buildBo();
        bo.setAttachmentType("doc");
        when(markerMapper.selectById(30L)).thenReturn(new GisUserMarker());

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("附件类型不合法");
    }

    private GisMarkerAttachmentBo buildBo() {
        GisMarkerAttachmentBo bo = new GisMarkerAttachmentBo();
        bo.setMarkerId(30L);
        bo.setOssId(100L);
        bo.setAttachmentType("image");
        bo.setFileName("现场图片.jpg");
        bo.setSortOrder(1);
        bo.setStatus("0");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisMarkerAttachmentMapper attachmentMapper() {
            return mock(GisMarkerAttachmentMapper.class);
        }

        @Bean
        GisUserMarkerMapper markerMapper() {
            return mock(GisUserMarkerMapper.class);
        }

        @Bean
        GisMarkerAttachmentServiceImpl gisMarkerAttachmentService(
            GisMarkerAttachmentMapper attachmentMapper,
            GisUserMarkerMapper markerMapper
        ) {
            return new GisMarkerAttachmentServiceImpl(attachmentMapper, markerMapper);
        }

        @Bean
        GisMarkerAttachmentBoToGisMarkerAttachmentMapperImpl gisMarkerAttachmentBoToGisMarkerAttachmentMapper() {
            return new GisMarkerAttachmentBoToGisMarkerAttachmentMapperImpl();
        }

        @Bean
        GisMarkerAttachmentVoToGisMarkerAttachmentMapperImpl gisMarkerAttachmentVoToGisMarkerAttachmentMapper() {
            return new GisMarkerAttachmentVoToGisMarkerAttachmentMapperImpl();
        }

        @Bean
        GisUserMarkerBoToGisUserMarkerMapperImpl gisUserMarkerBoToGisUserMarkerMapper() {
            return new GisUserMarkerBoToGisUserMarkerMapperImpl();
        }

        @Bean
        GisUserMarkerVoToGisUserMarkerMapperImpl gisUserMarkerVoToGisUserMarkerMapper() {
            return new GisUserMarkerVoToGisUserMarkerMapperImpl();
        }

        @Bean
        GisMarkerHandleBoToGisMarkerHandleMapperImpl gisMarkerHandleBoToGisMarkerHandleMapper() {
            return new GisMarkerHandleBoToGisMarkerHandleMapperImpl();
        }

        @Bean
        GisMarkerHandleVoToGisMarkerHandleMapperImpl gisMarkerHandleVoToGisMarkerHandleMapper() {
            return new GisMarkerHandleVoToGisMarkerHandleMapperImpl();
        }

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        io.github.linpeilie.Converter converter(ApplicationContext applicationContext) {
            return new io.github.linpeilie.Converter(
                new io.github.linpeilie.mapstruct.SpringConverterFactory(applicationContext)
            );
        }
    }
}
