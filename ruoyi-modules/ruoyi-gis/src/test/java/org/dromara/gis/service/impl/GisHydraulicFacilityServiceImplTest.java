package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.bo.GisHydraulicFacilityBo;
import org.dromara.gis.domain.bo.GisHydraulicFacilityBoToGisHydraulicFacilityMapper;
import org.dromara.gis.domain.bo.GisHydraulicFacilityBoToGisHydraulicFacilityMapperImpl;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVoToGisHydraulicFacilityMapper;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVoToGisHydraulicFacilityMapperImpl;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.system.api.BusinessCodeService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS河道水利设施服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisHydraulicFacilityServiceImplTest.TestConfig.class)
class GisHydraulicFacilityServiceImplTest {

    @Autowired
    private GisHydraulicFacilityMapper hydraulicFacilityMapper;

    @Autowired
    private GisRelationResponseAssembler relationResponseAssembler;

    @Autowired
    private GisHydraulicFacilityServiceImpl service;

    @BeforeAll
    static void initMyBatisPlusTableInfo() {
        GisTestMyBatisPlusUtils.initTableInfo(GisHydraulicFacility.class);
    }

    @BeforeEach
    void resetMock() {
        reset(hydraulicFacilityMapper, relationResponseAssembler);
    }

    @Test
    void insertByBoRejectsDuplicateFacilityCode() {
        GisHydraulicFacilityBo bo = buildBo();
        when(hydraulicFacilityMapper.existsByFacilityCode("HF-001", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("水利设施编号已存在");

        verify(hydraulicFacilityMapper, never()).insert(any(GisHydraulicFacility.class));
    }

    @Test
    void insertByBoRejectsInvalidFacilityType() {
        GisHydraulicFacilityBo bo = buildBo();
        bo.setFacilityType("UNKNOWN");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("水利设施类型不合法");

        verify(hydraulicFacilityMapper, never()).insert(any(GisHydraulicFacility.class));
    }

    @Test
    void insertByBoRejectsLongitudeWithoutLatitude() {
        GisHydraulicFacilityBo bo = buildBo();
        bo.setLatitude(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("经纬度必须同时填写");

        verify(hydraulicFacilityMapper, never()).insert(any(GisHydraulicFacility.class));
    }

    @Test
    void insertByBoWritesIdAfterInsert() {
        GisHydraulicFacilityBo bo = buildBo();
        when(hydraulicFacilityMapper.existsByFacilityCode("HF-001", null)).thenReturn(false);
        when(hydraulicFacilityMapper.insert(any(GisHydraulicFacility.class))).thenAnswer(invocation -> {
            GisHydraulicFacility facility = invocation.getArgument(0);
            facility.setFacilityId(13L);
            return 1;
        });

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        assertThat(bo.getFacilityId()).isEqualTo(13L);
    }

    @Test
    void queryListSupportsMultipleRiverIds() {
        GisHydraulicFacilityBo bo = new GisHydraulicFacilityBo();
        bo.setRiverIds(List.of(1L, 2L));

        service.queryList(bo);

        var wrapperCaptor = forClass(com.baomidou.mybatisplus.core.conditions.Wrapper.class);
        verify(hydraulicFacilityMapper).selectVoList(wrapperCaptor.capture());
        String sqlSegment = wrapperCaptor.getValue().getCustomSqlSegment();
        assertThat(sqlSegment).contains("river_id IN");
    }

    @Test
    void queryListEnrichesRelationObjects() {
        GisHydraulicFacilityVo vo = new GisHydraulicFacilityVo();
        when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of(vo));

        List<GisHydraulicFacilityVo> result = service.queryList(new GisHydraulicFacilityBo());

        assertThat(result).containsExactly(vo);
        verify(relationResponseAssembler).enrichHydraulicFacilities(result);
    }

    private GisHydraulicFacilityBo buildBo() {
        GisHydraulicFacilityBo bo = new GisHydraulicFacilityBo();
        bo.setDeptId(10L);
        bo.setFacilityCode("HF-001");
        bo.setFacilityName("测试闸门");
        bo.setFacilityType("GATE");
        bo.setRiverId(2L);
        bo.setDeptId(1761000000000000101L);
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setControlSupported("1");
        bo.setStatus("0");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisHydraulicFacilityMapper hydraulicFacilityMapper() {
            return mock(GisHydraulicFacilityMapper.class);
        }

        @Bean
        GisRelationResponseAssembler relationResponseAssembler() {
            return mock(GisRelationResponseAssembler.class);
        }

        @Bean
        BusinessCodeService businessCodeService() {
            return mock(BusinessCodeService.class);
        }

        @Bean
        GisHydraulicFacilityServiceImpl gisHydraulicFacilityService(GisHydraulicFacilityMapper hydraulicFacilityMapper,
                                                                    GisRelationResponseAssembler relationResponseAssembler,
                                                                    BusinessCodeService businessCodeService) {
            return new GisHydraulicFacilityServiceImpl(hydraulicFacilityMapper, relationResponseAssembler, businessCodeService);
        }

        @Bean
        GisHydraulicFacilityBoToGisHydraulicFacilityMapper gisHydraulicFacilityBoToGisHydraulicFacilityMapper() {
            return new GisHydraulicFacilityBoToGisHydraulicFacilityMapperImpl();
        }

        @Bean
        GisHydraulicFacilityVoToGisHydraulicFacilityMapper gisHydraulicFacilityVoToGisHydraulicFacilityMapper() {
            return new GisHydraulicFacilityVoToGisHydraulicFacilityMapperImpl();
        }

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        io.github.linpeilie.Converter converter(ApplicationContext applicationContext) {
            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
        }
    }
}
