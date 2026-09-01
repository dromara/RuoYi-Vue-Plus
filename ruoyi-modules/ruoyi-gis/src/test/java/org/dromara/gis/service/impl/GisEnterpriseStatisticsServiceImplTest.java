package org.dromara.gis.service.impl;

import org.dromara.gis.domain.vo.GisEnterpriseStatisticsVo;
import org.dromara.gis.domain.vo.GisParkEnterpriseStatisticsVo;
import org.dromara.gis.enums.GisDrainageUserLevelEnum;
import org.dromara.gis.enums.GisEnterpriseTypeEnum;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.service.IGisStatisticsService;
import org.dromara.system.api.DeptService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 企业与排水户统计口径测试。
 * 企业总数仅统计公司类型排水户，排水户总数统计公司以外的全部排水户。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisEnterpriseStatisticsServiceImplTest.TestConfig.class)
class GisEnterpriseStatisticsServiceImplTest {

    @Autowired
    private GisEnterpriseMapper enterpriseMapper;

    @Autowired
    private IGisStatisticsService service;

    @BeforeEach
    void resetMock() {
        reset(enterpriseMapper);
    }

    /**
     * 企业总数只统计公司类型，排水户总数统计公司以外的排水户。
     * 各园区归类数与企业总数口径一致，同样只统计公司类型。
     */
    @Test
    void enterpriseStatisticsSeparatesCompanyAndDrainageUser() {
        when(enterpriseMapper.countByEnterpriseType(GisEnterpriseTypeEnum.COMPANY.getCode())).thenReturn(3L);
        when(enterpriseMapper.countExcludingEnterpriseType(GisEnterpriseTypeEnum.COMPANY.getCode())).thenReturn(7L);
        when(enterpriseMapper.countByDrainageUserLevelExcludingType(
            GisDrainageUserLevelEnum.NORMAL.getCode(), GisEnterpriseTypeEnum.COMPANY.getCode())).thenReturn(5L);
        when(enterpriseMapper.countByDrainageUserLevelExcludingType(
            GisDrainageUserLevelEnum.KEY.getCode(), GisEnterpriseTypeEnum.COMPANY.getCode())).thenReturn(2L);
        when(enterpriseMapper.selectParkEnterpriseTotals(
            GisEnterpriseTypeEnum.COMPANY.getCode())).thenReturn(List.of());

        GisEnterpriseStatisticsVo vo = service.enterpriseStatistics();

        assertThat(vo.getEnterpriseTotal()).isEqualTo(3L);
        assertThat(vo.getDrainageUserTotal()).isEqualTo(7L);
        assertThat(vo.getNormalDrainageUserTotal()).isEqualTo(5L);
        assertThat(vo.getKeyDrainageUserTotal()).isEqualTo(2L);
        verify(enterpriseMapper).countByEnterpriseType(GisEnterpriseTypeEnum.COMPANY.getCode());
        verify(enterpriseMapper).countExcludingEnterpriseType(GisEnterpriseTypeEnum.COMPANY.getCode());
        verify(enterpriseMapper).countByDrainageUserLevelExcludingType(
            GisDrainageUserLevelEnum.NORMAL.getCode(), GisEnterpriseTypeEnum.COMPANY.getCode());
        verify(enterpriseMapper).countByDrainageUserLevelExcludingType(
            GisDrainageUserLevelEnum.KEY.getCode(), GisEnterpriseTypeEnum.COMPANY.getCode());
        verify(enterpriseMapper).selectParkEnterpriseTotals(GisEnterpriseTypeEnum.COMPANY.getCode());
    }

    /**
     * 测试配置，注入 Mapper 模拟对象。
     */
    @Configuration
    static class TestConfig {

        @Bean
        public GisEnterpriseMapper enterpriseMapper() {
            return mock(GisEnterpriseMapper.class);
        }

        @Bean
        public GisPipelineMapper pipelineMapper() {
            return mock(GisPipelineMapper.class);
        }

        @Bean
        public GisOutfallMapper outfallMapper() {
            return mock(GisOutfallMapper.class);
        }

        @Bean
        public GisRiverMapper riverMapper() {
            return mock(GisRiverMapper.class);
        }

        @Bean
        public GisPipelineNodeMapper pipelineNodeMapper() {
            return mock(GisPipelineNodeMapper.class);
        }

        @Bean
        public GisHydraulicFacilityMapper hydraulicFacilityMapper() {
            return mock(GisHydraulicFacilityMapper.class);
        }

        @Bean
        public GisMonitorDeviceMapper monitorDeviceMapper() {
            return mock(GisMonitorDeviceMapper.class);
        }

        @Bean
        public GisEmergencyPoolMapper emergencyPoolMapper() {
            return mock(GisEmergencyPoolMapper.class);
        }

        @Bean
        public DeptService deptService() {
            return mock(DeptService.class);
        }

        @Bean
        public GisStatisticsServiceImpl statisticsService() {
            return new GisStatisticsServiceImpl(enterpriseMapper(), pipelineMapper(), outfallMapper(),
                riverMapper(), pipelineNodeMapper(), hydraulicFacilityMapper(), monitorDeviceMapper(),
                emergencyPoolMapper(), deptService());
        }
    }
}
