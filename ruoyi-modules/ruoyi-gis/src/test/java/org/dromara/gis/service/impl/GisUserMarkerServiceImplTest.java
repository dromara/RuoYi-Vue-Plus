package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisUserMarker;
import org.dromara.gis.domain.bo.GisMarkerAttachmentBoToGisMarkerAttachmentMapperImpl;
import org.dromara.gis.domain.bo.GisMarkerHandleBoToGisMarkerHandleMapperImpl;
import org.dromara.gis.domain.bo.GisSpatialFeatureBo;
import org.dromara.gis.domain.bo.GisSpatialFeatureBoToGisSpatialFeatureMapperImpl;
import org.dromara.gis.domain.bo.GisUserMarkerBo;
import org.dromara.gis.domain.bo.GisUserMarkerBoToGisUserMarkerMapperImpl;
import org.dromara.gis.domain.vo.GisMarkerAttachmentVoToGisMarkerAttachmentMapperImpl;
import org.dromara.gis.domain.vo.GisMarkerHandleVoToGisMarkerHandleMapperImpl;
import org.dromara.gis.domain.vo.GisSpatialFeatureVoToGisSpatialFeatureMapperImpl;
import org.dromara.gis.domain.vo.GisUserMarkerVoToGisUserMarkerMapperImpl;
import org.dromara.gis.mapper.GisMarkerAttachmentMapper;
import org.dromara.gis.mapper.GisMarkerHandleMapper;
import org.dromara.gis.mapper.GisUserMarkerMapper;
import org.dromara.gis.service.IGisSpatialFeatureService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS用户标注服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisUserMarkerServiceImplTest.TestConfig.class)
public class GisUserMarkerServiceImplTest {

    @Autowired
    private GisUserMarkerMapper markerMapper;

    @Autowired
    private GisMarkerAttachmentMapper attachmentMapper;

    @Autowired
    private GisMarkerHandleMapper handleMapper;

    @Autowired
    private IGisSpatialFeatureService spatialFeatureService;

    @Autowired
    private GisUserMarkerServiceImpl service;

    @BeforeEach
    public void resetMock() {
        reset(markerMapper, attachmentMapper, handleMapper, spatialFeatureService);
    }

    @Test
    public void insertByBoRejectsDuplicateMarkerCode() {
        GisUserMarkerBo bo = buildBo();
        when(markerMapper.existsByMarkerCode("MK-001", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注编号已存在");

        verify(markerMapper, never()).insert(any(GisUserMarker.class));
        verify(spatialFeatureService, never()).upsertByBusiness(any(GisSpatialFeatureBo.class));
    }

    @Test
    public void insertByBoRejectsInvalidLongitude() {
        GisUserMarkerBo bo = buildBo();
        bo.setLongitude(181D);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("经度范围必须在-180到180之间");
    }

    @Test
    public void insertByBoWritesSpatialFeature() {
        GisUserMarkerBo bo = buildBo();
        when(markerMapper.existsByMarkerCode("MK-001", null)).thenReturn(false);
        when(markerMapper.insert(any(GisUserMarker.class))).thenAnswer(invocation -> {
            GisUserMarker marker = invocation.getArgument(0);
            marker.setMarkerId(30L);
            return 1;
        });

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisSpatialFeatureBo> captor = ArgumentCaptor.forClass(GisSpatialFeatureBo.class);
        verify(spatialFeatureService).upsertByBusiness(captor.capture());
        assertThat(captor.getValue().getFeatureType()).isEqualTo("user_annotation");
        assertThat(captor.getValue().getBusinessId()).isEqualTo(30L);
        assertThat(captor.getValue().getFeatureCode()).isEqualTo("MK-001");
        assertThat(captor.getValue().getFeatureName()).isEqualTo("巡查问题点");
    }

    @Test
    public void deleteWithValidByIdsCleansAttachmentsAndHandlesBeforeMarkers() {
        when(attachmentMapper.deleteByMarkerIds(List.of(30L))).thenReturn(2);
        when(handleMapper.deleteByMarkerIds(List.of(30L))).thenReturn(1);
        when(markerMapper.deleteByIds(List.of(30L))).thenReturn(1);

        Boolean result = service.deleteWithValidByIds(List.of(30L), true);

        assertThat(result).isTrue();
        verify(attachmentMapper).deleteByMarkerIds(List.of(30L));
        verify(handleMapper).deleteByMarkerIds(List.of(30L));
        verify(markerMapper).deleteByIds(List.of(30L));
    }

    private GisUserMarkerBo buildBo() {
        GisUserMarkerBo bo = new GisUserMarkerBo();
        bo.setDeptId(10L);
        bo.setEnterpriseId(1L);
        bo.setMarkerCode("MK-001");
        bo.setMarkerName("巡查问题点");
        bo.setMarkerType("problem");
        bo.setDescription("现场发现问题");
        bo.setLocationDesc("一号门东侧");
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setCoordinateSystem("GCJ02");
        bo.setVisibleScope("self");
        bo.setStatus("pending");
        bo.setRemark("测试标注");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisUserMarkerMapper markerMapper() {
            return mock(GisUserMarkerMapper.class);
        }

        @Bean
        GisMarkerAttachmentMapper attachmentMapper() {
            return mock(GisMarkerAttachmentMapper.class);
        }

        @Bean
        GisMarkerHandleMapper handleMapper() {
            return mock(GisMarkerHandleMapper.class);
        }

        @Bean
        IGisSpatialFeatureService spatialFeatureService() {
            return mock(IGisSpatialFeatureService.class);
        }

        @Bean
        GisUserMarkerServiceImpl gisUserMarkerService(
            GisUserMarkerMapper markerMapper,
            GisMarkerAttachmentMapper attachmentMapper,
            GisMarkerHandleMapper handleMapper,
            IGisSpatialFeatureService spatialFeatureService
        ) {
            return new GisUserMarkerServiceImpl(markerMapper, attachmentMapper, handleMapper, spatialFeatureService);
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
        GisMarkerHandleBoToGisMarkerHandleMapperImpl gisMarkerHandleBoToGisMarkerHandleMapper() {
            return new GisMarkerHandleBoToGisMarkerHandleMapperImpl();
        }

        @Bean
        GisMarkerHandleVoToGisMarkerHandleMapperImpl gisMarkerHandleVoToGisMarkerHandleMapper() {
            return new GisMarkerHandleVoToGisMarkerHandleMapperImpl();
        }

        @Bean
        GisSpatialFeatureBoToGisSpatialFeatureMapperImpl gisSpatialFeatureBoToGisSpatialFeatureMapper() {
            return new GisSpatialFeatureBoToGisSpatialFeatureMapperImpl();
        }

        @Bean
        GisSpatialFeatureVoToGisSpatialFeatureMapperImpl gisSpatialFeatureVoToGisSpatialFeatureMapper() {
            return new GisSpatialFeatureVoToGisSpatialFeatureMapperImpl();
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
