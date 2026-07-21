package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisMarker;
import org.dromara.gis.domain.bo.GisMarkerBo;
import org.dromara.gis.domain.bo.GisMarkerProcessRecordBo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMarkerMapper;
import org.dromara.gis.service.IGisMarkerProcessRecordService;
import org.dromara.system.api.BusinessCodeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS用户标注点服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisMarkerServiceImplTest.TestConfig.class)
class GisMarkerServiceImplTest {

    @jakarta.annotation.Resource
    private GisMarkerMapper markerMapper;

    @jakarta.annotation.Resource
    private GisEnterpriseMapper enterpriseMapper;

    @jakarta.annotation.Resource
    private IGisMarkerProcessRecordService processRecordService;

    @jakarta.annotation.Resource
    private BusinessCodeService businessCodeService;

    @jakarta.annotation.Resource
    private GisRelationResponseAssembler relationResponseAssembler;

    @jakarta.annotation.Resource
    private GisMarkerServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(markerMapper, enterpriseMapper, processRecordService, businessCodeService, relationResponseAssembler);
    }

    @Test
    void insertByBoFillsDefaultsAndPersistsMarker() {
        GisMarkerBo bo = buildBo();
        bo.setMarkerCode(null);
        bo.setProcessStatus(null);
        bo.setMarkerTime(null);
        bo.setCreateUserId(null);
        bo.setStatus(null);
        when(businessCodeService.generateCode("marker", Map.of())).thenReturn("MK-20260624-0001");
        when(markerMapper.insert(any(GisMarker.class))).thenAnswer(invocation -> {
            GisMarker marker = invocation.getArgument(0);
            marker.setMarkerId(1L);
            return 1;
        });

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisMarker> captor = ArgumentCaptor.forClass(GisMarker.class);
        verify(markerMapper).insert(captor.capture());
        assertThat(captor.getValue().getMarkerCode()).isEqualTo("MK-20260624-0001");
        assertThat(captor.getValue().getProcessStatus()).isEqualTo("PENDING");
        assertThat(captor.getValue().getMarkerTime()).isNotNull();
        assertThat(captor.getValue().getCreateUserId()).isEqualTo(0L);
        assertThat(captor.getValue().getStatus()).isEqualTo("0");
    }

    @Test
    void insertByBoRejectsDuplicateMarkerCode() {
        GisMarkerBo bo = buildBo();
        when(markerMapper.existsByMarkerCode("MK-001", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注编号已存在");

        verify(markerMapper, never()).insert(any(GisMarker.class));
    }

    @Test
    void insertByBoRejectsInvalidMarkerType() {
        GisMarkerBo bo = buildBo();
        bo.setMarkerType("BAD");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注类型不正确");
    }

    @Test
    void insertByBoRejectsInvalidVisibilityScope() {
        GisMarkerBo bo = buildBo();
        bo.setVisibilityScope("BAD");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("可见范围不正确");
    }

    @Test
    void insertByBoRejectsInvalidCoordinate() {
        GisMarkerBo bo = buildBo();
        bo.setLongitude(200D);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注坐标不正确");
    }

    @Test
    void updateByBoKeepsExistingProcessStatusOutOfNormalEdit() {
        GisMarkerBo bo = buildBo();
        bo.setMarkerId(1L);
        bo.setProcessStatus("CLOSED");
        when(markerMapper.selectVoById(1L)).thenReturn(accessibleMarker(1L));
        when(markerMapper.updateById(any(GisMarker.class))).thenReturn(1);

        Boolean result = service.updateByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisMarker> captor = ArgumentCaptor.forClass(GisMarker.class);
        verify(markerMapper).updateById(captor.capture());
        assertThat(captor.getValue().getMarkerId()).isEqualTo(1L);
        assertThat(captor.getValue().getProcessStatus()).isNull();
    }

    @Test
    void updateStatusWritesProcessRecord() {
        when(markerMapper.selectVoById(1L)).thenReturn(accessibleMarker(1L));
        when(processRecordService.insertByBo(any(GisMarkerProcessRecordBo.class))).thenReturn(true);
        when(markerMapper.updateById(any(GisMarker.class))).thenReturn(1);

        Boolean result = service.updateStatus(1L, "PROCESSING");

        assertThat(result).isTrue();
        ArgumentCaptor<GisMarkerProcessRecordBo> recordCaptor = ArgumentCaptor.forClass(GisMarkerProcessRecordBo.class);
        verify(processRecordService).insertByBo(recordCaptor.capture());
        assertThat(recordCaptor.getValue().getMarkerId()).isEqualTo(1L);
        assertThat(recordCaptor.getValue().getBeforeStatus()).isEqualTo("PENDING");
        assertThat(recordCaptor.getValue().getAfterStatus()).isEqualTo("PROCESSING");
        assertThat(recordCaptor.getValue().getProcessContent()).isEqualTo("更新标注处理状态");
        assertThat(recordCaptor.getValue().getProcessResult()).isEqualTo("状态更新为处理中");
        ArgumentCaptor<GisMarker> markerCaptor = ArgumentCaptor.forClass(GisMarker.class);
        verify(markerMapper).updateById(markerCaptor.capture());
        assertThat(markerCaptor.getValue().getMarkerId()).isEqualTo(1L);
        assertThat(markerCaptor.getValue().getProcessStatus()).isEqualTo("PROCESSING");
    }

    @Test
    void insertProcessRecordWritesBeforeStatusAndUpdatesMarkerStatus() {
        when(markerMapper.selectVoById(1L)).thenReturn(accessibleMarker(1L));
        when(processRecordService.insertByBo(any(GisMarkerProcessRecordBo.class))).thenReturn(true);
        when(markerMapper.updateById(any(GisMarker.class))).thenReturn(1);
        GisMarkerProcessRecordBo bo = new GisMarkerProcessRecordBo();
        bo.setMarkerId(1L);
        bo.setProcessContent("已派发处理");
        bo.setProcessResult("转处理中");
        bo.setAfterStatus("PROCESSING");

        Boolean result = service.insertProcessRecord(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisMarkerProcessRecordBo> recordCaptor = ArgumentCaptor.forClass(GisMarkerProcessRecordBo.class);
        verify(processRecordService).insertByBo(recordCaptor.capture());
        assertThat(recordCaptor.getValue().getMarkerId()).isEqualTo(1L);
        assertThat(recordCaptor.getValue().getBeforeStatus()).isEqualTo("PENDING");
        assertThat(recordCaptor.getValue().getAfterStatus()).isEqualTo("PROCESSING");
        ArgumentCaptor<GisMarker> markerCaptor = ArgumentCaptor.forClass(GisMarker.class);
        verify(markerMapper).updateById(markerCaptor.capture());
        assertThat(markerCaptor.getValue().getMarkerId()).isEqualTo(1L);
        assertThat(markerCaptor.getValue().getProcessStatus()).isEqualTo("PROCESSING");
    }

    @Test
    void updateStatusDirectUsesUpdateByIdWithProcessStatus() {
        when(markerMapper.selectVoById(1L)).thenReturn(accessibleMarker(1L));
        when(markerMapper.updateById(any(GisMarker.class))).thenReturn(1);

        Boolean result = service.updateStatusDirect(1L, "PROCESSING");

        assertThat(result).isTrue();
        ArgumentCaptor<GisMarker> captor = ArgumentCaptor.forClass(GisMarker.class);
        verify(markerMapper).updateById(captor.capture());
        assertThat(captor.getValue().getMarkerId()).isEqualTo(1L);
        assertThat(captor.getValue().getProcessStatus()).isEqualTo("PROCESSING");
    }

    @Test
    void queryByIdHidesPrivateMarkerCreatedByOtherUser() {
        GisMarkerVo marker = new GisMarkerVo();
        marker.setMarkerId(1L);
        marker.setMarkerName("他人私有标注");
        marker.setVisibilityScope("PRIVATE");
        marker.setCreateUserId(200L);
        when(markerMapper.selectVoById(1L)).thenReturn(marker);

        GisMarkerVo result = service.queryById(1L);

        assertThat(result).isNull();
    }

    @Test
    void queryByIdEnrichesEnterpriseDisplayName() {
        GisMarkerVo marker = accessibleMarker(1L);
        when(markerMapper.selectVoById(1L)).thenReturn(marker);

        GisMarkerVo result = service.queryById(1L);

        assertThat(result).isSameAs(marker);
        verify(relationResponseAssembler).enrichMarkers(List.of(marker));
    }

    private GisMarkerVo accessibleMarker(Long markerId) {
        GisMarkerVo marker = new GisMarkerVo();
        marker.setMarkerId(markerId);
        marker.setMarkerName("当前用户标注");
        marker.setVisibilityScope("PRIVATE");
        marker.setCreateUserId(0L);
        marker.setProcessStatus("PENDING");
        return marker;
    }

    private GisMarkerBo buildBo() {
        GisMarkerBo bo = new GisMarkerBo();
        bo.setDeptId(10L);
        bo.setMarkerCode("MK-001");
        bo.setMarkerName("现场问题点");
        bo.setMarkerType("PROBLEM");
        bo.setDescription("排口附近有异味");
        bo.setDeptId(1761000000000000101L);
        bo.setEnterpriseId(20L);
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setCoordinateSystem("GCJ02");
        bo.setVisibilityScope("PARK");
        bo.setProcessStatus("PENDING");
        bo.setCreateUserId(100L);
        bo.setMarkerTime(LocalDateTime.of(2026, 6, 22, 10, 0));
        bo.setStatus("0");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisMarkerMapper markerMapper() {
            return mock(GisMarkerMapper.class);
        }

        @Bean
        GisEnterpriseMapper enterpriseMapper() {
            return mock(GisEnterpriseMapper.class);
        }

        @Bean
        IGisMarkerProcessRecordService processRecordService() {
            return mock(IGisMarkerProcessRecordService.class);
        }

        @Bean
        BusinessCodeService businessCodeService() {
            return mock(BusinessCodeService.class);
        }

        @Bean
        GisRelationResponseAssembler relationResponseAssembler() {
            return mock(GisRelationResponseAssembler.class);
        }

        @Bean
        GisMarkerServiceImpl gisMarkerService(GisMarkerMapper markerMapper,
                                              GisEnterpriseMapper enterpriseMapper,
                                              IGisMarkerProcessRecordService processRecordService,
                                              BusinessCodeService businessCodeService,
                                              GisRelationResponseAssembler relationResponseAssembler) {
            return new GisMarkerServiceImpl(markerMapper, enterpriseMapper, processRecordService, businessCodeService, relationResponseAssembler);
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
