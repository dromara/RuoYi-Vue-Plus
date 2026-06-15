package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisMarkerHandle;
import org.dromara.gis.domain.GisUserMarker;
import org.dromara.gis.domain.bo.GisMarkerAttachmentBoToGisMarkerAttachmentMapperImpl;
import org.dromara.gis.domain.bo.GisMarkerHandleBo;
import org.dromara.gis.domain.bo.GisMarkerHandleBoToGisMarkerHandleMapperImpl;
import org.dromara.gis.domain.bo.GisUserMarkerBoToGisUserMarkerMapperImpl;
import org.dromara.gis.domain.vo.GisMarkerAttachmentVoToGisMarkerAttachmentMapperImpl;
import org.dromara.gis.domain.vo.GisMarkerHandleVoToGisMarkerHandleMapperImpl;
import org.dromara.gis.domain.vo.GisUserMarkerVoToGisUserMarkerMapperImpl;
import org.dromara.gis.mapper.GisMarkerHandleMapper;
import org.dromara.gis.mapper.GisUserMarkerMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS标注处理记录服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisMarkerHandleServiceImplTest.TestConfig.class)
public class GisMarkerHandleServiceImplTest {

    @Autowired
    private GisMarkerHandleMapper handleMapper;

    @Autowired
    private GisUserMarkerMapper markerMapper;

    @Autowired
    private GisMarkerHandleServiceImpl service;

    @BeforeEach
    public void resetMock() {
        reset(handleMapper, markerMapper);
    }

    @Test
    public void insertByBoRejectsMissingMarker() {
        GisMarkerHandleBo bo = buildBo();
        when(markerMapper.selectById(30L)).thenReturn(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注不存在");
    }

    @Test
    public void insertByBoUpdatesMarkerStatus() {
        GisMarkerHandleBo bo = buildBo();
        when(markerMapper.selectById(30L)).thenReturn(new GisUserMarker());
        when(handleMapper.insert(any(GisMarkerHandle.class))).thenReturn(1);
        when(markerMapper.updateById(any(GisUserMarker.class))).thenReturn(1);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisUserMarker> captor = ArgumentCaptor.forClass(GisUserMarker.class);
        verify(markerMapper).updateById(captor.capture());
        assertThat(captor.getValue().getMarkerId()).isEqualTo(30L);
        assertThat(captor.getValue().getStatus()).isEqualTo("handled");
    }

    private GisMarkerHandleBo buildBo() {
        GisMarkerHandleBo bo = new GisMarkerHandleBo();
        bo.setMarkerId(30L);
        bo.setHandleStatus("handled");
        bo.setHandleContent("现场已处理");
        bo.setHandleResult("完成");
        bo.setHandlerId(1L);
        bo.setHandlerName("管理员");
        bo.setStatus("0");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisMarkerHandleMapper handleMapper() {
            return mock(GisMarkerHandleMapper.class);
        }

        @Bean
        GisUserMarkerMapper markerMapper() {
            return mock(GisUserMarkerMapper.class);
        }

        @Bean
        GisMarkerHandleServiceImpl gisMarkerHandleService(
            GisMarkerHandleMapper handleMapper,
            GisUserMarkerMapper markerMapper
        ) {
            return new GisMarkerHandleServiceImpl(handleMapper, markerMapper);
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
        GisUserMarkerBoToGisUserMarkerMapperImpl gisUserMarkerBoToGisUserMarkerMapper() {
            return new GisUserMarkerBoToGisUserMarkerMapperImpl();
        }

        @Bean
        GisUserMarkerVoToGisUserMarkerMapperImpl gisUserMarkerVoToGisUserMarkerMapper() {
            return new GisUserMarkerVoToGisUserMarkerMapperImpl();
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
