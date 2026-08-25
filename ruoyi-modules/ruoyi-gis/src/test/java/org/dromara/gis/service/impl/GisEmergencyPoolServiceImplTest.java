package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
import org.dromara.gis.domain.bo.GisEmergencyPoolBoToGisEmergencyPoolMapper;
import org.dromara.gis.domain.bo.GisEmergencyPoolBoToGisEmergencyPoolMapperImpl;
import org.dromara.gis.domain.vo.GisEmergencyPoolVoToGisEmergencyPoolMapper;
import org.dromara.gis.domain.vo.GisEmergencyPoolVoToGisEmergencyPoolMapperImpl;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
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
 * GIS应急池服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisEmergencyPoolServiceImplTest.TestConfig.class)
class GisEmergencyPoolServiceImplTest {

    @Autowired
    private GisEmergencyPoolMapper emergencyPoolMapper;

    @Autowired
    private GisRelationResponseAssembler relationResponseAssembler;

    @Autowired
    private GisEmergencyPoolServiceImpl service;

    @BeforeAll
    static void initMyBatisPlusTableInfo() {
        GisTestMyBatisPlusUtils.initTableInfo(GisEmergencyPool.class);
    }

    @BeforeEach
    void resetMock() {
        reset(emergencyPoolMapper, relationResponseAssembler);
    }

    @Test
    void insertByBoRejectsDuplicatePoolCode() {
        GisEmergencyPoolBo bo = buildBo();
        when(emergencyPoolMapper.existsByPoolCode("EP-001", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("应急池编号已存在");

        verify(emergencyPoolMapper, never()).insert(any(GisEmergencyPool.class));
    }

    @Test
    void insertByBoRejectsEnterpriseOwnerWithoutEnterpriseId() {
        GisEmergencyPoolBo bo = buildBo();
        bo.setEnterpriseId(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排水户应急池必须关联排水户");

        verify(emergencyPoolMapper, never()).insert(any(GisEmergencyPool.class));
    }

    @Test
    void insertByBoRejectsNegativeCapacity() {
        GisEmergencyPoolBo bo = buildBo();
        bo.setTotalCapacity(-1D);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("总容量不能为负数");

        verify(emergencyPoolMapper, never()).insert(any(GisEmergencyPool.class));
    }

    @Test
    void insertByBoWritesIdAfterInsert() {
        GisEmergencyPoolBo bo = buildBo();
        when(emergencyPoolMapper.existsByPoolCode("EP-001", null)).thenReturn(false);
        when(emergencyPoolMapper.insert(any(GisEmergencyPool.class))).thenAnswer(invocation -> {
            GisEmergencyPool pool = invocation.getArgument(0);
            pool.setPoolId(12L);
            return 1;
        });

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        assertThat(bo.getPoolId()).isEqualTo(12L);
    }

    @Test
    void queryListSupportsMultipleEnterpriseIds() {
        GisEmergencyPoolBo bo = new GisEmergencyPoolBo();
        bo.setEnterpriseIds(List.of(1L, 2L));

        service.queryList(bo);

        var wrapperCaptor = forClass(com.baomidou.mybatisplus.core.conditions.Wrapper.class);
        verify(emergencyPoolMapper).selectVoList(wrapperCaptor.capture());
        String sqlSegment = wrapperCaptor.getValue().getCustomSqlSegment();
        assertThat(sqlSegment).contains("enterprise_id IN");
    }

    @Test
    void queryListEnrichesRelationObjects() {
        GisEmergencyPoolVo vo = new GisEmergencyPoolVo();
        when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of(vo));

        List<GisEmergencyPoolVo> result = service.queryList(new GisEmergencyPoolBo());

        assertThat(result).containsExactly(vo);
        verify(relationResponseAssembler).enrichEmergencyPools(result);
    }

    private GisEmergencyPoolBo buildBo() {
        GisEmergencyPoolBo bo = new GisEmergencyPoolBo();
        bo.setDeptId(10L);
        bo.setPoolCode("EP-001");
        bo.setPoolName("测试应急池");
        bo.setPoolOwnerType("ENTERPRISE");
        bo.setEnterpriseId(1L);
        bo.setDeptId(1761000000000000101L);
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setTotalCapacity(1000D);
        bo.setAvailableCapacity(800D);
        bo.setCurrentLevel(1.2D);
        bo.setAvailableStatus("AVAILABLE");
        bo.setStatus("0");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisEmergencyPoolMapper emergencyPoolMapper() {
            return mock(GisEmergencyPoolMapper.class);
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
        GisEmergencyPoolServiceImpl gisEmergencyPoolService(GisEmergencyPoolMapper emergencyPoolMapper,
                                                            GisRelationResponseAssembler relationResponseAssembler,
                                                            BusinessCodeService businessCodeService) {
            return new GisEmergencyPoolServiceImpl(emergencyPoolMapper, relationResponseAssembler, businessCodeService);
        }

        @Bean
        GisEmergencyPoolBoToGisEmergencyPoolMapper gisEmergencyPoolBoToGisEmergencyPoolMapper() {
            return new GisEmergencyPoolBoToGisEmergencyPoolMapperImpl();
        }

        @Bean
        GisEmergencyPoolVoToGisEmergencyPoolMapper gisEmergencyPoolVoToGisEmergencyPoolMapper() {
            return new GisEmergencyPoolVoToGisEmergencyPoolMapperImpl();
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
